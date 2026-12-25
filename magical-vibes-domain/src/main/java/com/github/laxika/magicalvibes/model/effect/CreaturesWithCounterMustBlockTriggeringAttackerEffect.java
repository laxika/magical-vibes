package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;

/**
 * Non-targeted mass version of {@link MustBlockSourceEffect} (Magnetic Web): every creature on the
 * battlefield with a {@code counterType} counter on it must block the triggering attacker this turn
 * if able. The attacker is the stack entry's triggering permanent, set by {@code CombatAttackService} when the
 * {@code Triggers.creatureAttacks()} trigger is put on the stack.
 * <p>
 * A floating effect on the attacker until end of turn, read by {@code GameData.requiredBlockSourceCounts} for the
 * creatures that have the counter as blockers are declared, and weighed with the other requirements by
 * {@code CombatBlockService.BlockRequirementSearch} (CR 509.1c).
 */
public record CreaturesWithCounterMustBlockTriggeringAttackerEffect(CounterType counterType) implements CardEffect {
}
