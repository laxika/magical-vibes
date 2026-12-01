package com.github.laxika.magicalvibes.model.amount;

/**
 * A base amount halved and rounded up (e.g. "loses half their life, rounded up" =
 * {@code HalvedRoundedUp(TargetPlayerLifeTotal)}). The round-up sibling of {@link Divided} — where
 * {@code Divided(amount, 2)} floors, this ceils. Composable over any {@link DynamicAmount}.
 */
public record HalvedRoundedUp(DynamicAmount amount) implements DynamicAmount {

    /**
     * "Half your life, rounded up" (Ebonblade Reaper, Chainer's Torment, Skull Storm's "half their life", the
     * "pay half your life" cost): the controller's life total, halved and rounded up, where a negative life total is
     * halved as 0 (Ebonblade Reaper's and Personal Incarnation's rulings), so the amount is never negative.
     */
    public static DynamicAmount ofControllerLife() {
        return new HalvedRoundedUp(new Max(new Fixed(0), new ControllerLifeTotal()));
    }
}
