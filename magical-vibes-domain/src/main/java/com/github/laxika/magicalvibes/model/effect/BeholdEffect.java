package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.Objects;

/**
 * "Behold a [subtype]": reveal a matching card from your hand or choose a matching permanent you control
 * (CR 701.4a). The chosen object stays where it is. A {@link com.github.laxika.magicalvibes.model.StepKind#BEHOLD}
 * step: it records the beheld object as its choice is answered, and nothing when there is nothing to behold, so "if
 * you do" is {@code ConditionalEffect(HappenedThisWay.beheld(), …)} after it. "You may behold" is a {@link MayEffect}
 * around it, asked only when the player can behold ({@code CanBeholdSubtype}).
 */
public record BeholdEffect(CardSubtype subtype) implements CardEffect {

    public BeholdEffect {
        Objects.requireNonNull(subtype, "subtype");
    }
}
