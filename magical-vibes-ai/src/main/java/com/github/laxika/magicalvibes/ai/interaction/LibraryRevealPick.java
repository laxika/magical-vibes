package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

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
 * The cards an AI chooses from a list (Lead the Stampede, Commune with Nature, Moonlight Bargain, Ao, the Dawn Sky, …),
 * in a real game and in a simulated one: as many allowed valid cards as the choice's limits let it, except where each
 * costs it life, where it chooses none.
 *
 * <p>The selection honours every limit the engine validates the answer against — the maximum
 * count, a shared total mana value bound and a different-powers requirement. Under
 * a total mana value bound it takes the most expensive cards that still fit first, falling back to
 * the cheapest-first selection when that does not reach the minimum count.
 */
public final class LibraryRevealPick {

    private LibraryRevealPick() {
    }

    /** The cards chosen for {@code interaction}, the open choice of {@code gameData}. */
    public static List<UUID> of(PendingInteraction.LibraryRevealChoice interaction, GameData gameData,
                                GameQueryService gameQueryService) {
        if (interaction.lifeCostPerSelection() > 0) {
            return List.of();
        }
        // A zero maximum (e.g. Kayla's Reconstruction cast with X=0) means that no valid card may
        // be selected; it does not mean that the choice is unlimited.
        int maxCount = Math.max(0, interaction.maxCount());
        Map<UUID, Card> revealedById = new HashMap<>();
        for (Card card : interaction.allCards()) {
            revealedById.putIfAbsent(card.getId(), card);
        }
        List<UUID> candidates = new ArrayList<>(new LinkedHashSet<>(interaction.validCardIds()));

        if (interaction.totalManaValueBound() == null) {
            return greedySelection(candidates, maxCount, null, interaction, revealedById, gameData, gameQueryService);
        }

        Comparator<UUID> byManaValue = Comparator.comparingInt(id -> manaValue(id, revealedById, gameData));
        List<UUID> expensiveFirst = new ArrayList<>(candidates);
        expensiveFirst.sort(byManaValue.reversed());
        List<UUID> chosen = greedySelection(expensiveFirst, maxCount, interaction.totalManaValueBound(),
                interaction, revealedById, gameData, gameQueryService);
        if (chosen.size() >= interaction.minCount()) {
            return chosen;
        }
        List<UUID> cheapestFirst = new ArrayList<>(candidates);
        cheapestFirst.sort(byManaValue);
        return greedySelection(cheapestFirst, maxCount, interaction.totalManaValueBound(),
                interaction, revealedById, gameData, gameQueryService);
    }

    private static List<UUID> greedySelection(List<UUID> ordered, int maxCount, Integer totalManaValueBound,
                                              PendingInteraction.LibraryRevealChoice interaction,
                                              Map<UUID, Card> revealedById, GameData gameData,
                                              GameQueryService gameQueryService) {
        List<UUID> chosen = new ArrayList<>();
        Set<Integer> chosenPowers = new HashSet<>();
        int remainingManaValue = totalManaValueBound == null ? Integer.MAX_VALUE : totalManaValueBound;
        for (UUID cardId : ordered) {
            if (chosen.size() >= maxCount) {
                break;
            }
            int manaValue = manaValue(cardId, revealedById, gameData);
            if (manaValue > remainingManaValue) {
                continue;
            }
            Card card = revealedById.get(cardId);
            if (interaction.requireDistinctPowers() && card != null) {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                if (!chosenPowers.add(power == null ? 0 : power)) {
                    continue;
                }
            }
            chosen.add(cardId);
            remainingManaValue -= manaValue;
        }
        return chosen;
    }

    private static int manaValue(UUID cardId, Map<UUID, Card> revealedById, GameData gameData) {
        Card card = revealedById.get(cardId);
        return card == null ? 0 : gameData.manaValueOf(card);
    }
}
