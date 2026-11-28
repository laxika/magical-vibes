package com.github.laxika.magicalvibes.model.effect;

/**
 * End-step effect for Krovikan Vampire: put each creature card dealt damage by this creature this
 * turn that died (and is still continuously in a graveyard) onto the battlefield under your
 * control, together through the entry batch, recorded as returned this resolution; the card links them for the
 * control-loss sacrifice with a following {@link RegisterSourceControlLossSacrificeTriggerEffect}.
 */
public record ReturnDamagedCreaturesThatDiedUnderControlEffect() implements ControlStealingEffect {

    @Override
    public Duration controlDuration() {
        return Duration.PERMANENT;
    }
}
