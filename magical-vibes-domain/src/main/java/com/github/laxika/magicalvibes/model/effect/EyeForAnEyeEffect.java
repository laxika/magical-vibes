package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;

/**
 * "The next time [source] would deal damage to you this turn, instead that source deals that much damage to you and
 * this deals that much damage to that source's controller" (Eye for an Eye, after a {@link ChooseDamageSourceEffect}:
 * {@code thisWay(CHOOSE)}). A replacement effect (CR 614.1a) that keeps the damage to you and adds a second event: the
 * damage to the source's controller is dealt by this spell under its controller's control, not by the source. One-shot:
 * the next damage event from that source to you uses it up.
 *
 * @param source whose next damage to you is reflected
 */
public record EyeForAnEyeEffect(PermanentSubject source) implements CardEffect {

    /** "The next time a source of your choice would deal damage to you this turn, …", after a {@link ChooseDamageSourceEffect}. */
    public EyeForAnEyeEffect() {
        this(Subjects.thisWay(StepKind.CHOOSE));
    }
}
