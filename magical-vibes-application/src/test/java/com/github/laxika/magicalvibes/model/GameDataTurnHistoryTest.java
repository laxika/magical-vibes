package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.rules.SacrificeHistory;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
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

        assertThat(SacrificeHistory.sacrificedBy(gd.turnHistory(), playerId)).isTrue();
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
        assertThat(SacrificeHistory.sacrificedBy(gd.turnHistory(), playerId)).isTrue();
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
        gd.spellsCastLastTurn.put(playerId, 2);
        gd.lifeLostLastTurn.put(playerId, 3);
        sacrifice(new Card());

        gd.beginGameRecords();

        assertThat(gd.spellsCastLastTurn).isEmpty();
        assertThat(gd.lifeLostLastTurn).isEmpty();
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
    @DisplayName("An event recorded directly is part of the turn's history, with the active player, without a batch")
    void recordInTurnHistoryAppendsWithTheActivePlayer() {
        gd.recordInTurnHistory(new TurnEvent.Began(playerId));

        assertThat(gd.turnHistory().entries())
                .containsExactly(new TurnHistory.Entry(new TurnEvent.Began(playerId), playerId));
        assertThat(gd.rulesEvents.pending()).isEmpty();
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
