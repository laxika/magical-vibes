package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiGraveyardChoiceContext.SpellTargets;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.trigger.TriggerGraveyardTargets;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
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
        SpellTargets spellTargets = interaction.context() instanceof SpellTargets targets ? targets : null;
        if (fromSingleGraveyard(interaction, spellTargets)) {
            validIds = confineToSingleGraveyard(validIds, ctx);
        }
        if (allowsAtMostOnePerGraveyard(spellTargets)) {
            validIds = firstCardOfEachGraveyard(validIds, ctx);
        }
        if (spellTargets != null && interaction.maxCount() == 1) {
            // The one target card of a spell: the most expensive.
            validIds = validIds.stream().sorted(Comparator.comparingInt((UUID id) ->
                    ctx.gameData().manaValueOf(ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), id)))
                    .reversed()).toList();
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
        SpellTargets spellTargets = interaction.context() instanceof SpellTargets targets ? targets : null;
        switch (spellTargets == null ? null : spellTargets.asked().group().together()) {
            case Together.OneForEach(List<CardPredicate> filters) -> {
                return chooseCardsForDistinctFilters(validIds, maxCount, filters, spellTargets, ctx);
            }
            case Together.CoveringEach(Set<CardType> types) -> {
                return chooseCardsForDistinctFilters(validIds, maxCount, types.stream()
                        .<CardPredicate>map(CardTypePredicate::new).toList(), spellTargets, ctx);
            }
            case Together.SharingACreatureType ignored -> {
                return firstPairSharingACreatureType(interaction.cards(), ctx);
            }
            case null, default -> {
            }
        }
        TriggerGraveyardTargets triggerTargets = triggerTargets(interaction);
        Together together = spellTargets != null ? spellTargets.asked().group().together()
                : triggerTargets == null ? null : triggerTargets.together();
        boolean differentManaValues = together instanceof Together.WithDifferentManaValues;
        boolean differentNames = together instanceof Together.WithDifferentNames;
        if (!differentManaValues && !differentNames) {
            return applyMaximumTotals(allDifferent(mostValuableFirst(validIds, interaction, ctx), interaction, ctx),
                    interaction, ctx);
        }

        Set<Integer> selectedManaValues = new HashSet<>();
        Set<String> selectedNames = new HashSet<>();
        List<UUID> chosen = new ArrayList<>();
        for (UUID cardId : validIds) {
            Card card = ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), cardId);
            if (card == null) {
                continue;
            }
            if (differentManaValues && !selectedManaValues.add(ctx.gameData().manaValueOf(card))) {
                continue;
            }
            if (differentNames && !selectedNames.add(card.getName())) {
                continue;
            }
            chosen.add(cardId);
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
            List<CardPredicate> filters,
            SpellTargets spellTargets,
            AiInteractionContext ctx) {
        Map<UUID, Card> cardsById = new LinkedHashMap<>();
        for (UUID cardId : validIds) {
            Card card = ctx.gameQueryService().findCardInGraveyardById(ctx.gameData(), cardId);
            if (card != null) {
                cardsById.put(cardId, card);
            }
        }

        UUID[] cardIdsByFilter = new UUID[filters.size()];
        UUID sourceCardId = spellTargets.spell().card().getId();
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

    /** The first two of {@code cards} that share a creature type, as the group needs; none when no two do. */
    private static List<UUID> firstPairSharingACreatureType(List<Card> cards, AiInteractionContext ctx) {
        for (int i = 0; i < cards.size(); i++) {
            for (int j = i + 1; j < cards.size(); j++) {
                if (ctx.gameQueryService().shareCreatureType(ctx.gameData(), cards.get(i), cards.get(j))) {
                    return List.of(cards.get(i).getId(), cards.get(j).getId());
                }
            }
        }
        return List.of();
    }

    /** The graveyard cards a triggered ability going on the stack asks for with {@code interaction}, or {@code null}. */
    private static TriggerGraveyardTargets triggerTargets(PendingInteraction.MultiGraveyardChoice interaction) {
        return interaction.triggerRecord() == null ? null
                : TriggerTargetLegality.nextInstructionOf(interaction.triggerRecord()).graveyardCards();
    }

    /** Whether the cards, targets of a triggered ability or of a spell, must all come from one graveyard. */
    private static boolean fromSingleGraveyard(PendingInteraction.MultiGraveyardChoice interaction,
                                               SpellTargets spellTargets) {
        if (interaction.triggerRecord() != null) {
            TriggerGraveyardTargets targets = triggerTargets(interaction);
            return targets != null && targets.singleGraveyard();
        }
        return spellTargets != null && spellTargets.asked().group().singleGraveyard();
    }

    private static boolean allowsAtMostOnePerGraveyard(SpellTargets spellTargets) {
        MultiTargetConstraint constraint = spellTargets == null ? null
                : spellTargets.spell().card().getMultiTargetConstraint();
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
