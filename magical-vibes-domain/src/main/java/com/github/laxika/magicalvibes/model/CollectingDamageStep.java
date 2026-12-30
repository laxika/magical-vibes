package com.github.laxika.magicalvibes.model;

/** The step of the simultaneous damage event {@code event}, the effect at {@code index}, whose damage is being held. */
public record CollectingDamageStep(ResolutionDamageEvent event, int index) {
}
