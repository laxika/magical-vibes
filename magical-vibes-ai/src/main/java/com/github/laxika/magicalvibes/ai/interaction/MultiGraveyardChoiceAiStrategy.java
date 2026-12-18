package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BattlefieldAndGraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.IndependentlyTargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Answers multi-card selections routed through the graveyard interaction flow. The AI takes legal
 * cards up to the maximum, including zone-specific caps for mixed battlefield/graveyard choices.
 * Aggregate mana-value caps are applied while choosing so an optional selection remains legal.
 * Choices with overlapping target filters use a maximum one-to-one card/filter assignment.
 * When the choice must come from a single graveyard ("... from a single graveyard", Scarab Feast)
 * the AI confines its picks to one graveyard — the one holding the most selectable cards.
 * When the source allows at most one card per graveyard ("up to one target creature card from each
 * graveyard", Afterlife from the Loam; Mysterious Stranger's "for each graveyard"), the AI takes at most
 * one card from each graveyard, as the engine rejects any other selection.
 */
@Slf4j
class MultiGraveyardChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.MultiGraveyardChoice> {

    @Override
    public Class<PendingInteraction.MultiGraveyardChoice> handledType() {
        return PendingInteraction.MultiGraveyardChoice.class;
    }

    @Override
    public void answer(PendingInteraction.MultiGraveyardChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        List<UUID> validIds = interaction.validCardIds();
        if (validIds.isEmpty()) {
            return;
        }

        if (ctx.gameData().graveyardTargetOperation.singleGraveyard) {
            validIds = confineToSingleGraveyard(validIds, ctx);
        }
        if (allowsAtMostOnePerGraveyard(ctx.gameData())) {
            validIds = firstCardOfEachGraveyard(validIds, ctx);
        }

        List<UUID> chosen = chooseCards(validIds, interaction, ctx);

        log.info("AI: Choosing {} cards from graveyard choice in game {}", chosen.size(), ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardsChosen(chosen));
    }

    private List<UUID> chooseCards(
            List<UUID> validIds,
            PendingInteraction.MultiGraveyardChoice interaction,
            AiInteractionContext ctx) {
        int maxCount = interaction.maxCount();
        if (maxCount <= 0) {
            return List.of();
        }
        var costCards = ctx.gameData().graveyardTargetOperation.castCostCards;
        if (costCards != null && costCards.step() != com.github.laxika.magicalvibes.model.CastStep.DELVE) {
            return castCostCards(validIds, interaction, ctx.gameData());
        }
        if (ctx.gameData().graveyardTargetOperation.freeCastGraveyardExile != null || costCards != null) {
            // Cards exiled to pay a free cast's additional cost, or for delve: the least valuable go.
            return validIds.stream().sorted(byManaValue(interaction, ctx.gameData())).limit(maxCount).toList();
        }
        BattlefieldAndGraveyardCardChoosingEffect mixedZoneTargets = mixedZoneTargets(ctx.gameData());
        if (mixedZoneTargets != null) {
            return applyMaximumTotalManaValue(
                    chooseMixedZoneCards(validIds, maxCount, mixedZoneTargets, ctx), interaction, ctx.gameData());
        }
        IndependentlyTargetedGraveyardCardsEffect independentTargets = independentTargets(ctx.gameData());
        if (independentTargets != null && independentTargets.requiresDistinctTargets()) {
            return applyMaximumTotalManaValue(
                    chooseCardsForDistinctFilters(validIds, maxCount, independentTargets, ctx), interaction, ctx.gameData());
        }
        Set<CardType> maxOnePerCardType = maxOnePerCardType(ctx.gameData());
        boolean differentManaValues = ctx.gameData().graveyardTargetOperation.card != null
                && ctx.gameData().graveyardTargetOperation.card.getMultiTargetConstraint()
                == MultiTargetConstraint.DIFFERENT_MANA_VALUES;
        if (maxOnePerCardType.isEmpty() && !differentManaValues) {
            return applyMaximumTotalManaValue(mostValuableFirst(validIds, interaction, ctx), interaction, ctx.gameData());
        }

        Map<CardType, Integer> selectedCounts = new EnumMap<>(CardType.class);
        Set<Integer> selectedManaValues = new java.util.HashSet<>();
        List<UUID> chosen = new ArrayList<>();
        for (UUID cardId : validIds) {
            Card card = ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), cardId);
            if (card == null || hasReachedTypeLimit(card, maxOnePerCardType, selectedCounts)) {
                continue;
            }
            if (differentManaValues && !selectedManaValues.add(ctx.gameData().manaValueOf(card))) {
                continue;
            }
            chosen.add(cardId);
            for (CardType cardType : maxOnePerCardType) {
                if (card.hasType(cardType)) {
                    selectedCounts.merge(cardType, 1, Integer::sum);
                }
            }
            if (chosen.size() == maxCount) {
                break;
            }
        }
        return applyMaximumTotalManaValue(chosen, interaction, ctx.gameData());
    }

    /**
     * As its own effect says "choose a card", the AI takes the most valuable (highest mana value) of another
     * player's revealed hand or of its own graveyard; any other cards keep the order they are offered in. Choosing
     * among its own hand, as each player does for "each player chooses up to seven cards in their hand" or "each
     * player discards any number of cards", it takes its most valuable cards first, or its least valuable where the
     * next step discards what was chosen, whoever's effect it is, or where another player's effect lets that player
     * cast a spell from among them ("target opponent chooses X cards from their hand ... you may cast a spell from
     * among them").
     */
    private List<UUID> mostValuableFirst(List<UUID> validIds, PendingInteraction.MultiGraveyardChoice interaction,
                                         AiInteractionContext ctx) {
        GameData gameData = ctx.gameData();
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        if (!gameData.graveyardTargetOperation.chooseCardResume || resolving == null) {
            return validIds;
        }
        Set<UUID> ownHand = new HashSet<>();
        gameData.playerHands.getOrDefault(ctx.aiPlayerId(), List.of()).forEach(card -> ownHand.add(card.getId()));
        if (ownHand.containsAll(validIds)) {
            Comparator<UUID> byManaValue = byManaValue(interaction, gameData);
            return validIds.stream()
                    .sorted(nextStepDiscardsChosen(resolving) || othersMayCastChosen(resolving, ctx.aiPlayerId())
                            ? byManaValue : byManaValue.reversed())
                    .toList();
        }
        if (!ctx.aiPlayerId().equals(resolving.getControllerId())) {
            return validIds;
        }
        Set<UUID> wanted = new HashSet<>();
        gameData.playerHands.forEach((playerId, hand) -> {
            if (!playerId.equals(ctx.aiPlayerId())) {
                hand.forEach(card -> wanted.add(card.getId()));
            }
        });
        gameData.playerGraveyards.getOrDefault(ctx.aiPlayerId(), List.of()).forEach(card -> wanted.add(card.getId()));
        if (!wanted.containsAll(validIds)) {
            return validIds;
        }
        return validIds.stream().sorted(byManaValue(interaction, gameData).reversed()).toList();
    }

    /**
     * The cards a cast's additional cost takes, the least valuable first: as few as the cost needs, or, for evidence
     * that must reach a total mana value (CR 701.59a), the cheapest cards until it does, collecting optional evidence
     * whenever the cards offered reach it.
     */
    private static List<UUID> castCostCards(List<UUID> validIds, PendingInteraction.MultiGraveyardChoice interaction,
                                            GameData gameData) {
        List<UUID> cheapestFirst = validIds.stream().sorted(byManaValue(interaction, gameData)).toList();
        Integer minimumTotal = interaction.minimumTotalManaValue();
        if (minimumTotal == null) {
            return cheapestFirst.stream().limit(interaction.minCount()).toList();
        }
        Map<UUID, Integer> manaValues = new HashMap<>();
        interaction.cards().forEach(card -> manaValues.put(card.getId(), gameData.manaValueOf(card)));
        List<UUID> chosen = new ArrayList<>();
        int total = 0;
        for (UUID id : cheapestFirst) {
            if (total >= minimumTotal && chosen.size() >= interaction.minCount()) {
                break;
            }
            chosen.add(id);
            total += manaValues.getOrDefault(id, 0);
        }
        if (total < minimumTotal) {
            return List.of();
        }
        // Drop the cheapest cards the total doesn't need.
        for (int i = 0; i < chosen.size() && chosen.size() > Math.max(1, interaction.minCount()); ) {
            int without = total - manaValues.getOrDefault(chosen.get(i), 0);
            if (without >= minimumTotal) {
                total = without;
                chosen.remove(i);
            } else {
                i++;
            }
        }
        return chosen;
    }

    /** The offered cards from the lowest mana value to the highest. */
    private static Comparator<UUID> byManaValue(PendingInteraction.MultiGraveyardChoice interaction,
                                                GameData gameData) {
        Map<UUID, Integer> manaValues = new HashMap<>();
        interaction.cards().forEach(card -> manaValues.put(card.getId(), gameData.manaValueOf(card)));
        return Comparator.comparingInt((UUID id) -> manaValues.getOrDefault(id, 0));
    }

    /** Whether the step after the resolving card choice discards the chosen cards ("each player discards ..."). */
    private static boolean nextStepDiscardsChosen(StackEntry resolving) {
        List<CardEffect> effects = resolving.getEffectsToResolve();
        int next = resolving.getResolvingEffectIndex() + 1;
        return next > 0 && next < effects.size()
                && effects.get(next) instanceof DiscardCardsEffect discard
                && discard.cards() instanceof CardSubject.CardsThisWay thisWay
                && thisWay.kind() == StepKind.CHOOSE;
    }

    /** Whether a later step of another player's resolving effect lets that player cast from among the chosen cards. */
    private static boolean othersMayCastChosen(StackEntry resolving, UUID aiPlayerId) {
        List<CardEffect> effects = resolving.getEffectsToResolve();
        int next = resolving.getResolvingEffectIndex() + 1;
        return !aiPlayerId.equals(resolving.getControllerId()) && next > 0 && next < effects.size()
                && effects.subList(next, effects.size()).stream()
                .anyMatch(effect -> effect instanceof CastCardsWithoutPayingManaCostEffect cast
                        && cast.cards() instanceof CardSubject.CardsThisWay thisWay
                        && thisWay.kind() == StepKind.CHOOSE);
    }

    private List<UUID> applyMaximumTotalManaValue(
            List<UUID> candidateIds,
            PendingInteraction.MultiGraveyardChoice interaction,
            GameData gameData) {
        Integer maximumTotalManaValue = interaction.maxTotalManaValue();
        if (maximumTotalManaValue == null) {
            return candidateIds.stream().limit(interaction.maxCount()).toList();
        }

        Map<UUID, Card> cardsById = new LinkedHashMap<>();
        for (Card card : interaction.cards()) {
            cardsById.put(card.getId(), card);
        }

        int selectedManaValue = 0;
        List<UUID> chosen = new ArrayList<>();
        for (UUID candidateId : candidateIds) {
            Card card = cardsById.get(candidateId);
            if (card == null || selectedManaValue + gameData.manaValueOf(card) > maximumTotalManaValue) {
                continue;
            }
            chosen.add(candidateId);
            selectedManaValue += gameData.manaValueOf(card);
            if (chosen.size() == interaction.maxCount()) {
                break;
            }
        }
        return chosen;
    }

    private List<UUID> chooseMixedZoneCards(
            List<UUID> validIds,
            int maxCount,
            BattlefieldAndGraveyardCardChoosingEffect effect,
            AiInteractionContext ctx) {
        int battlefieldTargets = 0;
        int graveyardTargets = 0;
        List<UUID> chosen = new ArrayList<>();
        for (UUID cardId : validIds) {
            boolean inGraveyard = ctx.gameQueryService()
                    .findCardInGraveyardById(ctx.gameData(), cardId) != null;
            if (inGraveyard) {
                if (graveyardTargets >= effect.mixedZoneMaxGraveyardTargets()) {
                    continue;
                }
                graveyardTargets++;
            } else {
                if (battlefieldTargets >= effect.mixedZoneMaxBattlefieldTargets()) {
                    continue;
                }
                battlefieldTargets++;
            }
            chosen.add(cardId);
            if (chosen.size() == maxCount) {
                break;
            }
        }
        return chosen;
    }

    private List<UUID> chooseCardsForDistinctFilters(
            List<UUID> validIds,
            int maxCount,
            IndependentlyTargetedGraveyardCardsEffect effect,
            AiInteractionContext ctx) {
        Map<UUID, Card> cardsById = new LinkedHashMap<>();
        for (UUID cardId : validIds) {
            Card card = ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), cardId);
            if (card != null) {
                cardsById.put(cardId, card);
            }
        }

        List<CardPredicate> filters = effect.targetFilters();
        UUID[] cardIdsByFilter = new UUID[filters.size()];
        UUID sourceCardId = ctx.gameData().graveyardTargetOperation.card == null
                ? null
                : ctx.gameData().graveyardTargetOperation.card.getId();
        for (UUID cardId : cardsById.keySet()) {
            assignCardToFilter(cardId, cardsById, filters, cardIdsByFilter,
                    new boolean[filters.size()], sourceCardId, ctx);
        }
        return Arrays.stream(cardIdsByFilter)
                .filter(java.util.Objects::nonNull)
                .limit(maxCount)
                .toList();
    }

    private boolean assignCardToFilter(
            UUID cardId,
            Map<UUID, Card> cardsById,
            List<CardPredicate> filters,
            UUID[] cardIdsByFilter,
            boolean[] visitedFilters,
            UUID sourceCardId,
            AiInteractionContext ctx) {
        Card card = cardsById.get(cardId);
        for (int filterIndex = 0; filterIndex < filters.size(); filterIndex++) {
            if (visitedFilters[filterIndex]
                    || !ctx.gameQueryService().matchesCardPredicate(
                    card, filters.get(filterIndex), sourceCardId, ctx.gameData())) {
                continue;
            }
            visitedFilters[filterIndex] = true;
            UUID assignedCardId = cardIdsByFilter[filterIndex];
            if (assignedCardId == null
                    || assignCardToFilter(assignedCardId, cardsById, filters, cardIdsByFilter,
                    visitedFilters, sourceCardId, ctx)) {
                cardIdsByFilter[filterIndex] = cardId;
                return true;
            }
        }
        return false;
    }

    private boolean hasReachedTypeLimit(Card card, Set<CardType> maxOnePerCardType,
                                        Map<CardType, Integer> selectedCounts) {
        return maxOnePerCardType.stream()
                .anyMatch(cardType -> card.hasType(cardType)
                        && selectedCounts.getOrDefault(cardType, 0) >= 1);
    }

    private Set<CardType> maxOnePerCardType(GameData gameData) {
        if (gameData.graveyardTargetOperation.effects == null) {
            return Set.of();
        }
        return gameData.graveyardTargetOperation.effects.stream()
                .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast)
                .map(ReturnTargetCardsFromGraveyardToHandEffect::maxOnePerCardType)
                .filter(types -> !types.isEmpty())
                .findFirst()
                .map(types -> Set.copyOf(types))
                .orElseGet(Set::of);
    }

    private IndependentlyTargetedGraveyardCardsEffect independentTargets(GameData gameData) {
        CardEffect activeEffect = gameData.graveyardTargetOperation.activeSpellGraveyardChoiceEffect;
        List<CardEffect> effects = activeEffect == null
                ? gameData.graveyardTargetOperation.effects
                : List.of(activeEffect);
        if (effects == null) {
            return null;
        }
        return effects.stream()
                .filter(IndependentlyTargetedGraveyardCardsEffect.class::isInstance)
                .map(IndependentlyTargetedGraveyardCardsEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    private BattlefieldAndGraveyardCardChoosingEffect mixedZoneTargets(GameData gameData) {
        if (gameData.graveyardTargetOperation.effects == null) {
            return null;
        }
        return gameData.graveyardTargetOperation.effects.stream()
                .filter(BattlefieldAndGraveyardCardChoosingEffect.class::isInstance)
                .map(BattlefieldAndGraveyardCardChoosingEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    private boolean allowsAtMostOnePerGraveyard(GameData gameData) {
        Card sourceCard = gameData.graveyardTargetOperation.card;
        if (sourceCard == null) {
            return false;
        }
        MultiTargetConstraint constraint = sourceCard.getMultiTargetConstraint();
        return constraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                || constraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE;
    }

    /** Keep only the first offered card of each graveyard. */
    private List<UUID> firstCardOfEachGraveyard(List<UUID> validIds, AiInteractionContext ctx) {
        Set<UUID> graveyardOwners = new HashSet<>();
        List<UUID> kept = new ArrayList<>();
        for (UUID cardId : validIds) {
            UUID owner = ctx.gameQueryService().findGraveyardOwnerById(ctx.gameData(), cardId);
            if (owner == null || graveyardOwners.add(owner)) {
                kept.add(cardId);
            }
        }
        return kept;
    }

    /** Keep only the cards belonging to whichever graveyard holds the most selectable cards. */
    private List<UUID> confineToSingleGraveyard(List<UUID> validIds, AiInteractionContext ctx) {
        Map<UUID, List<UUID>> byOwner = new LinkedHashMap<>();
        for (UUID cardId : validIds) {
            UUID owner = ctx.gameQueryService().findGraveyardOwnerById(ctx.gameData(), cardId);
            byOwner.computeIfAbsent(owner, k -> new java.util.ArrayList<>()).add(cardId);
        }
        return byOwner.values().stream()
                .max(java.util.Comparator.comparingInt(List::size))
                .orElse(validIds);
    }
}
