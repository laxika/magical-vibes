package com.github.laxika.magicalvibes.model;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What mana was spent to cast a spell, by color and by what produced it. The payment of the spell's total cost says it
 * ({@link #of}); the spell keeps it for as long as it exists, on the stack and as it last existed there (CR 608.2h), and
 * the permanent it resolves into keeps it from there (CR 400.7d), so whatever asks reads its own spell's payment: an
 * object that wasn't cast (a returned or flickered card, a token, a copy of a spell) has {@link #NONE} (CR 400.7,
 * 707.10).
 *
 * @param byColor     the mana of each color, and the colorless mana, spent
 * @param snowByColor how much of it a snow source produced, for each color and colorless
 * @param creature    how much of it a creature produced
 * @param treasure    how much of it a Treasure produced
 * @param artifact    how much of it an artifact produced, Treasures included
 * @param cave        how much of it a Cave produced
 * @param desert      how much of it a Desert produced
 * @param bySource    how much of it each permanent produced whose mana a spell-cast trigger watches (CR 106.6)
 * @param onX         the mana of each color spent on the {X} of its mana cost, when that restricts the colors it may be
 *                    paid with, else empty
 */
public record ManaSpentOnCast(Map<ManaColor, Integer> byColor, Map<ManaColor, Integer> snowByColor, int creature,
                              int treasure, int artifact, int cave, int desert, Map<UUID, Integer> bySource,
                              Map<ManaColor, Integer> onX) {

    public static final ManaSpentOnCast NONE =
            new ManaSpentOnCast(Map.of(), Map.of(), 0, 0, 0, 0, 0, Map.of(), Map.of());

    public ManaSpentOnCast {
        byColor = Map.copyOf(byColor);
        snowByColor = Map.copyOf(snowByColor);
        bySource = Map.copyOf(bySource);
        onX = Map.copyOf(onX);
    }

    /** What {@code payment} spent, {@code onX} of it on a color-restricted {X}. */
    public static ManaSpentOnCast of(ManaPayment payment, Map<ManaColor, Integer> onX) {
        if (payment.units().isEmpty()) {
            return NONE;
        }
        int treasure = payment.count(ManaSourceTrait.TREASURE);
        return new ManaSpentOnCast(payment.countByColor(), payment.countByColor(ManaSourceTrait.SNOW),
                payment.count(ManaSourceTrait.CREATURE), treasure, treasure + payment.count(ManaSourceTrait.ARTIFACT),
                payment.count(ManaSourceTrait.CAVE), payment.count(ManaSourceTrait.DESERT),
                payment.spellCastTriggerSources(), onX);
    }

    /** This mana and {@code other}, which paid another part of the same spell's cost. */
    public ManaSpentOnCast plus(ManaSpentOnCast other) {
        return other.total() == 0 ? this : new ManaSpentOnCast(sum(byColor, other.byColor),
                sum(snowByColor, other.snowByColor), creature + other.creature, treasure + other.treasure,
                artifact + other.artifact, cave + other.cave, desert + other.desert, sum(bySource, other.bySource),
                sum(onX, other.onX));
    }

    private static <K> Map<K, Integer> sum(Map<K, Integer> some, Map<K, Integer> others) {
        Map<K, Integer> sum = new HashMap<>(some);
        others.forEach((key, amount) -> sum.merge(key, amount, Integer::sum));
        return sum;
    }

    /** How much mana was spent. */
    public int total() {
        return total(byColor);
    }

    /** How much of it a snow source produced. */
    public int snow() {
        return total(snowByColor);
    }

    private static int total(Map<ManaColor, Integer> amounts) {
        int total = 0;
        for (int amount : amounts.values()) {
            total += amount;
        }
        return total;
    }

    /** The mana of {@code color} spent. */
    public int ofColor(ManaColor color) {
        return byColor.getOrDefault(color, 0);
    }

    /** The number of colors of mana spent; colorless is no color (CR 105.1). */
    public int colorCount() {
        return (int) byColor.entrySet().stream()
                .filter(spent -> spent.getKey() != ManaColor.COLORLESS && spent.getValue() > 0)
                .count();
    }
}
