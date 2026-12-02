package com.github.laxika.magicalvibes.model.amount;

/**
 * A base amount divided by a constant, rounded down ("half the number of Zombies you
 * control, rounded down" = {@code Divided(count, 2)}). The integer-division sibling of
 * {@link Scaled}.
 */
public record Divided(DynamicAmount amount, int divisor) implements DynamicAmount {

    /**
     * {@code amount} divided by {@code divisor}, rounded up ("a third of the cards in their hand", "round up each
     * time", Pox): {@code Divided(amount + divisor - 1, divisor)}, for an amount that is never negative (a count).
     */
    public static DynamicAmount roundedUp(DynamicAmount amount, int divisor) {
        return divisor == 1 ? amount : new Divided(new Sum(amount, new Fixed(divisor - 1)), divisor);
    }
}
