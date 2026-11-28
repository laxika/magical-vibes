package com.github.laxika.magicalvibes.model.effect;

/**
 * "Sacrifice it when you lose control of this creature" (Krovikan Vampire): links each permanent {@code subject} names to
 * the resolving ability's source, so that when the ability's controller loses control of the source, a delayed
 * triggered ability makes them sacrifice each linked permanent they still control (CR 603.7a). Nothing is linked when
 * the source has already left the battlefield. The link is kept in {@code GameData.seraphReturnedCreatures} and read
 * by the state-based check that puts those triggers on the stack.
 *
 * @param subject the permanents to link, usually {@code Subjects.returnedThisResolution()} after a put step
 */
public record RegisterSourceControlLossSacrificeTriggerEffect(PermanentSubject subject) implements CardEffect {
}
