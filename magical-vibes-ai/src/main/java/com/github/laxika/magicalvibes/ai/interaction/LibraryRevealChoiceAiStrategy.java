package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Answers library reveal choices (Lead the Stampede, Commune with Nature, Sword-Point
 * Diplomacy, Ao, the Dawn Sky, …): the AI chooses as many allowed valid cards as the choice's
 * limits let it, except for punisher reveals (a life cost per selection), where it denies nothing
 * to avoid paying life.
 *
 * <p>The selection honours every limit the engine validates the answer against — the maximum
 * count, a shared total mana value bound and a different-powers requirement — because a rejected
 * answer leaves the prompt standing and the AI would resend the same illegal answer forever. Under
 * a total mana value bound it takes the most expensive cards that still fit first, falling back to
 * the cheapest-first selection when that does not reach the minimum count.
 */
@Slf4j
class LibraryRevealChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.LibraryRevealChoice> {

    @Override
    public Class<PendingInteraction.LibraryRevealChoice> handledType() {
        return PendingInteraction.LibraryRevealChoice.class;
    }

    @Override
    public void answer(PendingInteraction.LibraryRevealChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        List<UUID> chosen;
        if (interaction.lifeCostPerSelection() > 0) {
            // Punisher reveal (e.g. Sword-Point Diplomacy): selecting cards costs life.
            // AI denies nothing to avoid paying life.
            chosen = List.of();
            log.info("AI: Denying 0 revealed cards (punisher reveal, {} life each) in game {}",
                    interaction.lifeCostPerSelection(), ctx.gameId());
        } else {
            chosen = chooseWithinLimits(interaction, ctx);
            log.info("AI: Choosing {} revealed cards in game {}", chosen.size(), ctx.gameId());
        }
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardsChosen(chosen));
    }

    private List<UUID> chooseWithinLimits(PendingInteraction.LibraryRevealChoice interaction,
                                          AiInteractionContext ctx) {
        // A zero maximum (e.g. Kayla's Reconstruction cast with X=0) means that no valid card may
        // be selected; it does not mean that the choice is unlimited.
        int maxCount = Math.max(0, interaction.maxCount());
        Map<UUID, Card> revealedById = new HashMap<>();
        for (Card card : interaction.allCards()) {
            revealedById.putIfAbsent(card.getId(), card);
        }
        List<UUID> candidates = new ArrayList<>(new LinkedHashSet<>(interaction.validCardIds()));

        if (interaction.totalManaValueBound() == null) {
            return greedySelection(candidates, maxCount, null, interaction, revealedById, ctx);
        }

        Comparator<UUID> byManaValue = Comparator.comparingInt(id -> manaValue(id, revealedById, ctx));
        List<UUID> expensiveFirst = new ArrayList<>(candidates);
        expensiveFirst.sort(byManaValue.reversed());
        List<UUID> chosen = greedySelection(expensiveFirst, maxCount, interaction.totalManaValueBound(),
                interaction, revealedById, ctx);
        if (chosen.size() >= interaction.minCount()) {
            return chosen;
        }
        List<UUID> cheapestFirst = new ArrayList<>(candidates);
        cheapestFirst.sort(byManaValue);
        return greedySelection(cheapestFirst, maxCount, interaction.totalManaValueBound(),
                interaction, revealedById, ctx);
    }

    private List<UUID> greedySelection(List<UUID> ordered, int maxCount, Integer totalManaValueBound,
                                       PendingInteraction.LibraryRevealChoice interaction,
                                       Map<UUID, Card> revealedById, AiInteractionContext ctx) {
        List<UUID> chosen = new ArrayList<>();
        Set<Integer> chosenPowers = new HashSet<>();
        int remainingManaValue = totalManaValueBound == null ? Integer.MAX_VALUE : totalManaValueBound;
        for (UUID cardId : ordered) {
            if (chosen.size() >= maxCount) {
                break;
            }
            int manaValue = manaValue(cardId, revealedById, ctx);
            if (manaValue > remainingManaValue) {
                continue;
            }
            Card card = revealedById.get(cardId);
            if (interaction.requireDistinctPowers() && card != null) {
                Integer power = ctx.gameQueryService().getEffectiveCardPower(ctx.gameData(), card);
                if (!chosenPowers.add(power == null ? 0 : power)) {
                    continue;
                }
            }
            chosen.add(cardId);
            remainingManaValue -= manaValue;
        }
        return chosen;
    }

    private static int manaValue(UUID cardId, Map<UUID, Card> revealedById, AiInteractionContext ctx) {
        Card card = revealedById.get(cardId);
        return card == null ? 0 : ctx.gameData().manaValueOf(card);
    }
}
