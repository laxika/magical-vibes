package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StateCopier;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RulesEventLogTest {

    private final RulesEventLog log = new RulesEventLog();
    private final UUID owner = UUID.randomUUID();

    @Test
    @DisplayName("Moves run together are one batch, and join a batch that is already open")
    void movesRunTogetherAreOneBatch() {
        int before = log.pending().size();

        log.together(() -> {
            log.arrived(new Card(), owner, Zone.GRAVEYARD);
            log.arrived(new Card(), owner, Zone.GRAVEYARD);
        });
        assertThat(log.pending()).hasSize(before + 1);
        assertThat(log.pending().getLast().events()).hasSize(2);

        log.beginBatch();
        log.together(() -> log.arrived(new Card(), owner, Zone.GRAVEYARD));
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.endBatch();
        assertThat(log.pending()).hasSize(before + 2);
    }

    @Test
    void anArrivalNamesTheZoneTheCardWasLastSeenIn() {
        Card card = new Card();
        log.track(card, null, Zone.LIBRARY);

        log.arrived(card, owner, Zone.HAND);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.card()).isSameAs(card);
        assertThat(event.ownerId()).isEqualTo(owner);
        assertThat(event.from()).isEqualTo(Zone.LIBRARY);
        assertThat(event.to()).isEqualTo(Zone.HAND);
        assertThat(event.cause()).isEqualTo(ZoneChangeCause.OTHER);
        assertThat(event.permanent()).isNull();
        assertThat(log.zoneOf(card.getId())).isEqualTo(Zone.HAND);
    }

    @Test
    void aCardNobodySawBeforeComesFromNowhere() {
        Card card = new Card();

        log.arrived(card, owner, Zone.GRAVEYARD);

        assertThat(onlyEvent().from()).isNull();
    }

    @Test
    @DisplayName("A card put into another player's graveyard from a graveyard changes zones, from the one it left")
    void aMoveToAnotherPlayersGraveyardIsAZoneChange() {
        UUID other = UUID.randomUUID();
        Card card = new Card();
        log.track(card, owner, Zone.GRAVEYARD);

        log.arrived(card, other, Zone.GRAVEYARD);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.from()).isEqualTo(Zone.GRAVEYARD);
        assertThat(event.to()).isEqualTo(Zone.GRAVEYARD);
        assertThat(event.ownerId()).isEqualTo(other);
        assertThat(event.fromHolderId()).isEqualTo(owner);
        assertThat(event.leftZoneOwnerId()).isEqualTo(owner);
    }

    @Test
    @DisplayName("A card put back into the graveyard it is in is no zone change")
    void aMoveBackIntoTheSameGraveyardIsNoZoneChange() {
        Card card = new Card();
        log.track(card, owner, Zone.GRAVEYARD);

        log.arrived(card, owner, Zone.GRAVEYARD);

        assertThat(log.pending()).isEmpty();
    }

    @Test
    void aMoveInsideOneZoneIsNoZoneChange() {
        Card card = new Card();
        log.track(card, null, Zone.LIBRARY);

        log.arrived(card, owner, Zone.LIBRARY);

        assertThat(log.pending()).isEmpty();
    }

    @Test
    void eventsOutsideAScopeAreBatchesOfTheirOwn() {
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.arrived(new Card(), owner, Zone.GRAVEYARD);

        assertThat(log.pending()).hasSize(2).allSatisfy(batch -> assertThat(batch.events()).hasSize(1));
    }

    @Test
    void nestedScopesShareOneBatchThatTheOutermostCloses() {
        log.beginBatch();
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.beginBatch();
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.endBatch();
        assertThat(log.drain()).isEmpty();
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.endBatch();

        List<RulesEventBatch> drained = log.drain();
        assertThat(drained).hasSize(1);
        assertThat(drained.getFirst().events()).hasSize(3);
        assertThat(log.isBatchOpen()).isFalse();
    }

    @Test
    void anIsolatedBatchClosesInsideAnOpenScopeAndHandsTheScopeBack() {
        log.beginBatch();
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.beginIsolatedBatch();
        log.arrived(new Card(), owner, Zone.EXILE);
        log.arrived(new Card(), owner, Zone.EXILE);
        log.endIsolatedBatch();

        List<RulesEventBatch> isolated = log.drain();
        assertThat(isolated).hasSize(1);
        assertThat(isolated.getFirst().events()).hasSize(2)
                .allSatisfy(event -> assertThat(((ZoneChangeEvent) event).to()).isEqualTo(Zone.EXILE));
        assertThat(log.isBatchOpen()).isTrue();

        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        log.endBatch();

        List<RulesEventBatch> outer = log.drain();
        assertThat(outer).hasSize(1);
        assertThat(outer.getFirst().events()).hasSize(2)
                .allSatisfy(event -> assertThat(((ZoneChangeEvent) event).to()).isEqualTo(Zone.GRAVEYARD));
        assertThat(log.isBatchOpen()).isFalse();
    }

    @Test
    @DisplayName("A batch a joinable scope opens is joinable, and stays so in scopes nested inside it")
    void aJoinableScopeOpensAJoinableBatch() {
        log.beginJoinableBatch();
        log.beginBatch();

        assertThat(log.isJoinableBatchOpen()).isTrue();

        log.endBatch();
        log.endBatch();

        assertThat(log.isJoinableBatchOpen()).isFalse();
        assertThat(log.isBatchOpen()).isFalse();
    }

    @Test
    @DisplayName("A joinable scope inside an open batch does not make that batch joinable")
    void aJoinableScopeInsideAnOpenBatchJoinsItWithoutMakingItJoinable() {
        log.beginBatch();
        log.beginJoinableBatch();

        assertThat(log.isJoinableBatchOpen()).isFalse();

        log.endBatch();
        assertThat(log.isBatchOpen()).isTrue();
        log.endBatch();
    }

    @Test
    @DisplayName("An isolated batch inside a joinable batch is not joinable, and the joinable one is back after it")
    void anIsolatedBatchSetsTheJoinableBatchAside() {
        log.beginJoinableBatch();
        log.beginIsolatedBatch();

        assertThat(log.isJoinableBatchOpen()).isFalse();

        log.endIsolatedBatch();

        assertThat(log.isJoinableBatchOpen()).isTrue();
        log.endBatch();
    }

    @Test
    @DisplayName("A copy of the log keeps its open batch joinable")
    void aCopyKeepsTheOpenBatchJoinable() {
        log.beginJoinableBatch();
        log.arrived(new Card(), owner, Zone.GRAVEYARD);
        RulesEventLog copy = new RulesEventLog();

        StateCopier.fill(RulesEventLog.class, log, copy);

        assertThat(copy.isJoinableBatchOpen()).isTrue();
        log.endBatch();
    }

    @Test
    void anEmptyScopeLeavesNoBatch() {
        log.beginBatch();
        log.endBatch();

        assertThat(log.pending()).isEmpty();
        assertThatThrownBy(() -> new RulesEventBatch(1, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void drainTakesTheClosedBatchesOnce() {
        log.arrived(new Card(), owner, Zone.GRAVEYARD);

        assertThat(log.drain()).hasSize(1);
        assertThat(log.drain()).isEmpty();
        assertThat(log.pending()).isEmpty();
    }

    @Test
    void aDepartureCarriesItsSnapshotAndController() {
        Permanent permanent = new Permanent(new Card());
        Permanent lastKnown = new Permanent(permanent);
        UUID controller = UUID.randomUUID();

        log.departed(lastKnown, permanent.getOriginalCard(), List.of(permanent.getOriginalCard().getId()), owner,
                controller, Zone.GRAVEYARD);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.leftBattlefield()).isTrue();
        assertThat(event.to()).isEqualTo(Zone.GRAVEYARD);
        assertThat(event.permanent()).isSameAs(lastKnown);
        assertThat(event.controllerId()).isEqualTo(controller);
    }

    @Test
    void theDepartingCardsArrivalIsTheSameZoneChange() {
        Card card = new Card();
        Permanent permanent = new Permanent(card);

        log.departed(new Permanent(permanent), card, List.of(card.getId()), owner, null, Zone.GRAVEYARD);
        log.arrived(card, owner, Zone.GRAVEYARD);

        assertThat(onlyEvent().from()).isEqualTo(Zone.BATTLEFIELD);
    }

    @Test
    @DisplayName("A departing card put into another player's graveyard is that player's in its departure")
    void aDepartureIntoAnotherPlayersGraveyardRewritesItsOwner() {
        UUID other = UUID.randomUUID();
        Card card = new Card();
        Permanent permanent = new Permanent(card);

        log.departed(new Permanent(permanent), card, List.of(card.getId()), owner, null, Zone.GRAVEYARD);
        log.arrived(card, other, Zone.GRAVEYARD);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.from()).isEqualTo(Zone.BATTLEFIELD);
        assertThat(event.ownerId()).isEqualTo(other);
    }

    @Test
    void aReplacementThatSendsTheCardElsewhereRewritesTheDeparture() {
        Card card = new Card();
        Permanent permanent = new Permanent(card);

        log.departed(new Permanent(permanent), card, List.of(card.getId()), owner, null, Zone.GRAVEYARD);
        log.arrived(card, owner, Zone.EXILE);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.from()).isEqualTo(Zone.BATTLEFIELD);
        assertThat(event.to()).isEqualTo(Zone.EXILE);
        assertThat(log.zoneOf(card.getId())).isEqualTo(Zone.EXILE);
    }

    @Test
    void aCardThatArrivedMovesOnAsANewZoneChange() {
        Card card = new Card();
        Permanent permanent = new Permanent(card);

        log.departed(new Permanent(permanent), card, List.of(card.getId()), owner, null, Zone.GRAVEYARD);
        log.arrived(card, owner, Zone.GRAVEYARD);
        log.arrived(card, owner, Zone.EXILE);

        List<RulesEventBatch> pending = log.pending();
        assertThat(pending).hasSize(2);
        ZoneChangeEvent second = (ZoneChangeEvent) pending.get(1).events().getFirst();
        assertThat(second.from()).isEqualTo(Zone.GRAVEYARD);
        assertThat(second.to()).isEqualTo(Zone.EXILE);
    }

    @Test
    void anEntryComesFromTheTrackedZoneAndCarriesACopy() {
        Card card = new Card();
        log.track(card, null, Zone.STACK);
        Permanent permanent = new Permanent(card);
        UUID controller = UUID.randomUUID();

        log.entered(permanent, owner, controller, null);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.from()).isEqualTo(Zone.STACK);
        assertThat(event.enteredBattlefield()).isTrue();
        assertThat(event.permanent()).isNotSameAs(permanent);
        assertThat(event.permanent().getId()).isEqualTo(permanent.getId());
        assertThat(event.controllerId()).isEqualTo(controller);
    }

    @Test
    void aRetractedEntryLeavesNoEventAndTheCardWhereItCameFrom() {
        Card card = new Card();
        log.track(card, null, Zone.STACK);
        Permanent permanent = new Permanent(card);
        log.entered(permanent, owner, null, null);

        log.retractEntry(permanent.getId());
        log.arrived(card, owner, Zone.EXILE);

        ZoneChangeEvent event = onlyEvent();
        assertThat(event.from()).isEqualTo(Zone.STACK);
        assertThat(event.to()).isEqualTo(Zone.EXILE);
    }

    @Test
    void aCauseAppliesToItsObjectOnlyUntilRestored() {
        Card discarded = new Card();
        Card other = new Card();
        ZoneChangeCause previous = log.setCause(discarded.getId(), ZoneChangeCause.DISCARD);

        log.arrived(discarded, owner, Zone.GRAVEYARD);
        log.arrived(other, owner, Zone.GRAVEYARD);
        log.restoreCause(discarded.getId(), previous);
        log.arrived(discarded, owner, Zone.EXILE);

        List<RulesEventBatch> pending = log.pending();
        assertThat(((ZoneChangeEvent) pending.get(0).events().getFirst()).cause()).isEqualTo(ZoneChangeCause.DISCARD);
        assertThat(((ZoneChangeEvent) pending.get(1).events().getFirst()).cause()).isEqualTo(ZoneChangeCause.OTHER);
        assertThat(((ZoneChangeEvent) pending.get(2).events().getFirst()).cause()).isEqualTo(ZoneChangeCause.OTHER);
    }

    @Test
    @DisplayName("A card whose destination waits for a choice arrives with the cause and resolving controller it left with")
    void anAwaitedArrivalKeepsItsCauseAndCauseController() {
        UUID[] resolving = {UUID.randomUUID()};
        UUID discardingController = resolving[0];
        RulesEventLog resolvingLog = new RulesEventLog(batch -> { }, () -> resolving[0]);
        Card discarded = new Card();
        resolvingLog.track(discarded, owner, Zone.HAND);
        ZoneChangeCause previous = resolvingLog.setCause(discarded.getId(), ZoneChangeCause.DISCARD);
        resolvingLog.awaitArrival(discarded.getId());
        resolvingLog.restoreCause(discarded.getId(), previous);
        resolving[0] = null;

        resolvingLog.arrived(discarded, owner, Zone.EXILE);
        resolvingLog.arrived(discarded, owner, Zone.GRAVEYARD);

        List<RulesEventBatch> pending = resolvingLog.pending();
        ZoneChangeEvent awaited = (ZoneChangeEvent) pending.get(0).events().getFirst();
        assertThat(awaited.from()).isEqualTo(Zone.HAND);
        assertThat(awaited.to()).isEqualTo(Zone.EXILE);
        assertThat(awaited.cause()).isEqualTo(ZoneChangeCause.DISCARD);
        assertThat(awaited.causeControllerId()).isEqualTo(discardingController);
        ZoneChangeEvent later = (ZoneChangeEvent) pending.get(1).events().getFirst();
        assertThat(later.cause()).isEqualTo(ZoneChangeCause.OTHER);
        assertThat(later.causeControllerId()).isNull();
    }

    @Test
    @DisplayName("A copy of the log keeps the cause of a card whose destination waits for a choice")
    void aCopyKeepsAnAwaitedArrival() {
        Card discarded = new Card();
        ZoneChangeCause previous = log.setCause(discarded.getId(), ZoneChangeCause.DISCARD);
        log.awaitArrival(discarded.getId());
        log.restoreCause(discarded.getId(), previous);

        RulesEventLog copy = new RulesEventLog();
        StateCopier.fill(RulesEventLog.class, log, copy);
        copy.arrived(discarded, owner, Zone.LIBRARY);

        assertThat(((ZoneChangeEvent) copy.drain().getFirst().events().getFirst()).cause())
                .isEqualTo(ZoneChangeCause.DISCARD);
    }

    @Test
    void aDepartureWhileASpellIsBeingCastCarriesItUntilRestored() {
        Card spell = new Card();
        Card sacrificed = new Card();
        Card later = new Card();
        Card previous = log.setCastingSpell(spell);

        log.departed(new Permanent(sacrificed), sacrificed, List.of(sacrificed.getId()), owner, null, Zone.GRAVEYARD);
        log.restoreCastingSpell(previous);
        log.departed(new Permanent(later), later, List.of(later.getId()), owner, null, Zone.GRAVEYARD);

        List<RulesEventBatch> pending = log.pending();
        assertThat(((ZoneChangeEvent) pending.get(0).events().getFirst()).castingSpell()).isSameAs(spell);
        assertThat(((ZoneChangeEvent) pending.get(1).events().getFirst()).castingSpell()).isNull();
    }

    @Test
    void aCopyKeepsTheSpellBeingCast() {
        Card spell = new Card();
        Card sacrificed = new Card();
        log.setCastingSpell(spell);

        RulesEventLog copy = new RulesEventLog();
        StateCopier.fill(RulesEventLog.class, log, copy);
        copy.departed(new Permanent(sacrificed), sacrificed, List.of(sacrificed.getId()), owner, null, Zone.GRAVEYARD);

        assertThat(((ZoneChangeEvent) copy.drain().getFirst().events().getFirst()).castingSpell()).isSameAs(spell);
    }

    @Test
    void whileSuppressedNothingIsEmittedOrTracked() {
        Card card = new Card();
        log.suppress();

        log.arrived(card, owner, Zone.HAND);
        log.track(card, null, Zone.LIBRARY);
        log.resume();

        assertThat(log.pending()).isEmpty();
        assertThat(log.zoneOf(card.getId())).isNull();
    }

    @Test
    void aCopySharesNoSnapshotAndKeepsWaitingDepartures() {
        Card card = new Card();
        Permanent permanent = new Permanent(card);
        log.beginBatch();
        log.departed(new Permanent(permanent), card, List.of(card.getId()), owner, null, Zone.GRAVEYARD);

        RulesEventLog copy = new RulesEventLog();
        StateCopier.fill(RulesEventLog.class, log, copy);
        copy.arrived(card, owner, Zone.EXILE);
        copy.endBatch();

        ZoneChangeEvent original = (ZoneChangeEvent) log.pending().getFirst().events().getFirst();
        ZoneChangeEvent copied = (ZoneChangeEvent) copy.drain().getFirst().events().getFirst();
        assertThat(copied.permanent()).isNotSameAs(original.permanent());
        assertThat(copied.to()).isEqualTo(Zone.EXILE);
        assertThat(original.to()).isEqualTo(Zone.GRAVEYARD);
        assertThat(log.isBatchOpen()).isTrue();
    }

    @Test
    @DisplayName("Held token entries skip the batches that close meanwhile and are released as one batch")
    void heldTokenEntriesAreReleasedAsOneBatch() {
        log.holdTokenEntries();
        log.beginBatch();
        log.entered(new Permanent(token()), owner, null, null);
        log.endBatch();
        log.entered(new Permanent(new Card()), owner, null, null);
        log.entered(new Permanent(token()), owner, null, null);

        assertThat(log.drain()).singleElement().satisfies(batch -> assertThat(batch.events()).singleElement()
                .matches(event -> !((ZoneChangeEvent) event).permanent().getCard().isToken()));

        log.releaseTokenEntries();
        log.entered(new Permanent(token()), owner, null, null);

        List<RulesEventBatch> drained = log.drain();
        assertThat(drained).hasSize(2);
        assertThat(drained.getFirst().events()).hasSize(2)
                .allMatch(event -> ((ZoneChangeEvent) event).cause() == ZoneChangeCause.CREATE);
    }

    @Test
    @DisplayName("Released token entries join the open batch")
    void releasedTokenEntriesJoinTheOpenBatch() {
        log.holdTokenEntries();
        log.entered(new Permanent(token()), owner, null, null);
        log.beginBatch();
        log.arrived(new Card(), owner, Zone.GRAVEYARD);

        log.releaseTokenEntries();
        assertThat(log.drain()).isEmpty();
        log.endBatch();

        assertThat(log.drain()).singleElement().satisfies(batch -> assertThat(batch.events()).hasSize(2));
    }

    @Test
    @DisplayName("A held token entry can be retracted")
    void aHeldTokenEntryCanBeRetracted() {
        Permanent permanent = new Permanent(token());
        log.holdTokenEntries();
        log.entered(permanent, owner, null, null);

        log.retractEntry(permanent.getId());
        log.releaseTokenEntries();

        assertThat(log.pending()).isEmpty();
        assertThat(log.zoneOf(permanent.getOriginalCard().getId())).isNotEqualTo(Zone.BATTLEFIELD);
    }

    @Test
    @DisplayName("A copy keeps the held token entries, sharing no snapshot, and goes on holding")
    void aCopyKeepsHeldTokenEntries() {
        log.holdTokenEntries();
        log.entered(new Permanent(token()), owner, null, null);

        RulesEventLog copy = new RulesEventLog();
        StateCopier.fill(RulesEventLog.class, log, copy);
        copy.entered(new Permanent(token()), owner, null, null);
        assertThat(copy.pending()).isEmpty();
        copy.releaseTokenEntries();
        log.releaseTokenEntries();

        RulesEventBatch copied = copy.drain().getFirst();
        assertThat(copied.events()).hasSize(2);
        assertThat(((ZoneChangeEvent) copied.events().getFirst()).permanent())
                .isNotSameAs(((ZoneChangeEvent) log.drain().getFirst().events().getFirst()).permanent());
    }

    @Test
    @DisplayName("A batch is stamped with the turn it closes in; an open one with the turn it is read in")
    void batchesAreStampedAsTheyClose() {
        TurnStamp[] now = {new TurnStamp(1, owner)};
        RulesEventLog stamped = new RulesEventLog(batch -> { }, () -> null, () -> now[0]);
        stamped.beginBatch();
        stamped.arrived(new Card(), owner, Zone.GRAVEYARD);
        assertThat(stamped.pending().getFirst().stamp()).isEqualTo(new TurnStamp(1, owner));
        now[0] = new TurnStamp(2, null);
        stamped.endBatch();
        stamped.arrived(new Card(), owner, Zone.EXILE);
        now[0] = new TurnStamp(3, null);

        RulesEventLog copy = new RulesEventLog();
        StateCopier.fill(RulesEventLog.class, stamped, copy);

        assertThat(stamped.drain()).extracting(RulesEventBatch::stamp)
                .containsExactly(new TurnStamp(2, null), new TurnStamp(2, null));
        assertThat(copy.drain()).extracting(RulesEventBatch::stamp)
                .containsExactly(new TurnStamp(2, null), new TurnStamp(2, null));
    }

    private static Card token() {
        Card card = new Card();
        card.setToken(true);
        return card;
    }

    private ZoneChangeEvent onlyEvent() {
        List<RulesEventBatch> pending = log.pending();
        assertThat(pending).hasSize(1);
        assertThat(pending.getFirst().events()).hasSize(1);
        return (ZoneChangeEvent) pending.getFirst().events().getFirst();
    }
}
