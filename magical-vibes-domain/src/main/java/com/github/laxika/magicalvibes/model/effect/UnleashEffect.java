package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.InCopies;

/**
 * The as-enters half of unleash: "You may have this permanent enter with an
 * additional +1/+1 counter on it."
 * <p>
 * Added as a static ability and handled during
 * battlefield entry by {@code BattlefieldEntryService}, which prompts the controller with a "you
 * may" choice; accepting puts one +1/+1 counter on the permanent.
 * <p>
 * The other half of the keyword — "this permanent can't block as long as it has a +1/+1 counter on
 * it" — is not part of this effect: cards pair it with a STATIC
 * {@code CantAttackOrBlockUnlessEffect.block(...)} whose condition is the {@code NotCondition} of
 * {@code Conditions.countersOnSourceAtLeast(1, PLUS_ONE_PLUS_ONE)}.
 */
@InCopies(InCopies.Treatment.COPIED)
public record UnleashEffect(BattlefieldEntryRequest entryRequest) implements CardEffect {
    public UnleashEffect() {
        this(null);
    }
}
