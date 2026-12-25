package com.github.laxika.magicalvibes.model.effect;

/**
 * "... can't attack", as a rule a resolution floats: on a creature it names ("target creature can't attack this turn",
 * "that creature can't attack during its controller's next turn", {@link ApplyRuleToPermanentEffect}), or over a set
 * ({@link GrantStaticEffectToPlayerEffect}): "creatures can't attack this turn" (Festival), "creatures that player
 * controls" (Oriss, Samite Guardian), "other creatures" ({@code except(allCreatures(), targetDeclaredElsewhere())},
 * Intimidation Bolt), the creatures outside a chosen pile (Fight or Flight). Which creatures a set stops is judged as
 * attackers are declared (CR 611.2c). A printed "can't attack" is {@link CantAttackOrBlockUnlessEffect} or
 * {@link EnchantedCreatureCantAttackOrBlockEffect}. The blocking side is {@link CantBlockEffect}.
 *
 * @param subject the set of creatures that can't attack, or {@code null} for the creature the effect is on
 */
public record CantAttackEffect(PermanentSubject subject) implements RuleOverSetEffect {

    public CantAttackEffect {
        if (subject != null && !RuleOverSetEffect.isRuleSet(subject)) {
            throw new IllegalArgumentException("A rule on named creatures is floated on each of them: " + subject);
        }
    }

    /** "This creature can't attack". */
    public CantAttackEffect() {
        this(null);
    }

    @Override
    public CantAttackEffect withSubject(PermanentSubject newSubject) {
        return new CantAttackEffect(newSubject);
    }
}
