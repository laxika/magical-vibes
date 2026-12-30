package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageModifiers.DamageBonus;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageModifiers.DamageMultiplier;

import java.util.List;

/** What the damage doublings and bonuses the game lists one by one come to together. */
public final class DamageEffects {

    private DamageEffects() {
    }

    /** What {@code multipliers} multiply damage by together. */
    public static int product(List<DamageMultiplier> multipliers) {
        return multipliers.stream().mapToInt(DamageMultiplier::factor).reduce(1, Math::multiplyExact);
    }

    /** What {@code bonuses} add to damage together. */
    public static int total(List<DamageBonus> bonuses) {
        return bonuses.stream().mapToInt(DamageBonus::amount).sum();
    }
}
