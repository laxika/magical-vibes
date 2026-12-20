package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;

/**
 * Answers the "exile a card from your graveyard as an activation cost" choice with a
 * highest-mana-value heuristic. For abilities that also require paying the selected card's mana
 * cost, the heuristic is restricted to cards payable from the mana already floating for the
 * activation.
 */
@Slf4j
class GraveyardExileCostChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.GraveyardExileCostChoice> {

    @Override
    public Class<PendingInteraction.GraveyardExileCostChoice> handledType() {
        return PendingInteraction.GraveyardExileCostChoice.class;
    }

    @Override
    public void answer(PendingInteraction.GraveyardExileCostChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        List<Integer> validIndices = interaction.validIndices();
        if (validIndices == null || validIndices.isEmpty()) {
            return;
        }

        final List<Card> gy = ctx.gameData().playerGraveyards.getOrDefault(ctx.aiPlayerId(), List.of());
        List<Integer> candidateIndices = affordableIndices(validIndices, gy, ctx);
        int bestIndex = candidateIndices.stream()
                .max(Comparator.comparingInt(i -> i < gy.size() ? ctx.gameData().manaValueOf(gy.get(i)) : 0))
                .orElse(validIndices.iterator().next());

        log.info("AI: Choosing graveyard card at index {} in game {}", bestIndex, ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.GraveyardCardChosen(bestIndex));
    }

    private List<Integer> affordableIndices(
            List<Integer> validIndices, List<Card> graveyard, AiInteractionContext ctx) {
        ExileCardsFromGraveyardCost cost = findPayExiledCardManaCost(ctx);
        ManaPool manaPool = ctx.gameData().playerManaPools.get(ctx.aiPlayerId());
        if (cost == null || manaPool == null) {
            return validIndices;
        }

        ActivationRequest request = ctx.gameData().pendingActivation.request();
        Permanent source = pendingSource(ctx);
        int additionalGenericCost = ctx.gameActions().getActivatedAbilityAdditionalGenericCost(
                ctx.gameData(), source, request.abilityIndex(), request.targetId(), request.targetIds());
        ActivatedAbility ability = ctx.gameActions().getEffectiveActivatedAbilities(ctx.gameData(), source)
                .get(request.abilityIndex());
        ManaSpendContext context = ctx.gameActions().manaSpendContext(ctx.gameData(), manaPool,
                ManaPaidFor.ability(source, ability));
        List<Integer> affordable = validIndices.stream()
                .filter(index -> index >= 0 && index < graveyard.size())
                .filter(index -> isAffordable(ctx.gameData(), graveyard.get(index), manaPool, context,
                        additionalGenericCost))
                .toList();
        return affordable.isEmpty() ? validIndices : affordable;
    }

    private ExileCardsFromGraveyardCost findPayExiledCardManaCost(AiInteractionContext ctx) {
        Permanent source = pendingSource(ctx);
        if (source == null) {
            return null;
        }
        int abilityIndex = ctx.gameData().pendingActivation.request().abilityIndex();
        List<ActivatedAbility> abilities = ctx.gameActions().getEffectiveActivatedAbilities(ctx.gameData(), source);
        if (abilityIndex < 0 || abilityIndex >= abilities.size()) {
            return null;
        }
        return abilities.get(abilityIndex).getEffects().stream()
                .filter(ExileCardsFromGraveyardCost.class::isInstance)
                .map(ExileCardsFromGraveyardCost.class::cast)
                .filter(ExileCardsFromGraveyardCost::payExiledCardManaCost)
                .findFirst()
                .orElse(null);
    }

    /** The permanent whose ability's activation waits on this choice, or {@code null} when there is none. */
    private static Permanent pendingSource(AiInteractionContext ctx) {
        PendingActivation pending = ctx.gameData().pendingActivation;
        if (pending == null || !(pending.request().source() instanceof ActivationSource.OnBattlefield onBattlefield)) {
            return null;
        }
        return ctx.gameQueryService().findPermanentById(ctx.gameData(), onBattlefield.permanentId());
    }

    private boolean isAffordable(GameData gameData, Card card, ManaPool manaPool, ManaSpendContext context,
                                 int additionalGenericCost) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost == null || cost.canPay(manaPool, context, additionalGenericCost);
    }
}
