package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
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
import java.util.stream.Stream;

/**
 * Answers multi-card selections routed through the graveyard interaction flow; the cards a cast's cost takes (a
 * discard, an exile from graveyard, evidence, delve) are chosen by the decision engine's cost planner before this
 * strategy is asked ({@code AiDecisionEngine#answerCastCost}). The AI takes legal
 * cards up to the maximum, including zone-specific caps for mixed battlefield/graveyard choices.
 * Aggregate mana-value and power caps are applied while choosing so an optional selection remains legal.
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

        if (interaction.validCardIds().isEmpty()) {
            return;
        }

        List<UUID> chosen = cardsToChoose(interaction, ctx);

        log.info("AI: Choosing {} cards from graveyard choice in game {}", chosen.size(), ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardsChosen(chosen));
    }

    /** The offered cards the AI chooses, in the order it wants them. */
    List<UUID> cardsToChoose(PendingInteraction.MultiGraveyardChoice interaction, AiInteractionContext ctx) {
        List<UUID> validIds = interaction.validCardIds();
        if (ctx.gameData().graveyardTargetOperation.singleGraveyard) {
            validIds = confineToSingleGraveyard(validIds, ctx);
        }
        if (allowsAtMostOnePerGraveyard(ctx.gameData())) {
            validIds = firstCardOfEachGraveyard(validIds, ctx);
        }
        return chooseCards(validIds, interaction, ctx);
    }

    private List<UUID> chooseCards(
            List<UUID> validIds,
            PendingInteraction.MultiGraveyardChoice interaction,
            AiInteractionContext ctx) {
        int maxCount = interaction.maxCount();
        if (maxCount <= 0) {
            return List.of();
        }
        if (ctx.gameData().hasPendingInteraction(PendingPileStep.class)) {
            // Separating cards into two piles for another player to choose from: as even as it can.
            return validIds.subList(0, validIds.size() / 2);
        }
        IndependentlyTargetedGraveyardCardsEffect independentTargets = independentTargets(ctx.gameData());
        if (independentTargets != null && independentTargets.requiresDistinctTargets()) {
            return applyMaximumTotals(
                    chooseCardsForDistinctFilters(validIds, maxCount, independentTargets, ctx), interaction, ctx);
        }
        Set<CardType> maxOnePerCardType = maxOnePerCardType(ctx.gameData());
        MultiTargetConstraint constraint = ctx.gameData().graveyardTargetOperation.card == null ? null
                : ctx.gameData().graveyardTargetOperation.card.getMultiTargetConstraint();
        boolean differentManaValues = constraint == MultiTargetConstraint.DIFFERENT_MANA_VALUES;
        boolean differentNames = constraint == MultiTargetConstraint.DIFFERENT_NAMES;
        if (maxOnePerCardType.isEmpty() && !differentManaValues && !differentNames) {
            return applyMaximumTotals(allDifferent(mostValuableFirst(validIds, interaction, ctx), interaction, ctx),
                    interaction, ctx);
        }

        Map<CardType, Integer> selectedCounts = new EnumMap<>(CardType.class);
        Set<Integer> selectedManaValues = new HashSet<>();
        Set<String> selectedNames = new HashSet<>();
        List<UUID> chosen = new ArrayList<>();
        for (UUID cardId : validIds) {
            Card card = ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), cardId);
            if (card == null || hasReachedTypeLimit(card, maxOnePerCardType, selectedCounts)) {
                continue;
            }
            if (differentManaValues && !selectedManaValues.add(ctx.gameData().manaValueOf(card))) {
                continue;
            }
            if (differentNames && !selectedNames.add(card.getName())) {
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
        return applyMaximumTotals(chosen, interaction, ctx);
    }

    /**
     * As its own effect says "choose a card", the AI takes the most valuable (highest mana value) of another
     * player's revealed hand, of its own graveyard or of its own graveyard and hand together (a graveyard card before an
     * equal one of its hand); any other cards keep the order they are offered in. Choosing
     * among its own hand, as each player does for "each player chooses up to seven cards in their hand" or "each
     * player discards any number of cards", it takes its most valuable cards first, or its least valuable where the
     * next step discards what was chosen, whoever's effect it is, or where another player's effect lets that player
     * cast a spell from among them ("target opponent chooses X cards from their hand ... you may cast a spell from
     * among them"). A card the next step puts onto the battlefield under the chooser's control is the most valuable one,
     * whoever's effect it is ("each player chooses one of the exiled cards and puts it onto the battlefield under their
     * control").
     */
    private List<UUID> mostValuableFirst(List<UUID> validIds, PendingInteraction.MultiGraveyardChoice interaction,
                                         AiInteractionContext ctx) {
        GameData gameData = ctx.gameData();
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        if (ChosenCardUse.cardChoiceStep(gameData) == null) {
            return validIds;
        }
        Set<UUID> ownHand = new HashSet<>();
        gameData.playerHands.getOrDefault(ctx.aiPlayerId(), List.of()).forEach(card -> ownHand.add(card.getId()));
        if (ownHand.containsAll(validIds)) {
            Comparator<UUID> byManaValue = byManaValue(interaction, gameData);
            return validIds.stream()
                    .sorted(ChosenCardUse.givesUpChosen(resolving, ctx.aiPlayerId())
                            ? byManaValue : byManaValue.reversed())
                    .toList();
        }
        if (ChosenCardUse.entersUnderItsChooser(resolving)) {
            return validIds.stream().sorted(byManaValue(interaction, gameData).reversed()).toList();
        }
        if (!ctx.aiPlayerId().equals(resolving.getControllerId())) {
            return validIds;
        }
        Set<UUID> wanted = new HashSet<>();
        gameData.playerHands.values().forEach(hand -> hand.forEach(card -> wanted.add(card.getId())));
        gameData.playerGraveyards.getOrDefault(ctx.aiPlayerId(), List.of()).forEach(card -> wanted.add(card.getId()));
        if (!wanted.containsAll(validIds)) {
            return validIds;
        }
        return validIds.stream().sorted(byManaValue(interaction, gameData).reversed().thenComparing(ownHand::contains))
                .toList();
    }

    /**
     * {@code cardIds} without those that don't differ from the ones kept before them, where the resolving choice is of
     * cards that all differ in name, mana value, power or card type ({@code ChooseCardEffect.different}).
     */
    private static List<UUID> allDifferent(List<UUID> cardIds, PendingInteraction.MultiGraveyardChoice interaction,
                                           AiInteractionContext ctx) {
        GameData gameData = ctx.gameData();
        ChooseCardEffect choose = ChosenCardUse.cardChoiceStep(gameData);
        if (choose == null || choose.different() == null) {
            return cardIds;
        }
        List<Card> chosen = new ArrayList<>();
        for (UUID cardId : cardIds) {
            interaction.cards().stream().filter(card -> card.getId().equals(cardId)).findFirst()
                    .filter(card -> switch (choose.different()) {
                        case NAME -> chosen.stream().noneMatch(earlier -> CardNames.share(earlier, card));
                        case MANA_VALUE -> chosen.stream().noneMatch(
                                earlier -> gameData.manaValueOf(earlier) == gameData.manaValueOf(card));
                        case POWER -> chosen.stream().noneMatch(earlier -> powerOf(earlier, ctx) == powerOf(card, ctx));
                        case CARD_TYPE -> ctx.gameQueryService().canAssignDistinctCardTypes(gameData,
                                Stream.concat(chosen.stream(), Stream.of(card)).toList(), List.of(CardType.values()));
                    })
                    .ifPresent(chosen::add);
        }
        return chosen.stream().map(Card::getId).toList();
    }

    /** The offered cards from the lowest mana value to the highest. */
    private static Comparator<UUID> byManaValue(PendingInteraction.MultiGraveyardChoice interaction,
                                                GameData gameData) {
        Map<UUID, Integer> manaValues = new HashMap<>();
        interaction.cards().forEach(card -> manaValues.put(card.getId(), gameData.manaValueOf(card)));
        return Comparator.comparingInt((UUID id) -> manaValues.getOrDefault(id, 0));
    }

    /**
     * The candidates in order, up to the choice's maximum count, skipping each card that would take the selection over
     * its total mana value or total power cap. Power is read as the engine reads it when it validates the answer.
     */
    private List<UUID> applyMaximumTotals(
            List<UUID> candidateIds,
            PendingInteraction.MultiGraveyardChoice interaction,
            AiInteractionContext ctx) {
        Integer maximumTotalManaValue = interaction.maxTotalManaValue();
        Integer maximumTotalPower = interaction.maxTotalPower();
        if (maximumTotalManaValue == null && maximumTotalPower == null) {
            return candidateIds.stream().limit(interaction.maxCount()).toList();
        }

        Map<UUID, Card> cardsById = new LinkedHashMap<>();
        for (Card card : interaction.cards()) {
            cardsById.put(card.getId(), card);
        }

        int selectedManaValue = 0;
        int selectedPower = 0;
        List<UUID> chosen = new ArrayList<>();
        for (UUID candidateId : candidateIds) {
            Card card = cardsById.get(candidateId);
            if (card == null) {
                continue;
            }
            int manaValue = maximumTotalManaValue == null ? 0 : ctx.gameData().manaValueOf(card);
            int power = maximumTotalPower == null ? 0 : powerOf(card, ctx);
            if (maximumTotalManaValue != null && selectedManaValue + manaValue > maximumTotalManaValue
                    || maximumTotalPower != null && selectedPower + power > maximumTotalPower) {
                continue;
            }
            chosen.add(candidateId);
            selectedManaValue += manaValue;
            selectedPower += power;
            if (chosen.size() == interaction.maxCount()) {
                break;
            }
        }
        return chosen;
    }

    private static int powerOf(Card card, AiInteractionContext ctx) {
        Integer power = ctx.gameQueryService().getEffectiveCardPower(ctx.gameData(), card);
        return power == null ? 0 : power;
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
