package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromSourceCost;

import java.util.List;
import java.util.UUID;

/**
 * The division an activated ability's player announces as they activate it (CR 601.2d via 602.2b): {@code effect}
 * divides damage, prevention or counters among its targets as they choose, each getting at least one.
 */
public record AbilityDivision(CardEffect effect) {

    /** The division among {@code effects}, or {@code null} when none divides as its player chooses. */
    public static AbilityDivision of(List<CardEffect> effects) {
        return effects.stream()
                .filter(effect -> switch (effect) {
                    case DealDividedDamageEffect damage ->
                            damage.mode() == DivisionMode.CHOSEN && !damage.etbAssignments();
                    case DistributeCountersAmongTargetsEffect counters ->
                            counters.mode() == DivisionMode.CHOSEN && !counters.etbAssignments();
                    case PreventDividedDamageEffect prevention -> !prevention.etbAssignments();
                    default -> false;
                })
                .findFirst()
                .map(AbilityDivision::new)
                .orElse(null);
    }

    /**
     * Whether what the ability divides is known only once the objects its costs take are chosen (the unattached
     * Equipment's mana value).
     */
    public static boolean totalComesFromCosts(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect -> effect instanceof UnattachEquipmentFromSourceCost
                || effect instanceof CostEffect cost && cost.derivesXValueFromPayment());
    }

    /** The amount divided. */
    public DynamicAmount total() {
        return switch (effect) {
            case DealDividedDamageEffect damage -> damage.totalDamage();
            case DistributeCountersAmongTargetsEffect counters -> counters.total();
            case PreventDividedDamageEffect prevention -> prevention.amount();
            default -> throw new IllegalStateException("Not a division: " + effect);
        };
    }

    /** The kind of counter divided, or {@code null} for damage and prevention. */
    public CounterType counterType() {
        return effect instanceof DistributeCountersAmongTargetsEffect counters ? counters.counterType() : null;
    }

    /** Whether less than the total may be divided. */
    public boolean allowsPartialDistribution() {
        return effect instanceof DistributeCountersAmongTargetsEffect counters && counters.allowsPartialDistribution();
    }

    /** The most targets the division itself allows, whatever its total. */
    public int maxTargets() {
        return effect instanceof DealDividedDamageEffect damage && damage.maxTargets() > 0
                ? damage.maxTargets() : Integer.MAX_VALUE;
    }

    /** Whether {@code ability} may target nothing, so that nothing is divided (CR 115.6). */
    public boolean allowsNoTargets(ActivatedAbility ability) {
        return switch (effect) {
            case DealDividedDamageEffect damage ->
                    (damage.maxTargets() == 0 || ability.getMinTargets() == 0)
                            && ability.getEffects().stream().noneMatch(UnattachEquipmentFromSourceCost.class::isInstance);
            case DistributeCountersAmongTargetsEffect counters -> counters.allowsNoTargets();
            default -> true;
        };
    }

    /**
     * Whether the ability names its targets in a list of its own beside the division (Ajani, Mentor of Heroes), which
     * other instructions of it may read; any other ability's targets are the ones the division names.
     */
    public static boolean listsTargets(ActivatedAbility ability) {
        return ability.isMultiTarget();
    }

    /** The targets an activation names, {@code targetIds} or its single {@code targetId}. */
    public static List<UUID> announcedTargets(UUID targetId, List<UUID> targetIds) {
        return targetIds != null && !targetIds.isEmpty() ? List.copyOf(targetIds)
                : targetId != null ? List.of(targetId) : List.of();
    }
}
