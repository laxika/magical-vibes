package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ActingSeatTest {

    private UUID player1Id;
    private UUID player2Id;
    private GameData gameData;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "acting seat", player1Id, "Player 1");
        gameData.playerIds.add(player1Id);
        gameData.playerIds.add(player2Id);
        gameData.orderedPlayerIds.add(player1Id);
        gameData.orderedPlayerIds.add(player2Id);
        gameData.playerIdToName.put(player2Id, "Player 2");
        gameData.activePlayerId = player2Id;
    }

    private void control(UUID controllerId, UUID controlledId) {
        gameData.controlPlayer("Test", null, controllerId, controlledId, Duration.PERMANENT, false);
    }

    @Nested
    @DisplayName("Without player control")
    class WithoutControl {

        @Test
        @DisplayName("Every message decides for its sender")
        void senderDecidesForThemselves() {
            ActingSeat seat = ActingSeat.forDecision(gameData, player2Id);

            assertThat(seat.seatId()).isEqualTo(player2Id);
            assertThat(seat.forAnotherPlayer()).isFalse();
            assertThat(ActingSeat.of(gameData, player1Id).seatId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("Nobody is controlled and every prompt goes to its deciding player")
        void noControlledPlayer() {
            assertThat(ActingSeat.controlledPlayer(gameData)).isNull();
            assertThat(ActingSeat.controllerOf(gameData, player2Id)).isNull();
            assertThat(ActingSeat.decisionRecipient(gameData, player2Id)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Nobody sees for another player")
        void nobodySeesForAnotherPlayer() {
            assertThat(ActingSeat.alsoSeesFor(gameData, player1Id)).isNull();
            assertThat(ActingSeat.alsoSeesFor(gameData, player2Id)).isNull();
        }

        @Test
        @DisplayName("Each player sends their own decisions")
        void eachPlayerSendsForThemselves() {
            Player seat = new Player(player2Id, "Player 2");

            assertThat(ActingSeat.senderFor(gameData, seat)).isSameAs(seat);
        }

        @Test
        @DisplayName("Each player's game state offers their own plays")
        void eachPlayerViewsForThemselves() {
            assertThat(ActingSeat.viewSeat(gameData, player1Id)).isEqualTo(player1Id);
            assertThat(ActingSeat.viewSeat(gameData, player2Id)).isEqualTo(player2Id);
            Player seat = new Player(player2Id, "Player 2");
            assertThat(ActingSeat.senderFor(gameData, seat)).isSameAs(seat);
        }
    }

    @Nested
    @DisplayName("While player 1 controls player 2")
    class WhileControlling {

        @BeforeEach
        void controlPlayer2() {
            control(player1Id, player2Id);
        }

        @Test
        @DisplayName("The controller's message decides for the controlled player holding priority")
        void controllerDecidesForControlledPriorityHolder() {
            ActingSeat seat = ActingSeat.forDecision(gameData, player1Id);

            assertThat(seat.seatId()).isEqualTo(player2Id);
            assertThat(seat.forAnotherPlayer()).isTrue();
            assertThat(seat.seat(gameData).getId()).isEqualTo(player2Id);
            assertThat(seat.seat(gameData).getUsername()).isEqualTo("Player 2");
        }

        @Test
        @DisplayName("The controller holding priority themselves decides for themselves")
        void controllerWithOwnPriorityDecidesForThemselves() {
            gameData.priorityPassedBy.add(player2Id);

            ActingSeat seat = ActingSeat.forDecision(gameData, player1Id);

            assertThat(seat.seatId()).isEqualTo(player1Id);
            assertThat(seat.forAnotherPlayer()).isFalse();
        }

        @Test
        @DisplayName("The controller answers a prompt the controlled player is deciding")
        void controllerDecidesControlledPlayersPrompt() {
            gameData.priorityHolderId = player1Id;
            gameData.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player2Id));

            assertThat(ActingSeat.forDecision(gameData, player1Id).seatId()).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("The controller answers their own prompt as themselves")
        void controllerDecidesOwnPrompt() {
            gameData.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1Id));

            assertThat(ActingSeat.forDecision(gameData, player1Id).seatId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("Nobody holds priority while a subgame is played, so the controller decides for themselves")
        void controllerDecidesForThemselvesDuringSubgame() {
            gameData.waitingForSubgame = true;

            assertThat(ActingSeat.of(gameData, player1Id).seatId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("The controlled player's own decisions are refused")
        void controlledSenderIsRefused() {
            assertThatThrownBy(() -> ActingSeat.forDecision(gameData, player2Id))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage(ActingSeat.CONTROLLED_SENDER_REFUSAL);
        }

        @Test
        @DisplayName("Prompts the controlled player decides go to the controller")
        void controlledPlayersPromptsGoToTheController() {
            assertThat(ActingSeat.controlledPlayer(gameData)).isEqualTo(player2Id);
            assertThat(ActingSeat.controllerOf(gameData, player2Id)).isEqualTo(player1Id);
            assertThat(ActingSeat.controllerOf(gameData, player1Id)).isNull();
            assertThat(ActingSeat.decisionRecipient(gameData, player2Id)).isEqualTo(player1Id);
            assertThat(ActingSeat.decisionRecipient(gameData, player1Id)).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("The controller also sees for the controlled player, whoever is deciding now")
        void controllerAlsoSeesForControlledPlayer() {
            gameData.priorityPassedBy.add(player2Id);

            assertThat(ActingSeat.alsoSeesFor(gameData, player1Id)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("The controlled player sees for nobody else, and a null viewer sees for nobody")
        void controlledPlayerSeesForNobody() {
            assertThat(ActingSeat.alsoSeesFor(gameData, player2Id)).isNull();
            assertThat(ActingSeat.alsoSeesFor(gameData, null)).isNull();
        }

        @Test
        @DisplayName("The controller sends the decisions of the controlled player holding priority")
        void controllerSendsForControlledPriorityHolder() {
            gameData.playerIdToName.put(player1Id, "Player 1");

            Player sender = ActingSeat.senderFor(gameData, new Player(player2Id, "Player 2"));

            assertThat(sender.getId()).isEqualTo(player1Id);
            assertThat(sender.getUsername()).isEqualTo("Player 1");
        }

        @Test
        @DisplayName("The controller sends the answer to a prompt the controlled player is deciding")
        void controllerSendsForControlledPlayersPrompt() {
            gameData.priorityHolderId = player1Id;
            gameData.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player2Id));

            assertThat(ActingSeat.senderFor(gameData, new Player(player2Id, "Player 2")).getId())
                    .isEqualTo(player1Id);
        }

        @Test
        @DisplayName("The controlled player not deciding now sends as themselves, so the controller's turn isn't taken")
        void controlledPlayerNotDecidingSendsAsThemselves() {
            gameData.priorityPassedBy.add(player2Id);
            Player seat = new Player(player2Id, "Player 2");

            assertThat(ActingSeat.senderFor(gameData, seat)).isSameAs(seat);
        }

        @Test
        @DisplayName("The controller sends their own decisions")
        void controllerSendsForThemselves() {
            Player seat = new Player(player1Id, "Player 1");

            assertThat(ActingSeat.senderFor(gameData, seat)).isSameAs(seat);
        }

        @Test
        @DisplayName("The controller's game state offers the controlled player's plays, whoever is deciding now")
        void controllerViewsForControlledPlayer() {
            gameData.priorityPassedBy.add(player2Id);

            assertThat(ActingSeat.viewSeat(gameData, player1Id)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("The controlled player's game state offers no plays, nor does a null viewer's")
        void controlledPlayerViewsForNobody() {
            assertThat(ActingSeat.viewSeat(gameData, player2Id)).isNull();
            assertThat(ActingSeat.viewSeat(gameData, null)).isNull();
        }
    }

    @Nested
    @DisplayName("While a player controls themselves")
    class WhileControllingThemselves {

        @BeforeEach
        void controlPlayer2ByThemselves() {
            control(player2Id, player2Id);
        }

        @Test
        @DisplayName("Controlling yourself controls nobody")
        void selfControlIsNoControl() {
            assertThat(ActingSeat.controlledPlayer(gameData)).isNull();
            assertThat(ActingSeat.controllerOf(gameData, player2Id)).isNull();
            assertThat(ActingSeat.decisionRecipient(gameData, player2Id)).isEqualTo(player2Id);
            assertThat(ActingSeat.alsoSeesFor(gameData, player2Id)).isNull();
            assertThat(ActingSeat.viewSeat(gameData, player2Id)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("The player still makes their own decisions")
        void selfControlledPlayerDecidesForThemselves() {
            ActingSeat seat = ActingSeat.forDecision(gameData, player2Id);

            assertThat(seat.seatId()).isEqualTo(player2Id);
            assertThat(seat.forAnotherPlayer()).isFalse();
        }
    }
}
