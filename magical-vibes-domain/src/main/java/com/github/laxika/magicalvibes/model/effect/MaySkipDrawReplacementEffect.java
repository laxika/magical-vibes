package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.DrawReplacementKind;

/**
 * Capability marker for a static effect that may replace its controller's draw with an alternative.
 *
 * <p>The ones that apply only in their controller's draw step ({@link #drawStepOnly()}, Fasting) are
 * offered by {@code StepTriggerService.handleDrawStep} for the turn-based draw. A replacement of any
 * draw is a {@link DrawReplacementEffect} ({@code DrawReplacementEffect.mayInstead()}).
 */
public interface MaySkipDrawReplacementEffect extends CardEffect {

    DrawReplacementKind replacementKind();

    /** Whether the replacement applies only during its controller's draw step (Fasting). */
    default boolean drawStepOnly() {
        return false;
    }
}
