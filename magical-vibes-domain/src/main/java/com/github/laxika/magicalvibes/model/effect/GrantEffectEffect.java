package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Set;

/**
 * Grants the static ability {@code effect} to the permanents {@code subject} names and {@code filter} matches.
 */
public record GrantEffectEffect(CardEffect effect, PermanentSubject subject, PermanentPredicate filter,
                                CardEffect sameAbilityEarlierPart)
        implements SameAbilityPart {

    public GrantEffectEffect(CardEffect effect, PermanentSubject subject, PermanentPredicate filter) {
        this(effect, subject, filter, null);
    }

    public GrantEffectEffect(CardEffect effect, PermanentSubject subject) {
        this(effect, subject, null);
    }

    /**
     * This static grant as a later part of the same ability as {@code earlierPart} (see {@link SameAbilityPart}): a
     * station band's or a celebration ability's other abilities.
     */
    public GrantEffectEffect partOfSameAbilityAs(CardEffect earlierPart) {
        return new GrantEffectEffect(effect, subject, filter, earlierPart);
    }

    @Override
    public Set<Class<? extends CardEffect>> grantedStaticEffectTypes() {
        return StaticEffectTypes.givenWith(effect);
    }
}
