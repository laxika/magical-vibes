package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class YesNoAndOrderPromptAiAnswersTest {

    private static final UUID AI = UUID.randomUUID();
    private static final Card LAND = card("Land", CardType.LAND, null);
    private static final Card CHEAP = card("Cheap", CardType.INSTANT, "{1}");
    private static final Card EXPENSIVE = card("Expensive", CardType.INSTANT, "{5}");
    private static final List<Card> LOOKED_AT = List.of(LAND, EXPENSIVE, CHEAP);

    static Stream<Arguments> prompts() {
        return Stream.of(
                yesNo("plays from the first pile when it is worth more", true,
                        question(new YesNoContext.PlayFromPile(
                                List.of(EXPENSIVE.getId()), List.of(CHEAP.getId(), LAND.getId())))),
                yesNo("plays from the second pile when it is worth more", false,
                        question(new YesNoContext.PlayFromPile(
                                List.of(CHEAP.getId(), LAND.getId()), List.of(EXPENSIVE.getId())))),
                yesNo("plays from the first of two equal piles", true,
                        question(new YesNoContext.PlayFromPile(
                                List.of(CHEAP.getId()), List.of(LAND.getId())))),
                yesNo("turns the first pile face up", true,
                        question(new YesNoContext.TurnPileFaceUp())),
                yesNo("gives its opponent the first pile", true,
                        question(new YesNoContext.PileToHand())),
                yesNo("stops revealing cards for life", false,
                        question(new YesNoContext.RevealNextCardForLife("Source"))),
                yesNo("stops sacrificing", false,
                        question(new YesNoContext.SacrificeAgain("Source"))),
                yesNo("puts the exiled permanent card onto the battlefield", true,
                        question(new YesNoContext.PutExiledPermanentOntoBattlefield(LAND.getId(), "Source"))),
                yesNo("doesn't pay life to look at more cards", false,
                        question(new YesNoContext.PayLifeToLookAtMore(LOOKED_AT))),
                order("looked-at cards go on top cheapest first, lands last", List.of(2, 1, 0),
                        ordering(LOOKED_AT, new CardOrderContext.LookedAtLibraryCards(false))),
                order("looked-at cards go on the bottom cheapest first, lands last", List.of(2, 1, 0),
                        ordering(LOOKED_AT, new CardOrderContext.LookedAtLibraryCards(true))),
                order("no looked-at cards are ordered too", List.of(),
                        ordering(List.of(), new CardOrderContext.LookedAtLibraryCards(false))),
                order("its hand is revealed as it is held", List.of(0, 1, 2),
                        ordering(LOOKED_AT, new CardOrderContext.HandRevealOrder(
                                card("Source", CardType.CREATURE, "{2}"), UUID.randomUUID(), UUID.randomUUID()))));
    }

    private static PendingInteraction question(YesNoContext context) {
        return new PendingInteraction.YesNoPick(AI, GameText.plain("Yes?"), true, context);
    }

    private static PendingInteraction ordering(List<Card> cards, CardOrderContext context) {
        return PendingInteraction.LibraryReorder.forContext(AI, cards, false, "Order", context);
    }

    private static Arguments yesNo(String description, boolean accepted, PendingInteraction interaction) {
        return Arguments.of(Named.of(description, interaction), new InteractionAnswer.MayAbilityChosen(accepted));
    }

    private static Arguments order(String description, List<Integer> order, PendingInteraction interaction) {
        return Arguments.of(Named.of(description, interaction), new InteractionAnswer.CardOrder(order));
    }

    private static Card card(String name, CardType type, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        card.setManaCost(manaCost);
        return card;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("prompts")
    @DisplayName("The AI answers each yes/no and order prompt with its usual answer")
    @SuppressWarnings("unchecked")
    void answers(PendingInteraction interaction, InteractionAnswer expected) throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        LOOKED_AT.forEach(card -> gameData.addToExile(AI, card));

        ((AiInteractionStrategy<PendingInteraction>) AiInteractionStrategies.forInteraction(interaction)).answer(
                interaction, new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class),
                        gameActions));

        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameActions).answerInteraction(answer.capture());
        assertThat(answer.getValue()).isEqualTo(expected);
    }
}
