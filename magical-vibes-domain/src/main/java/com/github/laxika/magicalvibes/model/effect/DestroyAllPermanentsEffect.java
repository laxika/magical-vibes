package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * "Destroy all [permanents]" with a rider that acts once per destroyed permanent for its controller ("for each land
 * destroyed this way, this deals 1 damage to that land's controller unless they pay {2}", Stench of Evil). A plain wipe
 * is {@link DestroyTargetPermanentEffect#all}; a rider over what it destroyed that reads a step result is a later step
 * ("the controller of each of those artifacts gains life equal to its mana value", Seeds of Innocence:
 * {@code GainLifeEffect} over {@code AmountThisWay(DESTROY, MANA_VALUE)}).
 *
 * <p>Every permanent matching {@code filter} on every battlefield is destroyed as one event, recorded as a
 * {@code StepKind.DESTROY} step with its departures; then {@code thenEffect} resolves with the destroyed count on
 * {@code StackEntry.eventValue} and the destroyed permanents' controllers, one per permanent, on the entry's event
 * players, against the effect's controller.
 *
 * @param filter     which permanents are destroyed
 * @param thenEffect the per-destroyed-permanent rider resolved after the destruction
 */
public record DestroyAllPermanentsEffect(
        PermanentPredicate filter,
        CardEffect thenEffect
) implements BoardWipeEffect {

    public DestroyAllPermanentsEffect {
        Objects.requireNonNull(thenEffect, "thenEffect (a plain wipe is DestroyTargetPermanentEffect.all)");
    }

    /** Destroy-all always sweeps the board. */
    @Override
    public boolean sweepsBoard() {
        return true;
    }
}
