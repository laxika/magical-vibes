package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.service.JacksonConfig;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameResyncProjectionService;
import com.github.laxika.magicalvibes.service.ReconnectionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(GoblinGame.class)
class GoblinGameTest extends BaseCardTest {

    @Test
    void eachPlayerMustHideAtLeastOneItem() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castGoblinGame();

        assertThatThrownBy(() -> harness.handleXValueChosen(player1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and");

        harness.handleXValueChosen(player1, 1);
        harness.handleXValueChosen(player2, 1);

        harness.assertLife(player1, 9);
        harness.assertLife(player2, 9);
    }

    @Test
    void eachPlayerLosesTheirCountThenFewestLosesHalfRoundedUp() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castGoblinGame();

        harness.handleXValueChosen(player1, 1);
        harness.handleXValueChosen(player2, 2);

        harness.assertLife(player1, 9);
        harness.assertLife(player2, 18);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void tiedFewestPlayersEachLoseHalfTheirLife() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castGoblinGame();

        harness.handleXValueChosen(player1, 2);
        harness.handleXValueChosen(player2, 2);

        harness.assertLife(player1, 9);
        harness.assertLife(player2, 9);
    }

    @Test
    void negativeLifeTotalsAreNotChangedByTheFewestPlayersHalf() {
        harness.setLife(player1, 1);
        harness.setLife(player2, 20);

        castGoblinGame();

        harness.handleXValueChosen(player1, 4);
        harness.handleXValueChosen(player2, 5);

        harness.assertLife(player1, -3);
        harness.assertLife(player2, 15);
    }

    @Test
    void opponentWithFewestItemsLosesHalfOfTheirOwnRemainingLife() {
        harness.setLife(player1, 30);
        harness.setLife(player2, 21);

        castGoblinGame();

        harness.handleXValueChosen(player1, 5);
        harness.handleXValueChosen(player2, 1);

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 10);
    }

    @Test
    void tiedPlayersHalveTheirOwnDifferentRemainingLifeTotals() {
        harness.setLife(player1, 21);
        harness.setLife(player2, 20);

        castGoblinGame();

        harness.handleXValueChosen(player1, 1);
        harness.handleXValueChosen(player2, 1);

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 9);
    }

    @Test
    void choicesRemainHiddenAndLifeIsUnchangedUntilBothPlayersChoose() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castGoblinGame();
        int logSizeBeforeChoice = gd.gameLog.size();

        harness.handleXValueChosen(player1, 3);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.gameLog.subList(logSizeBeforeChoice, gd.gameLog.size()))
                .noneMatch(entry -> entry.plainText().contains("reveals 3"));
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);

        harness.handleXValueChosen(player2, 4);

        harness.assertLife(player1, 8);
        harness.assertLife(player2, 16);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A number chosen in secret reaches no log line, prompt, view or reconnecting client before the reveal")
    void secretNumberReachesNobodyBeforeTheReveal() {
        harness.setLife(player1, 20000);
        harness.setLife(player2, 20000);
        castGoblinGame();
        harness.clearMessages();

        harness.handleXValueChosen(player1, 7341);
        harness.publishState();
        GameTestEngineContext.get().getBean(ReconnectionService.class).resendAwaitingInput(gd, player2.getId());

        GameResyncProjectionService resync = GameTestEngineContext.get().getBean(GameResyncProjectionService.class);
        ObjectMapper json = new JacksonConfig().objectMapper();
        assertThat(harness.getConn2().getMessagesContaining("Choose a number")).isNotEmpty();
        assertThat(harness.getConn2().getMessagesContaining("7341")).noneMatch(GoblinGameTest::showsTheNumber);
        assertThat(harness.getConn1().getMessagesContaining("7341")).noneMatch(GoblinGameTest::showsTheNumber);
        assertThat(showsTheNumber(json.writeValueAsString(resync.currentState(gd, player2.getId())))).isFalse();
        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("7341"));

        harness.handleXValueChosen(player2, 2);

        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("reveals 7341")
                && line.plainText().contains("reveals 2"));
    }

    /** Whether {@code message} shows 7341 other than by chance in a random id. */
    private static boolean showsTheNumber(String message) {
        return message.replaceAll("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}", "id").contains("7341");
    }

    @Test
    @DisplayName("With three players each loses their own number, then everyone tied for the fewest loses half")
    void threePlayersTiedForFewest() {
        Player player3 = seatThirdPlayer();
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castGoblinGame();

        harness.handleXValueChosen(player1, 2);
        harness.handleXValueChosen(player2, 6);
        harness.handleXValueChosen(player3, 2);

        harness.assertLife(player1, 9);
        harness.assertLife(player2, 14);
        harness.assertLife(player3, 9);
    }

    @Test
    @DisplayName("A simulation copied between two choices keeps the first number and leaves the game waiting")
    void simulationKeepsTheNumbersChosen() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castGoblinGame();
        harness.handleXValueChosen(player1, 3);

        GameData simulation = gd.simulationCopy();
        gs.handleInteractionAnswer(simulation, player2, new InteractionAnswer.NumberChosen(1));

        assertThat(simulation.getLife(player1.getId())).isEqualTo(17);
        assertThat(simulation.getLife(player2.getId())).isEqualTo(9);
        harness.assertLife(player1, 20);
        harness.handleXValueChosen(player2, 5);
        harness.assertLife(player1, 8);
        harness.assertLife(player2, 15);
    }

    /** Seats a third player last, so turn order is player 1, player 2, then the third player. */
    private Player seatThirdPlayer() {
        UUID player3Id = UUID.randomUUID();
        Player player3 = new Player(player3Id, "Charlie");
        gd.playerIds.add(player3Id);
        gd.orderedPlayerIds.add(player3Id);
        gd.playerNames.add("Charlie");
        gd.playerIdToName.put(player3Id, "Charlie");
        gd.playerDecks.put(player3Id, new ArrayList<>());
        gd.playerHands.put(player3Id, new ArrayList<>());
        gd.playerBattlefields.put(player3Id, new ArrayList<>());
        gd.playerGraveyards.put(player3Id, new ArrayList<>());
        gd.playerCommandZones.put(player3Id, new ArrayList<>());
        gd.playerManaPools.put(player3Id, new ManaPool());
        gd.playerLifeTotals.put(player3Id, 20);
        harness.getSessionManager().registerPlayer(new FakeConnection("conn-3"), player3Id, "Charlie");
        return player3;
    }

    @Test
    @DisplayName("A request to resolve again left by an earlier step doesn't make the players choose twice")
    void staleRerunRequestDoesNotAskAgain() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castGoblinGame();
        harness.handleXValueChosen(player1, 3);
        gd.rerunCurrentEffectAfterInteraction = true;

        harness.handleXValueChosen(player2, 5);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 8);
        harness.assertLife(player2, 15);
    }

    private void castGoblinGame() {
        harness.castFromHand(player1, new GoblinGame(), "{5}{R}{R}");
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
    }
}
