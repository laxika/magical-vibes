package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;

import java.util.UUID;

/**
 * One replacement or prevention effect that can apply to damage dealt to a permanent, as
 * {@link DamagePreventionService#creatureDamageSteps()} lists them. The CR 616.1 ordering
 * ({@code PermanentDamagePreventions}) offers each applicable step to the permanent's controller, for
 * noncombat, combat and redirected damage alike.
 *
 * @param family     identifies the step for CR 614.5 bookkeeping
 * @param label      what the controller sees when choosing
 * @param kind       how the step modifies the damage
 * @param pure       whether the step only changes the amount (nothing consumed, no rider)
 * @param applies    whether the step would modify {@code damage} now, without changing the game
 * @param apply      applies the step and returns the damage left
 * @param departs    the permanent's departure from the battlefield that {@code apply} would perform instead of the
 *                   damage ("destroy it instead", "sacrifice it"), or {@code null}; the CR 616.1 ordering asks that
 *                   departure's questions before applying the step (CR 616.1f)
 */
public record CreatureDamageStep(String family, String label, ReplacementOption.Kind kind, boolean pure,
                                 Applies applies, Apply apply, Departs departs) {

    /** A step that never makes the permanent leave the battlefield. */
    public CreatureDamageStep(String family, String label, ReplacementOption.Kind kind, boolean pure,
                              Applies applies, Apply apply) {
        this(family, label, kind, pure, applies, apply, (gameData, context, damage) -> null);
    }

    /**
     * Who the damage is dealt to and how, for the steps.
     *
     * @param damageSourceKey the identity source-keyed shields use: the source permanent, or the spell's card
     */
    public record Context(Permanent permanent, boolean combatDamage, Permanent damageSource, UUID damageSourceKey) {

        /** Damage whose source is {@code damageSource}, or a spell no shield names when it is {@code null}. */
        public Context(Permanent permanent, boolean combatDamage, Permanent damageSource) {
            this(permanent, combatDamage, damageSource, damageSource == null ? null : damageSource.getId());
        }
    }

    @FunctionalInterface
    public interface Applies {
        boolean test(GameData gameData, Context context, int damage);
    }

    @FunctionalInterface
    public interface Apply {
        int apply(GameData gameData, Context context, int damage);
    }

    @FunctionalInterface
    public interface Departs {
        /**
         * The departure applying the step to {@code damage} now would perform, without changing the game, or
         * {@code null} when it wouldn't make the permanent leave.
         */
        DepartureIntent departure(GameData gameData, Context context, int damage);
    }
}
