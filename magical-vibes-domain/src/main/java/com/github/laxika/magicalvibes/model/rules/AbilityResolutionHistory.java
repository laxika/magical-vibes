package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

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
     * How many times an ability of the permanent {@code sourcePermanentId} that counts its own resolutions
     * ({@link CardEffect#hasAbilityResolutionCondition}) resolved, the one resolving now included.
     */
    public static int countedResolutions(TurnHistory history, UUID sourcePermanentId) {
        if (sourcePermanentId == null) {
            return 0;
        }
        return (int) history.events(SpellEvent.AbilityResolved.class)
                .filter(resolved -> sourcePermanentId.equals(resolved.sourcePermanentId())
                        && resolved.effects().stream().anyMatch(CardEffect::hasAbilityResolutionCondition))
                .count();
    }
}
