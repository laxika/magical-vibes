package com.github.laxika.magicalvibes.model;

import java.util.Map;

/**
 * What mana was spent to cast a spell, by color and by what produced it. A spell on the stack keeps it from the moment
 * it becomes cast, and the permanent it resolves into keeps it from there (CR 400.7d), so an ability of that permanent
 * reads its own spell's payment: an object that wasn't cast (a returned or flickered card, a token, a copy of a spell)
 * has {@link #NONE} (CR 400.7, 707.10).
 *
 * @param byColor  the mana of each color, and the colorless mana, spent
 * @param snow     how much of it a snow source produced
 * @param treasure how much of it a Treasure produced
 * @param artifact how much of it an artifact produced, Treasures included
 * @param cave     how much of it a Cave produced
 * @param desert   how much of it a Desert produced
 */
public record ManaSpentOnCast(Map<ManaColor, Integer> byColor, int snow, int treasure, int artifact, int cave,
                              int desert) {

    public static final ManaSpentOnCast NONE = new ManaSpentOnCast(Map.of(), 0, 0, 0, 0, 0);

    public ManaSpentOnCast {
        byColor = byColor == null || byColor.isEmpty() ? Map.of() : Map.copyOf(byColor);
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
