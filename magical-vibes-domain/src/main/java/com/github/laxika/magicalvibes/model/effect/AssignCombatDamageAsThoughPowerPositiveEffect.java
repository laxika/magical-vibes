package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect of the source creature: "if this creature's power is negative, it assigns combat damage as though
 * its power were positive" (Loot, the Anomaly). It changes only the amount of combat damage the creature assigns,
 * which becomes the absolute value of its power; every other rule and effect that reads its power sees the real
 * value. An effect that has it assign combat damage equal to its toughness or mana value still wins.
 */
public record AssignCombatDamageAsThoughPowerPositiveEffect() implements CombatDamageAssignmentEffect {

    @Override
    public PermanentSubject subject() {
        return Subjects.source();
    }

    @Override
    public CombatDamageAssignmentMode assignmentMode() {
        return CombatDamageAssignmentMode.POWER_AS_THOUGH_POSITIVE;
    }
}
