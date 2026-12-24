package com.github.laxika.magicalvibes.model.effect;

/**
 * Fasting's static ability: "If you would begin your draw step, you may skip that step instead. If you do, you gain 2
 * life." {@code StepTriggerService.handleDrawStep} offers it ({@link OfferSkipDrawStepEffect}); a replacement of a draw
 * is a {@link DrawReplacementEffect}.
 */
public record FastingEffect() implements CardEffect {
}
