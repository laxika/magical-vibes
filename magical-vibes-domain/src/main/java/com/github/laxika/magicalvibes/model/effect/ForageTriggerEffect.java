package com.github.laxika.magicalvibes.model.effect;

/**
 * No card uses it: {@code ForageEffect}'s handler puts it after the exile or sacrifice half it chose. It records the
 * entry's {@link com.github.laxika.magicalvibes.model.StepKind#FORAGE} step and raises the "whenever you forage" event.
 */
public record ForageTriggerEffect() implements CardEffect {
}
