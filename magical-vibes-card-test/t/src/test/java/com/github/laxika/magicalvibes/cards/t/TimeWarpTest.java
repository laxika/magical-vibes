package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TimeWarp.class})
class TimeWarpTest extends BaseCardTest {

    private void advanceTurn(Player activePlayer) {
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(activePlayer, TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @DisplayName("Casting puts Time Warp on the stack targeting a player")
    void castingPutsOnStack() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorcery(player1, 0, player1.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getTargetId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Time Warp goes to graveyard after resolution")
    void goesToGraveyardAfterResolution() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        harness.assertInGraveyard(player1, "Time Warp");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Game log records extra turn granted")
    void gameLogRecordsExtraTurn() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gameLogContains("takes 1 extra turn after this one.")).isTrue();
    }

    @Test
    @DisplayName("Resolving targeting self queues one extra turn")
    void resolvingTargetingSelfQueuesOneExtraTurn() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        assertThat(gd.extraTurns).hasSize(1);
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
    }

    @Test
    @DisplayName("Extra turn is taken by the caster after current turn ends")
    void extraTurnTakenByCaster() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GameData gd = harness.getGameData();
        int turnBefore = gd.turnNumber;

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        advanceTurn(player1);

        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 1);
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Normal turn order resumes after extra turn is consumed")
    void normalTurnOrderResumesAfterExtraTurn() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GameData gd = harness.getGameData();
        int turnBefore = gd.turnNumber;

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();

        // End current turn → extra turn (player1)
        advanceTurn(player1);
        // End extra turn → normal turn (player2)
        advanceTurn(player2);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 2);
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Extra turn targeting opponent gives them the extra turn")
    void extraTurnTargetingOpponent() {
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GameData gd = harness.getGameData();
        int turnBefore = gd.turnNumber;

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        // End current turn → extra turn for player2
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 1);

        // Player2's scheduled normal turn still follows player1's normal turn.
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 2);
        assertThat(gd.isExtraTurn()).isFalse();
    }

    @Test
    @DisplayName("The most recently created extra turn is taken first")
    void latestExtraTurnIsTakenFirst() {
        harness.setHand(player1, List.of(new TimeWarp(), new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 10);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        int turnBefore = gd.turnNumber;

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();
        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        advanceTurn(player2);
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 1);
        assertThat(gd.isExtraTurn()).isTrue();
        advanceTurn(player1);
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 2);
        assertThat(gd.isExtraTurn()).isTrue();
        advanceTurn(player2);
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 3);
        assertThat(gd.isExtraTurn()).isFalse();
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("An extra turn created during an extra turn precedes the next normal turn")
    void extraTurnCreatedDuringExtraTurn() {
        harness.setHand(player1, List.of(new TimeWarp(), new TimeWarp()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        int turnBefore = gd.turnNumber;

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();
        advanceTurn(player1);
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        advanceTurn(player2);
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 2);
        assertThat(gd.isExtraTurn()).isTrue();
        advanceTurn(player2);
        assertThat(gd.turnNumber).isEqualTo(turnBefore + 3);
        assertThat(gd.isExtraTurn()).isFalse();
        assertThat(gd.extraTurns).isEmpty();
    }
}
