package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * A rule that may be about a set of permanents ("creatures target player controls can't block") and changes none of
 * their characteristics, so a resolution that floats it ({@link GrantStaticEffectToPlayerEffect}) doesn't lock the set:
 * whatever matches when the rule is read is bound, later arrivals included (CR 611.2c). What the set's words fix is
 * written in as the rule begins (CR 608.2h): its players, the target and the permanents it leaves out, and the values
 * the resolution chose. The floating copy is then over {@code controlledBy(eachPlayer(), predicate)}, the predicate
 * judged from the floating rule's controller.
 */
public interface RuleOverSetEffect extends CardEffect {

    /** The set, or {@code null} for the rule on the one permanent that carries it. */
    PermanentSubject subject();

    /** This rule over {@code subject}. */
    CardEffect withSubject(PermanentSubject subject);

    /** The predicate of a floated rule over a set, {@code null} for any other form of the rule. */
    default PermanentPredicate floatedOver() {
        return subject() instanceof PermanentSubject.ControlledBy(PlayerSubject.Each each, PermanentPredicate rule)
                && each.relation() == PlayerSubject.Relation.ALL ? rule : null;
    }

    /** Whether a rule can be made of {@code subject}: a set, or a set but the permanents another subject names. */
    static boolean isRuleSet(PermanentSubject subject) {
        return subject instanceof PermanentSubject.ControlledBy
                || subject instanceof PermanentSubject.Except except
                && except.permanents() instanceof PermanentSubject.ControlledBy;
    }
}
