package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.SacrificeHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GameDataTurnHistoryTest {

    private GameData gd;
    private UUID playerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.activePlayerId = playerId;
        gd.beginTurnRecords();
    }

    @Test
    @DisplayName("An event not drained yet is already part of the turn's history")
    void pendingEventIsVisibleBeforeDrain() {
        sacrifice(new Card());

        assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), playerId).findAny().isPresent()).isTrue();
    }

    @Test
    @DisplayName("While an isolated batch is open, the events of the occurrence it set aside are part of the history")
    void eventsOfASuspendedScopeAreVisibleDuringAnIsolatedBatch() {
        gd.rulesEvents.beginBatch();
        sacrifice(new Card());
        gd.rulesEvents.beginIsolatedBatch();
        gd.rulesEvents.arrived(new Card(), playerId, Zone.EXILE);

        assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), playerId).findAny().isPresent()).isTrue();
        assertThat(gd.turnHistory().size()).isEqualTo(2);

        gd.rulesEvents.endIsolatedBatch();
        gd.rulesEvents.endBatch();
        gd.drainRulesEvents();

        assertThat(gd.turnHistory().size()).isEqualTo(2);
    }

    @Test
    @DisplayName("A drained event stays in the history as a copy, with the player active when its batch closed")
    void drainedEventIsRecordedWithTheActivePlayer() {
        Permanent sacrificed = sacrifice(new Card());

        gd.drainRulesEvents();

        TurnHistory.Entry entry = gd.turnHistory().entries().findFirst().orElseThrow();
        assertThat(entry.activePlayerId()).isEqualTo(playerId);
        ZoneChangeEvent departure = (ZoneChangeEvent) entry.event();
        assertThat(departure.permanent().getId()).isEqualTo(sacrificed.getId());
        assertThat(departure.permanent()).isNotSameAs(sacrificed);
        assertThat(gd.turnHistory().size()).isEqualTo(1);
    }

    @Test
    @DisplayName("A departure a replacement redirects is recorded with the zone it went to")
    void redirectedDepartureIsRecordedWithItsFinalDestination() {
        Card card = new Card();
        sacrifice(card);
        gd.rulesEvents.arrived(card, playerId, Zone.EXILE);

        gd.drainRulesEvents();

        assertThat(gd.turnHistory().events(ZoneChangeEvent.class).map(ZoneChangeEvent::to))
                .containsExactly(Zone.EXILE);
        assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), playerId).findAny().isPresent()).isTrue();
    }

    @Test
    @DisplayName("A batch closed before a new turn's records began is not part of the new turn, drained or not")
    void batchClosedBeforeTheResetIsNotCounted() {
        Card card = new Card();
        sacrifice(card);

        gd.beginTurnRecords();
        assertThat(gd.turnHistory().isEmpty()).isTrue();
        // An event emitted after the reset into that earlier batch (the departure's redirect) doesn't count either.
        gd.rulesEvents.arrived(card, playerId, Zone.EXILE);
        gd.drainRulesEvents();

        assertThat(gd.turnHistory().isEmpty()).isTrue();
    }

    @Test
    @DisplayName("A batch open across the reset belongs to the turn it closes in")
    void batchOpenAcrossTheResetBelongsToTheNewTurn() {
        gd.rulesEvents.beginBatch();
        gd.rulesEvents.emit(new TurnEvent.Cleanup(playerId));
        gd.beginTurnRecords();
        gd.activePlayerId = opponentId;
        gd.rulesEvents.endBatch();

        gd.drainRulesEvents();

        assertThat(gd.turnHistory().entries())
                .containsExactly(new TurnHistory.Entry(new TurnEvent.Cleanup(playerId), opponentId));
    }

    @Test
    @DisplayName("Ending a player's part of the turn drops what was recorded while they were active")
    void endTurnHistoryOfDropsThatPlayersRecords() {
        gd.rulesEvents.emit(new TurnEvent.Began(playerId));
        gd.drainRulesEvents();
        gd.activePlayerId = opponentId;
        gd.rulesEvents.emit(new TurnEvent.Began(opponentId));

        gd.endTurnHistoryOf(playerId);

        assertThat(gd.turnHistory().events()).containsExactly(new TurnEvent.Began(opponentId));
    }

    @Test
    @DisplayName("The whole turn's history keeps the ended parts, in the order they happened")
    void wholeTurnHistoryKeepsEndedParts() {
        gd.rulesEvents.emit(new TurnEvent.Began(playerId));
        gd.drainRulesEvents();
        gd.activePlayerId = opponentId;
        gd.rulesEvents.emit(new TurnEvent.Began(opponentId));
        gd.drainRulesEvents();
        gd.activePlayerId = playerId;
        gd.rulesEvents.emit(new TurnEvent.Cleanup(playerId));
        gd.drainRulesEvents();
        gd.endTurnHistoryOf(playerId);
        gd.activePlayerId = opponentId;
        gd.rulesEvents.emit(new TurnEvent.Cleanup(opponentId));
        gd.drainRulesEvents();
        gd.endTurnHistoryOf(opponentId);
        gd.rulesEvents.emit(new TurnEvent.StepEnded(TurnStep.CLEANUP, opponentId));

        assertThat(gd.turnHistory().isEmpty()).isTrue();
        assertThat(gd.wholeTurnHistory().events()).containsExactly(
                new TurnEvent.Began(playerId), new TurnEvent.Began(opponentId), new TurnEvent.Cleanup(playerId),
                new TurnEvent.Cleanup(opponentId));
        assertThat(gd.playersActiveThisTurn()).containsExactlyInAnyOrder(playerId, opponentId);

        gd.beginTurnRecords();

        assertThat(gd.wholeTurnHistory().isEmpty()).isTrue();
    }

    @Test
    @DisplayName("Without an ended part the whole turn's history is the turn history")
    void wholeTurnHistoryIsTheTurnHistoryWithoutEndedParts() {
        gd.rulesEvents.emit(new TurnEvent.Began(playerId));
        gd.drainRulesEvents();
        gd.rulesEvents.emit(new TurnEvent.Cleanup(playerId));

        assertThat(gd.wholeTurnHistory().events())
                .containsExactly(new TurnEvent.Began(playerId), new TurnEvent.Cleanup(playerId));
        assertThat(gd.playersActiveThisTurn()).containsExactly(playerId);
    }

    @Test
    @DisplayName("Copies share the history; a copy's later events do not reach the original")
    void copiesShareTheHistory() {
        gd.rulesEvents.emit(new TurnEvent.Began(playerId));
        gd.drainRulesEvents();

        GameData copy = gd.simulationCopy();
        copy.rulesEvents.emit(new TurnEvent.Cleanup(playerId));
        copy.drainRulesEvents();

        assertThat(copy.turnHistory().events())
                .containsExactly(new TurnEvent.Began(playerId), new TurnEvent.Cleanup(playerId));
        assertThat(gd.turnHistory().events()).containsExactly(new TurnEvent.Began(playerId));
    }

    @Test
    @DisplayName("Restoring the turn-start snapshot restores the history as the turn began")
    void restoringTheTurnStartSnapshotRestoresTheHistory() {
        gd.rulesEvents.emit(new TurnEvent.Began(playerId));
        gd.drainRulesEvents();
        gd.captureTurnStartSnapshot();
        sacrifice(new Card());
        gd.drainRulesEvents();

        gd.restoreTurnStartSnapshot();

        assertThat(gd.turnHistory().events()).containsExactly(new TurnEvent.Began(playerId));
    }

    @Test
    @DisplayName("A new game's records keep nothing of the game before as this turn or last turn")
    void beginGameRecordsClearsLastTurnRecords() {
        LastTurnFixtures.spellsCast(gd, playerId, 2);
        LastTurnFixtures.lifeLost(gd, playerId, 3);
        sacrifice(new Card());

        gd.beginGameRecords();

        assertThat(gd.pastTurns.newestFirst()).isEmpty();
        assertThat(gd.turnHistory().isEmpty()).isTrue();
    }

    @Test
    @DisplayName("A card put into a hand or a graveyard is recorded as it arrives, with the zone it came from")
    void cardArrivalsAreRecorded() {
        Card card = new Card();
        gd.playerDecks.put(playerId, new ArrayList<>(List.of(card)));
        gd.playerDecks.get(playerId).remove(card);
        gd.playerHands.put(playerId, new ArrayList<>());
        gd.playerHands.get(playerId).add(card);

        assertThat(ZoneMoveHistory.stayedSinceArrival(gd.turnHistory(), card.getId(), Zone.HAND,
                ZoneMoveHistory.CardMove::fromLibrary)).isTrue();

        gd.playerHands.get(playerId).remove(card);
        gd.playerGraveyards.put(playerId, new ArrayList<>());
        gd.playerGraveyards.get(playerId).add(card);

        assertThat(ZoneMoveHistory.inGraveyardSinceArrival(gd.turnHistory(), playerId, card.getId(),
                move -> move.from() == Zone.HAND)).isTrue();
        assertThat(ZoneMoveHistory.stayedSinceArrival(gd.turnHistory(), card.getId(), Zone.HAND, move -> true))
                .isFalse();
    }

    @Test
    @DisplayName("Events recorded while no player is active are part of the history, pending and drained")
    void eventWithNoActivePlayerIsRecorded() {
        gd.activePlayerId = null;
        gd.beginTurnRecords();
        sacrifice(new Card());

        assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), playerId).findAny().isPresent()).isTrue();
        gd.drainRulesEvents();
        assertThat(gd.turnHistory().entries()).singleElement()
                .extracting(TurnHistory.Entry::activePlayerId).isNull();
    }

    @Test
    @DisplayName("A token entry held back is already part of the turn's history")
    void heldTokenEntryIsInTheHistory() {
        Card token = new Card();
        token.setToken(true);
        gd.rulesEvents.holdTokenEntries();
        gd.rulesEvents.entered(new Permanent(token), playerId, playerId, null);

        assertThat(EntryHistory.createdToken(gd.turnHistory(), playerId)).isTrue();
        gd.rulesEvents.releaseTokenEntries();
        gd.drainRulesEvents();
        assertThat(EntryHistory.countTokensCreatedBy(gd.turnHistory(), playerId)).isEqualTo(1);
    }

    @Test
    @DisplayName("Land drops used count the lands played and the land drops paid for a cost")
    void landDropsUsedCountsPlaysAndPayments() {
        Card land = new Card();
        gd.rulesEvents.emit(new SpellEvent.LandPlayed(playerId, land, Zone.HAND, null));
        gd.payLandDrop(playerId);

        assertThat(gd.landsPlayedThisTurn(playerId)).isEqualTo(1);
        assertThat(gd.landCardsPlayedThisTurn(playerId)).containsExactly(land);
        assertThat(gd.landDropsUsedThisTurn(playerId)).isEqualTo(2);
        assertThat(gd.landDropsUsedThisTurn(opponentId)).isZero();

        gd.beginTurnRecords();
        assertThat(gd.landDropsUsedThisTurn(playerId)).isZero();
    }

    @Test
    @DisplayName("An event recorded as earlier this turn is in the history, stamped with the active player")
    void recordEarlierThisTurnAppendsToTheHistory() {
        Card spell = new Card();
        gd.recordEarlierThisTurn(new SpellEvent.Cast(spell, playerId, Zone.HAND, null));

        assertThat(gd.turnHistory().entries())
                .containsExactly(new TurnHistory.Entry(new SpellEvent.Cast(spell, playerId, Zone.HAND, null), playerId));
        assertThat(gd.getSpellsCastThisTurnCount(playerId)).isEqualTo(1);
        assertThat(gd.wasSpellCastFromHandThisTurn(spell.getId())).isTrue();
    }

    @Test
    @DisplayName("Energy counters an update removes are paid or lost, and energy gained is not")
    void energyRemovedIsPaidOrLost() {
        gd.setPlayerEnergyCounters(playerId, 5);
        gd.setPlayerEnergyCounters(playerId, 3);
        assertThat(gd.removePlayerEnergyCounters(playerId, 10)).isEqualTo(3);

        assertThat(CounterHistory.energyPaidOrLost(gd.turnHistory(), playerId)).isEqualTo(5);
        assertThat(CounterHistory.energyPaidOrLost(gd.turnHistory(), opponentId)).isZero();
    }

    @Test
    @DisplayName("A spell or ability that causes piles or guesses again is counted once")
    void pileGroupingOrGuessCountsEachSpellOrAbilityOnce() {
        StackEntry first = new StackEntry(new Card(), playerId);
        StackEntry second = new StackEntry(new Card(), opponentId);

        gd.recordPileGroupingOrGuess(first);
        gd.recordPileGroupingOrGuess(first);
        gd.recordPileGroupingOrGuess(second);

        assertThat(KeywordActionHistory.pileGroupingOrGuessCount(gd.turnHistory())).isEqualTo(2);
    }

    private Permanent sacrifice(Card card) {
        Permanent permanent = new Permanent(card);
        ZoneChangeCause previous = gd.rulesEvents.setCause(permanent.getId(), ZoneChangeCause.SACRIFICE);
        gd.rulesEvents.departed(new Permanent(permanent), card, List.of(card.getId()), playerId, playerId,
                Zone.GRAVEYARD);
        gd.rulesEvents.restoreCause(permanent.getId(), previous);
        return permanent;
    }
}
