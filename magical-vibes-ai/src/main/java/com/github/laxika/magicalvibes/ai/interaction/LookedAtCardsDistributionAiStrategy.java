package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Answers a looked-at cards distribution: ranks the cards (a nonland before a land, then the higher mana value) and
 * gives the best card to the most useful destination: the hand, then the top of the library (drawn next), then exile
 * (playable this turn where the effect allows it), then the bottom of the library, then the graveyard.
 */
@Slf4j
class LookedAtCardsDistributionAiStrategy
        implements AiInteractionStrategy<PendingInteraction.LookedAtCardsDistribution> {

    private static final List<LookDestination> PREFERENCE = List.of(LookDestination.HAND,
            LookDestination.TOP_OF_LIBRARY, LookDestination.EXILE, LookDestination.BOTTOM_OF_LIBRARY,
            LookDestination.GRAVEYARD);

    @Override
    public Class<PendingInteraction.LookedAtCardsDistribution> handledType() {
        return PendingInteraction.LookedAtCardsDistribution.class;
    }

    @Override
    public void answer(PendingInteraction.LookedAtCardsDistribution interaction, AiInteractionContext ctx)
            throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }
        List<Integer> cardIndices = distribute(interaction, ctx.gameData());
        log.info("AI: Distributing looked-at cards {} to {} in game {}", cardIndices, interaction.destinations(),
                ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardDistribution(cardIndices));
    }

    /** For each destination of {@code interaction}, the index of the card the AI puts there. */
    static List<Integer> distribute(PendingInteraction.LookedAtCardsDistribution interaction, GameData gameData) {
        List<Card> cards = interaction.cards();
        List<Integer> cardsBestFirst = IntStream.range(0, cards.size()).boxed()
                .sorted(Comparator.<Integer, Boolean>comparing(i -> cards.get(i).hasType(CardType.LAND))
                        .thenComparing(i -> -gameData.manaValueOf(cards.get(i))))
                .toList();
        List<Integer> destinationsBestFirst = IntStream.range(0, interaction.destinations().size()).boxed()
                .sorted(Comparator.comparingInt(d -> PREFERENCE.indexOf(interaction.destinations().get(d))))
                .toList();
        List<Integer> cardIndices = new ArrayList<>(cards.size());
        for (int i = 0; i < cards.size(); i++) {
            cardIndices.add(null);
        }
        for (int rank = 0; rank < cards.size(); rank++) {
            cardIndices.set(destinationsBestFirst.get(rank), cardsBestFirst.get(rank));
        }
        return cardIndices;
    }
}
