package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The resolutions of activated and triggered abilities a {@link TurnHistory} records
 * ({@link SpellEvent.AbilityResolved}): an ability that was countered or left the stack without resolving is not one,
 * and a copy of an ability that resolved is.
 */
public final class AbilityResolutionHistory {

    private AbilityResolutionHistory() {
    }

    /**
     * How many times the ability of the permanent {@code sourcePermanentId} resolving now, which counts its own
     * resolutions ({@link CardEffect#hasAbilityResolutionCondition}), resolved, this time included: the latest such
     * resolution of that permanent, and the earlier ones of the same ability of it ({@code abilityKey}; CR 113.2c: a
     * permanent's other abilities, and other instances of this one, count on their own).
     */
    public static int countedResolutions(TurnHistory history, UUID sourcePermanentId) {
        if (sourcePermanentId == null) {
            return 0;
        }
        List<SpellEvent.AbilityResolved> counting = history.events(SpellEvent.AbilityResolved.class)
                .filter(resolved -> sourcePermanentId.equals(resolved.sourcePermanentId())
                        && resolved.effects().stream().anyMatch(CardEffect::hasAbilityResolutionCondition))
                .toList();
        if (counting.isEmpty()) {
            return 0;
        }
        String resolvingNow = counting.getLast().abilityKey();
        return (int) counting.stream()
                .filter(resolved -> Objects.equals(resolvingNow, resolved.abilityKey()))
                .count();
    }
}
