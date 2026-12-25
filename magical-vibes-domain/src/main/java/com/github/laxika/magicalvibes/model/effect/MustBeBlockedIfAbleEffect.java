package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * "[This creature] must be blocked [by a {@code blockerFilter} creature] if able": a blocking requirement on the
 * attacker (CR 509.1c), printed on it, on an Aura or Equipment attached to it ("equipped creature must be blocked by an
 * Eldrazi if able", Slayer's Cleaver), or the payload of a resolution's floating effect on it. It is obeyed when at
 * least one blocker matching {@code blockerFilter} blocks it; no cost has to be paid to obey it. With a
 * {@code subject} it names a set and is floated on a player ({@link GrantStaticEffectToPlayerEffect}): "each creature
 * you control must be blocked this turn if able" binds each one that attacks while it lasts, one that arrived later
 * too (Joraga Invocation, CR 611.2c). {@code GameQueryService.mustBeBlockedRequirements} is its one reader.
 *
 * @param subject       the creatures that must be blocked, judged from the floating rule's controller as blockers are
 *                      declared; {@code null} for the creature carrying this effect
 * @param blockerFilter the creatures whose block obeys it, or {@code null} for any creature
 */
public record MustBeBlockedIfAbleEffect(PermanentSubject subject, PermanentPredicate blockerFilter)
        implements CardEffect {

    public MustBeBlockedIfAbleEffect {
        if (subject != null && (!subject.isSet() || subject.needsStackEntry())) {
            throw new IllegalArgumentException("This creature or a static set of creatures must be blocked: " + subject);
        }
    }

    /** "Must be blocked by a {@code blockerFilter} creature if able". */
    public MustBeBlockedIfAbleEffect(PermanentPredicate blockerFilter) {
        this(null, blockerFilter);
    }

    /** "[The creatures {@code subject} names] must be blocked if able", by any creature. */
    public MustBeBlockedIfAbleEffect(PermanentSubject subject) {
        this(subject, null);
    }

    /** "Must be blocked if able", by any creature. */
    public MustBeBlockedIfAbleEffect() {
        this(null, null);
    }
}
