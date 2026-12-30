package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Conditional wrapper for aura static effects: checks whether the enchanted permanent matches
 * a predicate. If it does, the {@code ifMatch} effect is active; otherwise, the {@code ifNotMatch}
 * effect is active.
 */
public record EnchantedPermanentConditionalEffect(
        PermanentPredicate filter,
        CardEffect ifMatch,
        CardEffect ifNotMatch
) implements CardEffect {
    @Override
    public Set<Class<? extends CardEffect>> grantedStaticEffectTypes() {
        return Stream.of(ifMatch, ifNotMatch).filter(Objects::nonNull)
                .flatMap(branch -> branch.grantedStaticEffectTypes().stream())
                .collect(Collectors.toUnmodifiableSet());
    }
}
