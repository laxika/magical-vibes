package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PerpetualCardChange;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class HandCardPromptAiAnswersTest {

    private static final int LAND = 0;
    private static final int BOLT = 1;
    private static final int BEARS = 2;
    private static final int ANGEL = 3;

    enum Difficulty { EASY, MEDIUM, HARD }

    @FunctionalInterface
    interface Prompt {
        PendingInteraction open(UUID chooserId, UUID opponentId);
    }

    static Stream<Arguments> prompts() {
        Card source = new GrizzlyBears();
        List<Integer> all = List.of(LAND, BOLT, BEARS, ANGEL);
        List<Integer> creatures = List.of(BEARS, ANGEL);
        return Stream.of(
                        ownHand("a card to exchange for one outside the game", all, (ai, opponent) ->
                                new CardChoiceContext.ExchangeWithOutsideGameCard(source)),
                        ownHand("a card whose mana value is guessed", all, (ai, opponent) ->
                                new CardChoiceContext.GuessManaValue(opponent, source, 4, null)),
                        ownHand("a creature card to grow perpetually", creatures, (ai, opponent) ->
                                new CardChoiceContext.ChangePerpetually(new PerpetualCardChange.Boost(1, 1))),
                        ownHand("a card to change perpetually", all, (ai, opponent) ->
                                new CardChoiceContext.ChangePerpetually(new PerpetualCardChange.Boost(1, 1))),
                        ownHand("a card to exile for a planar ability", all, (ai, opponent) ->
                                new CardChoiceContext.PlanarAbilityCost(UUID.randomUUID(), 0, 0, null, null)),
                        ownHand("a card every player chooses in secret", all, (ai, opponent) ->
                                new CardChoiceContext.ChooseSecretlyThenReveal(List.of(opponent), Map.of(), "Source")),
                        ownHandPrompt("a card to gain an ability perpetually, or none", creatures, (ai, opponent) ->
                                new PendingInteraction.HandCardPick(ai, ai, creatures, true, GameText.plain("Choose"),
                                        new CardChoiceContext.ChangePerpetually(List.of(), null))),
                        Stream.of(Difficulty.values()).map(difficulty -> Arguments.of(
                                "a card in the opponent's hand for them to play", difficulty,
                                (Prompt) (ai, opponent) -> new PendingInteraction.HandCardPick(
                                        ai, opponent, all, false, GameText.plain("Choose"),
                                        new CardChoiceContext.ControlledPlayerPlays(opponent)), ANGEL)))
                .flatMap(cases -> cases);
    }

    private static Stream<Arguments> ownHand(String description, List<Integer> offered,
                                             BiFunction<UUID, UUID, CardChoiceContext> context) {
        return ownHandPrompt(description, offered, (ai, opponent) -> PendingInteraction.HandCardPick.fromOwnHand(
                ai, offered, "Choose", context.apply(ai, opponent)));
    }

    private static Stream<Arguments> ownHandPrompt(String description, List<Integer> offered, Prompt prompt) {
        boolean landOffered = offered.contains(LAND);
        return Stream.of(
                Arguments.of(description, Difficulty.EASY, prompt, ANGEL),
                Arguments.of(description, Difficulty.MEDIUM, prompt, landOffered ? LAND : BEARS),
                Arguments.of(description, Difficulty.HARD, prompt, landOffered ? BOLT : ANGEL));
    }

    @ParameterizedTest(name = "{1}: {0}")
    @MethodSource("prompts")
    @DisplayName("Each AI answers a hand card prompt with its usual card")
    void answers(String description, Difficulty difficulty, Prompt prompt, int expectedIndex) {
        GameTestHarness harness = new GameTestHarness();
        Player ai = harness.getPlayer1();
        Player opponent = harness.getPlayer2();
        harness.skipMulligan();
        harness.setHand(ai, hand());
        harness.setHand(opponent, hand());
        GameData gd = harness.getGameData();
        GameService gameService = mock(GameService.class);
        gd.interaction.beginInteraction(prompt.open(ai.getId(), opponent.getId()));

        engine(difficulty, harness, ai, gameService).handleEvent(AiDecisionKind.INTERACTION);

        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameService).handleInteractionAnswer(any(GameData.class), any(Player.class), answer.capture());
        assertThat(answer.getValue()).isEqualTo(new InteractionAnswer.CardIndexChosen(expectedIndex));
    }

    private static List<Card> hand() {
        return List.of(new Forest(), new LightningBolt(), new GrizzlyBears(), new SerraAngel());
    }

    private static AiDecisionEngine engine(Difficulty difficulty, GameTestHarness harness, Player ai,
                                           GameService gameService) {
        UUID gameId = harness.getGameData().id;
        return switch (difficulty) {
            case EASY -> new EasyAiDecisionEngine(gameId, ai, harness.getGameRegistry(), gameService,
                    harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case MEDIUM -> new MediumAiDecisionEngine(gameId, ai, harness.getGameRegistry(), gameService,
                    harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case HARD -> new HardAiDecisionEngine(gameId, ai, harness.getGameRegistry(), gameService,
                    harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
        };
    }
}
