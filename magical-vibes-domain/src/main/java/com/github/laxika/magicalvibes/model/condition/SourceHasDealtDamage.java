package com.github.laxika.magicalvibes.model.condition;

/**
 * The source permanent has dealt damage at least once since it became this game object.
 *
 * @param combatOnly when {@code true}, only combat damage counts ("hasn't dealt combat damage yet",
 *                   Ruric Thar, Magecrusher)
 */
public record SourceHasDealtDamage(boolean combatOnly) implements SourceCondition {

    /** Any damage, combat or noncombat, counts. */
    public SourceHasDealtDamage() {
        this(false);
    }

    /** Only combat damage counts. */
    public static SourceHasDealtDamage combat() {
        return new SourceHasDealtDamage(true);
    }

    @Override
    public String conditionName() {
        return combatOnly ? "has dealt combat damage" : "has dealt damage";
    }

    @Override
    public String conditionNotMetReason() {
        return combatOnly ? "it has not dealt combat damage yet" : "it has not dealt damage yet";
    }
}
