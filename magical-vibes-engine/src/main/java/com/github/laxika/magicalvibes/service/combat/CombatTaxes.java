package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AttackCostEffect;
import com.github.laxika.magicalvibes.model.effect.BlockCostEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CombatTaxKind;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCombatTaxEffect;
import com.github.laxika.magicalvibes.model.effect.GlobalBlockLifeCostEffect;
import com.github.laxika.magicalvibes.model.effect.RequirePaymentToBlockEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * What it costs to attack or block with a creature (CR 508.1h, 509.1d): the mana and life its own abilities, the Auras
 * attached to it and board-wide effects ask for.
 */
@Component
@RequiredArgsConstructor
public class CombatTaxes {

    private final GameQueryService gameQueryService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;

    private StaticAbilitiesInForce staticAbilities() {
        return gameQueryService.staticAbilitiesInForce();
    }

    /**
     * Returns the total additional generic mana the controller must pay to declare this creature as an
     * attacker: every {@link CombatTaxKind#ATTACK} aura attached to it (e.g.
     * Brainwash — {3}) plus every {@link AttackCostEffect} on the creature itself (e.g. Phyrexian
     * Marauder — {1} per +1/+1 counter).
     */
    public int getCreatureAttackTax(GameData gameData, Permanent creature) {
        int total = getEnchantedCreatureAttackTax(gameData, creature);
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        for (AttackCostEffect attackCost
                : staticAbilities().of(gameData, creature, controllerId, AttackCostEffect.class)) {
            total += attackCost.dynamicAttackCost() == null
                    ? attackCost.attackCost(creature)
                    : amountEvaluationService.evaluate(gameData, attackCost.dynamicAttackCost(),
                    AmountContext.forStaticEffect(creature, controllerId));
        }
        return total;
    }

    /**
     * Returns the total additional generic mana the controller must pay to declare this creature as an
     * attacker, summed over every {@link CombatTaxKind#ATTACK} Aura attached to it
     * (e.g. Brainwash — {3}).
     */
    public int getEnchantedCreatureAttackTax(GameData gameData, Permanent creature) {
        return getEnchantedCreatureCombatTax(gameData, creature, CombatTaxKind.ATTACK);
    }

    /**
     * Returns the additional generic mana the defending player must pay for each creature they declare as a
     * blocker of this attacking creature, summed over every {@link CombatTaxKind#BE_BLOCKED_BY} Aura
     * attached to it (e.g. Awesome Presence — {3}).
     */
    public int getEnchantedCreatureBlockTax(GameData gameData, Permanent creature) {
        return getEnchantedCreatureCombatTax(gameData, creature, CombatTaxKind.BE_BLOCKED_BY);
    }

    /**
     * Returns the additional generic mana the enchanted creature's controller must pay for each
     * block declared by that creature, summed over every {@link CombatTaxKind#BLOCK_WITH} Aura
     * attached to it (e.g. Oppressive Rays — {3}).
     */
    public int getEnchantedCreatureBlockerTax(GameData gameData, Permanent creature) {
        return getEnchantedCreatureCombatTax(gameData, creature, CombatTaxKind.BLOCK_WITH);
    }

    /**
     * Total additional generic mana the defending player must pay to declare {@code blocker} as a
     * blocker of {@code attacker}: the Aura taxes on both creatures plus every
     * {@link BlockCostEffect} the blocker carries (Hipparion — {1} to block power 3 or greater).
     * The single source of truth for the mana part of a block's additional cost, shared by
     * {@code CombatBlockService.declareBlockers} and the AI so the two can never disagree about
     * whether a block is affordable.
     */
    public int getBlockManaTax(GameData gameData, Permanent blocker, Permanent attacker) {
        int attackerPower = gameQueryService.getEffectivePower(gameData, attacker);
        int tax = getEnchantedCreatureBlockTax(gameData, attacker)
                + getEnchantedCreatureBlockerTax(gameData, blocker);
        UUID controllerId = gameQueryService.findPermanentController(gameData, blocker.getId());
        for (CardEffect effect : combatCostEffects(gameData, blocker)) {
            if (effect instanceof CantAttackOrBlockUnlessPaysEffect unlessPays && unlessPays.attackerFilter() != null) {
                // "Can't block creatures with power 3 or greater unless you pay": each matching attacker blocked.
                if (predicateEvaluationService.matchesPermanentPredicate(gameData, attacker,
                        unlessPays.attackerFilter())) {
                    tax += amountEvaluationService.evaluate(gameData, unlessPays.amount(),
                            AmountContext.forStaticEffect(blocker, controllerId));
                }
            } else if (effect instanceof BlockCostEffect blockCost) {
                tax += blockCost.dynamicBlockCost() == null
                        ? blockCost.blockCost(blocker, attackerPower)
                        : amountEvaluationService.evaluate(gameData, blockCost.dynamicBlockCost(),
                        AmountContext.forStaticEffect(blocker, controllerId));
            }
        }
        return tax;
    }

