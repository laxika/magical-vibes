package com.github.laxika.magicalvibes.service.effect.manafx;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfTypeLandsCouldProduceEffect;
import com.github.laxika.magicalvibes.model.effect.ManaColorLandScope;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LandManaTypeSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AwardManaOfTypeLandsCouldProduceEffectHandler implements ManaAbilityEffectHandler {

    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LandManaTypeSupport landManaTypeSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AwardManaOfTypeLandsCouldProduceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, UUID playerId, Player player, Permanent permanent,
                        CardEffect cardEffect, int manaMultiplier, boolean creatureSource) {
        var effect = (AwardManaOfTypeLandsCouldProduceEffect) cardEffect;

        int amount = Math.max(0, amountEvaluationService.evaluate(gameData, effect.amount(),
                AmountContext.forManaAbility(permanent, playerId))) * manaMultiplier;
        if (amount == 0) {
            return;
        }

        Set<ManaColor> availableTypes = effect.scope().paidInCost()
                ? landManaTypeSupport.manaTypesCouldProduce(gameData, landPaidInCost(gameData, permanent, effect))
                : collectAvailableTypes(gameData, playerId, effect);
        if (availableTypes.isEmpty()) {
            return;
        }

        if (availableTypes.size() == 1) {
            addMana(gameData.playerManaPools.get(playerId), ManaProductionSupport.effectiveColor(gameData, playerId,
                    permanent, availableTypes.iterator().next()), amount, creatureSource);
            return;
        }

        ChoiceContext.ManaColorChoice context = new ChoiceContext.ManaColorChoice(
                playerId, creatureSource, amount);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                playerId, null, null, context,
                availableTypes.stream().map(Enum::name).sorted().toList(),
                "Choose a type of mana to add."));
    }

    /**
     * The mana a land replacement sees this ability produce (CR 106.12b): its amount when a land could produce a type,
     * none otherwise (CR 106.7), so "if a land is tapped for mana, it produces ... instead" replaces it.
     */
    @Override
    public int calculateManaProduction(GameData gameData, UUID playerId, Permanent permanent, CardEffect cardEffect,
                                       int xValue) {
        var effect = (AwardManaOfTypeLandsCouldProduceEffect) cardEffect;
        int amount = Math.max(0, amountEvaluationService.evaluate(gameData, effect.amount(),
                AmountContext.forManaAbility(permanent, playerId)));
        if (amount == 0) {
            return 0;
        }
        Set<ManaColor> availableTypes = effect.scope().paidInCost()
                ? landManaTypeSupport.manaTypesCouldProduce(gameData, landPaidInCost(gameData, permanent, effect))
                : collectAvailableTypes(gameData, playerId, effect);
        return availableTypes.isEmpty() ? 0 : amount;
    }

    @Override
    public boolean isRevertable() {
        return true;
    }

    private Set<ManaColor> collectAvailableTypes(GameData gameData, UUID playerId,
                                                  AwardManaOfTypeLandsCouldProduceEffect effect) {
        Set<ManaColor> availableTypes = EnumSet.noneOf(ManaColor.class);
        for (UUID ownerId : gameData.orderedPlayerIds) {
            boolean isController = ownerId.equals(playerId);
            if (effect.scope() == ManaColorLandScope.CONTROLLER ? !isController : isController) {
                continue;
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(ownerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent land : battlefield) {
                if (!predicateEvaluationService.matchesPermanentPredicate(
                        gameData, land, effect.landPredicate())) {
                    continue;
                }
                availableTypes.addAll(landManaTypeSupport.manaTypesCouldProduce(gameData, land));
            }
        }
        return availableTypes;
    }

    /**
     * The land a cost of the ability paid with: the sacrificed land as it last existed on the battlefield, recorded on
     * the source as the cost was paid, or the untapped land the activation's effect names, as it is now; {@code null}
     * when none was recorded or the untapped land left.
     */
    private Permanent landPaidInCost(GameData gameData, Permanent source,
                                     AwardManaOfTypeLandsCouldProduceEffect effect) {
        if (effect.scope() == ManaColorLandScope.SACRIFICED_FOR_COST) {
            return source.getChosenSacrificedPermanentSnapshot();
        }
        UUID untappedLandId = effect.untappedLandId();
        return untappedLandId == null ? null : gameQueryService.findPermanentById(gameData, untappedLandId);
    }

    private static void addMana(ManaPool pool, ManaColor color, int amount, boolean creatureSource) {
        pool.add(color, amount, creatureSource ? ManaProvenance.of(ManaSourceTrait.CREATURE) : ManaProvenance.NONE);
    }
}
