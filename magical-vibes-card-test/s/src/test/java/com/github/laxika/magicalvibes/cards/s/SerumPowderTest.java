package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SerumPowder.class, DarksteelCitadel.class})
class SerumPowderTest extends BaseCardTest {

    @Test
    @DisplayName("tap ability adds one colorless mana")
    void tapAbilityAddsColorlessMana() {
        harness.addToBattlefield(player1, new SerumPowder());

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("mulligan action exiles the hand and draws the same number of cards")
    void mulliganActionExilesHandAndDrawsSameNumber() throws Exception {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData gameData = mulliganHarness.getGameData();
        UUID previousDecisionId = gameData.playerMulliganDecisionIds.get(player.getId());
        List<GameEventFact> emittedFacts = new ArrayList<>();
        SerumPowder serumPowder = new SerumPowder();
        Card handCard = new DarksteelCitadel();
        Card libraryCardOne = new DarksteelCitadel();
        Card libraryCardTwo = new DarksteelCitadel();

        mulliganHarness.setHand(player, List.of(serumPowder, handCard));
        mulliganHarness.setLibrary(player, List.of(libraryCardOne, libraryCardTwo));

        try (AutoCloseable ignored = mulliganHarness.subscribeToGameEvents(batch ->
                batch.events().forEach(envelope -> emittedFacts.add(envelope.fact())))) {
            mulliganHarness.getGameService().mulligan(gameData, player);

            assertThat(gameData.interaction.isAwaitingInput()).isTrue();
            mulliganHarness.handleMayAbilityChosen(player, true);
        }

        assertThat(gameData.getPlayerExiledCards(player.getId())).containsExactly(serumPowder, handCard);
        assertThat(gameData.playerHands.get(player.getId())).containsExactly(libraryCardOne, libraryCardTwo);
        assertThat(gameData.playerDecks.get(player.getId())).isEmpty();
        assertThat(gameData.mulliganCounts).containsEntry(player.getId(), 0);
        assertThat(gameData.status).isEqualTo(GameStatus.MULLIGAN);
        UUID nextDecisionId = gameData.playerMulliganDecisionIds.get(player.getId());
        assertThat(nextDecisionId).isNotNull().isNotEqualTo(previousDecisionId);
        assertThat(emittedFacts).filteredOn(GameEventFact.DecisionRequested.class::isInstance)
                .extracting(GameEventFact.DecisionRequested.class::cast)
                .anySatisfy(decision -> {
                    assertThat(decision.decisionId()).isEqualTo(nextDecisionId);
                    assertThat(decision.decidingPlayerId()).isEqualTo(player.getId());
                    assertThat(decision.decisionKind()).isEqualTo(GameEventFact.DecisionKind.MULLIGAN);
                });
    }

    @Test
    @DisplayName("declining the mulligan action takes a normal mulligan")
    void decliningMulliganActionTakesNormalMulligan() {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData gameData = mulliganHarness.getGameData();

        mulliganHarness.setHand(player, List.of(new SerumPowder(),
                new DarksteelCitadel()));
        mulliganHarness.setLibrary(player, List.of(
                new DarksteelCitadel(),
                new DarksteelCitadel(),
                new DarksteelCitadel(),
                new DarksteelCitadel(),
                new DarksteelCitadel(),
                new DarksteelCitadel(),
                new DarksteelCitadel()));

        mulliganHarness.getGameService().mulligan(gameData, player);
        mulliganHarness.handleMayAbilityChosen(player, false);

        assertThat(gameData.getPlayerExiledCards(player.getId())).isEmpty();
        assertThat(gameData.playerHands.get(player.getId())).hasSize(7);
        assertThat(gameData.mulliganCounts).containsEntry(player.getId(), 1);
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("using Serum Powder does not consume a mulligan")
    void usingSerumPowderStillAllowsNormalMulligan() {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData gameData = mulliganHarness.getGameData();
        SerumPowder serumPowder = new SerumPowder();
        DarksteelCitadel handCard = new DarksteelCitadel();
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            library.add(new DarksteelCitadel());
        }

        mulliganHarness.setHand(player, List.of(serumPowder, handCard));
        mulliganHarness.setLibrary(player, library);

        mulliganHarness.getGameService().mulligan(gameData, player);
        mulliganHarness.handleMayAbilityChosen(player, true);

        assertThat(gameData.mulliganCounts).containsEntry(player.getId(), 0);
        mulliganHarness.getGameService().mulligan(gameData, player);

        assertThat(gameData.getPlayerExiledCards(player.getId())).containsExactly(serumPowder, handCard);
        assertThat(gameData.playerHands.get(player.getId())).hasSize(7);
        assertThat(gameData.playerDecks.get(player.getId())).isEmpty();
        assertThat(gameData.mulliganCounts).containsEntry(player.getId(), 1);
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("a Serum Powder drawn after using one can be used as well")
    void drawnSerumPowderCanBeUsedAfterAnEarlierPowder() {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData gameData = mulliganHarness.getGameData();
        SerumPowder firstSerumPowder = new SerumPowder();
        SerumPowder secondSerumPowder = new SerumPowder();
        DarksteelCitadel firstHandCard = new DarksteelCitadel();
        DarksteelCitadel firstDrawnCard = new DarksteelCitadel();
        DarksteelCitadel secondDrawnCard = new DarksteelCitadel();
        DarksteelCitadel thirdDrawnCard = new DarksteelCitadel();
        List<Card> library = new ArrayList<>(List.of(
                secondSerumPowder, firstDrawnCard, secondDrawnCard, thirdDrawnCard));
        for (int i = 0; i < 7; i++) {
            library.add(new DarksteelCitadel());
        }

        mulliganHarness.setHand(player, List.of(firstSerumPowder, firstHandCard));
        mulliganHarness.setLibrary(player, library);

        mulliganHarness.getGameService().mulligan(gameData, player);
        mulliganHarness.handleMayAbilityChosen(player, true);
        mulliganHarness.getGameService().mulligan(gameData, player);
        mulliganHarness.handleMayAbilityChosen(player, true);

        assertThat(gameData.getPlayerExiledCards(player.getId()))
                .containsExactly(firstSerumPowder, firstHandCard, secondSerumPowder, firstDrawnCard);
        assertThat(gameData.playerHands.get(player.getId()))
                .containsExactly(secondDrawnCard, thirdDrawnCard);
        assertThat(gameData.mulliganCounts).containsEntry(player.getId(), 0);
        assertThat(gameData.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void anEmptyLibraryDuringPregameDrawDefersTheLossUntilPlayBegins() {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData game = mulliganHarness.getGameData();
        mulliganHarness.setHand(player, List.of(new SerumPowder()));
        mulliganHarness.setLibrary(player, List.of());
        mulliganHarness.getGameService().mulligan(game, player);
        mulliganHarness.handleMayAbilityChosen(player, true);
        assertThat(game.status).isEqualTo(GameStatus.MULLIGAN);
        assertThat(game.gameResult).isNull();
        assertThat(game.playersAttemptedDrawFromEmptyLibrary).contains(player.getId());
        assertThat(game.playerHands.get(player.getId())).isEmpty();
    }

    @Test
    @DisplayName("ordinary mulligans must bottom cards before Serum Powder can be used")
    void ordinaryMulliganRequiresBottomingBeforePowderDecision() {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData game = mulliganHarness.getGameData();
        SerumPowder powder = new SerumPowder();
        List<Card> cards = new ArrayList<>(List.of(powder));
        for (int i = 0; i < 6; i++) {
            cards.add(new DarksteelCitadel());
        }
        mulliganHarness.setHand(player, List.of());
        mulliganHarness.setLibrary(player, cards);

        mulliganHarness.getGameService().mulligan(game, player);

        assertThat(game.playerNeedsToBottom).containsEntry(player.getId(), 1);
        List<Card> hand = game.playerHands.get(player.getId());
        int bottomIndex = hand.getFirst() == powder ? 1 : 0;
        Card bottomedCard = hand.get(bottomIndex);
        mulliganHarness.getGameService().bottomCards(game, player, List.of(bottomIndex));
        assertThat(game.playerKeptHand).doesNotContain(player.getId());
        assertThat(game.playerHands.get(player.getId())).hasSize(6).contains(powder);

        List<Card> replacements = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            replacements.add(new DarksteelCitadel());
        }
        List<Card> library = new ArrayList<>(replacements);
        library.add(bottomedCard);
        mulliganHarness.setLibrary(player, library);
        List<Card> exiledHand = new ArrayList<>(game.playerHands.get(player.getId()));
        mulliganHarness.getGameService().mulligan(game, player);
        mulliganHarness.handleMayAbilityChosen(player, true);

        assertThat(game.getPlayerExiledCards(player.getId())).containsExactlyElementsOf(exiledHand);
        assertThat(game.playerHands.get(player.getId())).containsExactlyElementsOf(replacements);
        assertThat(game.playerDecks.get(player.getId())).containsExactly(bottomedCard);
        assertThat(game.mulliganCounts).containsEntry(player.getId(), 1);
        mulliganHarness.getGameService().keepHand(game, player);
        assertThat(game.playerNeedsToBottom).doesNotContainKey(player.getId());
        assertThat(game.playerHands.get(player.getId())).hasSize(6);
    }

    @Test
    @DisplayName("keeping a hand that was bottomed before keeping puts nothing more on the bottom")
    void keepingEarlyBottomedHandBottomsNothingMore() {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        GameData game = mulliganHarness.getGameData();
        SerumPowder powder = new SerumPowder();
        List<Card> cards = new ArrayList<>(List.of(powder));
        for (int i = 0; i < 6; i++) {
            cards.add(new DarksteelCitadel());
        }
        mulliganHarness.setHand(player, List.of());
        mulliganHarness.setLibrary(player, cards);

        mulliganHarness.getGameService().mulligan(game, player);
        int bottomIndex = game.playerHands.get(player.getId()).getFirst() == powder ? 1 : 0;
        mulliganHarness.getGameService().bottomCards(game, player, List.of(bottomIndex));
        mulliganHarness.getGameService().keepHand(game, player);

        assertThat(game.playerKeptHand).contains(player.getId());
        assertThat(game.playerNeedsToBottom).doesNotContainKey(player.getId());
        assertThat(game.playerHands.get(player.getId())).hasSize(6).contains(powder);
    }

    @ParameterizedTest(name = "accepted: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("an opponent refused while the mulligan action was pending is asked for their decision again")
    void answeringMulliganActionAsksRefusedOpponentAgain(boolean accepted) throws Exception {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        Player opponent = mulliganHarness.getPlayer2();
        GameData game = mulliganHarness.getGameData();
        giveSerumPowderHand(mulliganHarness, player);
        UUID opponentDecisionId = game.playerMulliganDecisionIds.get(opponent.getId());

        mulliganHarness.getGameService().mulligan(game, player);
        assertThatThrownBy(() -> mulliganHarness.getGameService().mulligan(game, opponent))
                .isInstanceOf(IllegalStateException.class);
        List<UUID> askedOpponent = answerRecordingDecisionsOf(mulliganHarness, player, accepted, opponent);

        assertThat(askedOpponent).containsExactly(opponentDecisionId);
        mulliganHarness.getGameService().mulligan(game, opponent);
        assertThat(game.mulliganCounts).containsEntry(opponent.getId(), 1);
    }

    @Test
    @DisplayName("an opponent who already kept is not asked again once the mulligan action is answered")
    void answeringMulliganActionDoesNotAskOpponentWhoKept() throws Exception {
        GameTestHarness mulliganHarness = new GameTestHarness();
        Player player = mulliganHarness.getPlayer1();
        Player opponent = mulliganHarness.getPlayer2();
        GameData game = mulliganHarness.getGameData();
        giveSerumPowderHand(mulliganHarness, player);

        mulliganHarness.getGameService().keepHand(game, opponent);
        mulliganHarness.getGameService().mulligan(game, player);

        assertThat(answerRecordingDecisionsOf(mulliganHarness, player, true, opponent)).isEmpty();
    }

    private static void giveSerumPowderHand(GameTestHarness mulliganHarness, Player player) {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            library.add(new DarksteelCitadel());
        }
        mulliganHarness.setHand(player, List.of(new SerumPowder(), new DarksteelCitadel()));
        mulliganHarness.setLibrary(player, library);
    }

    /** Answers {@code player}'s mulligan action and returns the mulligan decisions {@code asked} is sent for it. */
    private static List<UUID> answerRecordingDecisionsOf(GameTestHarness mulliganHarness, Player player,
                                                         boolean accepted, Player asked) throws Exception {
        List<UUID> decisionIds = new ArrayList<>();
        try (AutoCloseable ignored = mulliganHarness.subscribeToGameEvents(batch ->
                batch.events().forEach(envelope -> {
                    if (envelope.fact() instanceof GameEventFact.DecisionRequested decision
                            && decision.decisionKind() == GameEventFact.DecisionKind.MULLIGAN
                            && decision.decidingPlayerId().equals(asked.getId())) {
                        decisionIds.add(decision.decisionId());
                    }
                }))) {
            mulliganHarness.handleMayAbilityChosen(player, accepted);
        }
        return decisionIds;
    }

    @Test
    @DisplayName("the mana ability taps Serum Powder and does not use the stack")
    void manaAbilityTapsPowderWithoutUsingStack() {
        var powder = harness.addToBattlefieldAndReturn(player1, new SerumPowder());

        harness.activateAbility(player1, 0, null, null);

        assertThat(powder.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

}
