package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

/**
 * "This creature can't block": a static ability of the creature or of an Aura on it, or a rule a resolution floats on
 * it ("target creature can't block this turn", {@link ApplyRuleToPermanentEffect}), which losing its abilities doesn't
 * end.
 *
 * <p>With a set, only floated ({@link GrantStaticEffectToPlayerEffect}): "creatures without flying can't block this
 * turn" (Falter), "creatures target player controls" (Ember Gale), "other creatures they control"
 * ({@code except(controlledBy(...), thisWay(CHOOSE))}, Goblin War Cry). Which creatures it stops is judged as blockers
 * are declared (CR 611.2c).
 *
 * @param subject the set of creatures that can't block, or {@code null} for the creature the effect is on
 */
public record CantBlockEffect(PermanentSubject subject) implements BlockingRestrictionEffect, RuleOverSetEffect {

    public CantBlockEffect {
        if (subject != null && !RuleOverSetEffect.isRuleSet(subject)) {
            throw new IllegalArgumentException("A rule on named creatures is floated on each of them: " + subject);
        }
    }

    /** "This creature can't block". */
    public CantBlockEffect() {
        this(null);
    }

    @Override
    public CantBlockEffect withSubject(PermanentSubject newSubject) {
        return new CantBlockEffect(newSubject);
    }

    @Override
    public boolean cantBlock() {
        return subject == null;
    }

    @Override
    public PermanentPredicate globalCantBlockBlockerMatcher() {
        return floatedOver();
    }

    @Override
    public PermanentPredicate globalCantBlockAttackerMatcher() {
        return subject == null ? null : new PermanentTruePredicate();
    }

    @Override
    public String globalCantBlockDescription() {
        return subject == null ? null : "can't block this turn";
    }
}