    /**
     * Generic mana the defending player must pay once per blocking creature for an unconditional
     * "can't block unless its controller pays" cost ({@link CantAttackOrBlockUnlessPaysEffect},
     * e.g. Qal Sisma Behemoth). {@link #getBlockManaTax} already includes this amount for every
     * attacker a blocker is assigned to, so declaration code subtracts it again for each repeat
     * assignment of the same blocker.
     */
    public int getPerCreatureBlockTax(GameData gameData, Permanent blocker) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, blocker.getId());
        int tax = 0;
        for (CardEffect effect : combatCostEffects(gameData, blocker)) {
            if (effect instanceof CantAttackOrBlockUnlessPaysEffect unlessPays && unlessPays.side().blocks()
                    && unlessPays.amount() != null && unlessPays.attackerFilter() == null) {
                tax += amountEvaluationService.evaluate(gameData, unlessPays.amount(),
                        AmountContext.forStaticEffect(blocker, controllerId));
            }
        }
        return tax;
    }

    /** The static effects in force for {@code blocker}, its own or granted, that can contribute attack or block costs. */
    public List<CardEffect> combatCostEffects(GameData gameData, Permanent blocker) {
        return staticAbilities().of(gameData, blocker, CardEffect.class);
    }

    /**
     * Sums the {@link EnchantedCreatureCombatTaxEffect} amounts of the given {@code kind} across every
     * Aura attached to {@code creature}. Auras carrying a different kind contribute nothing, so a card
     * taxing several actions at once (Oppressive Rays) is charged once per action.
     */
    private int getEnchantedCreatureCombatTax(GameData gameData, Permanent creature, CombatTaxKind kind) {
        return staticAbilities().attachedTo(gameData, creature, EnchantedCreatureCombatTaxEffect.class).stream()
                .filter(active -> active.effect().kind() == kind)
                .mapToInt(active -> amountEvaluationService.evaluate(gameData, active.effect().amount(),
                        AmountContext.forStaticEffect(active.permanent(), active.controllerId())))
                .sum();
    }

    /**
     * Life the defending player must pay for this blocker to block this attacker under every
     * board-wide {@link GlobalBlockLifeCostEffect} (Heat Wave). Summed over matching sources;
     * charge once per unique blocker in {@code CombatBlockService.declareBlockers}.
     */
    public int getGlobalBlockLifeTax(GameData gameData, Permanent blocker, Permanent attacker) {
        int total = 0;
        for (var active : staticAbilities().all(gameData, GlobalBlockLifeCostEffect.class)) {
            FilterContext ctx = FilterContext.of(gameData)
                    .withSourceControllerId(active.controllerId())
                    .withSourceCardId(active.permanent() == null ? null : active.permanent().getOriginalCard().getId());
            if (predicateEvaluationService.matchesPermanentPredicate(
                    blocker, active.effect().lifeCostBlockerMatcher(), ctx)
                    && predicateEvaluationService.matchesPermanentPredicate(
                    attacker, active.effect().lifeCostAttackerMatcher(), ctx)) {
                total += active.effect().lifePerBlocker();
            }
        }
        return total;
    }

    /**
     * Board-wide generic mana tax to declare {@code blocker} as a blocker at all
     * ({@link RequirePaymentToBlockEffect}: Archangel of Tithes while attacking, printed; War Cadence's, floated on a
     * player with its amount fixed). Charged once per blocking creature regardless of how many attackers it blocks.
     */
    public int getGlobalBlockManaTax(GameData gameData, Permanent blocker) {
        int[] total = {0};
        for (var active : staticAbilities().all(gameData, RequirePaymentToBlockEffect.class)) {
            Permanent source = active.permanent();
            RequirePaymentToBlockEffect tax = active.effect();
            if (tax.activeCondition() == null || conditionEvaluationService.isMet(
                    gameData, tax.activeCondition(), active.conditionContext())) {
                total[0] += amountEvaluationService.evaluate(gameData, tax.amountPerBlocker(),
                        AmountContext.forStaticEffect(source, active.controllerId()));
            }
        }
        for (FloatingContinuousEffect floatingEffect : gameData.floatingEffectsOnNamedPlayers(RequirePaymentToBlockEffect.class)) {
            RequirePaymentToBlockEffect tax = (RequirePaymentToBlockEffect) floatingEffect.effect();
            if (tax.activeCondition() == null) {
                total[0] += amountEvaluationService.evaluate(gameData, tax.amountPerBlocker(),
                        AmountContext.forEstimation(floatingEffect.affectedPlayerId()));
            }
        }
        return total[0];
    }
}
