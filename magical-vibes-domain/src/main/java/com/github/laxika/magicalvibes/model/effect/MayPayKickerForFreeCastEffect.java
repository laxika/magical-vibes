package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Zone;

/**
 * Marker for the optional kicker payment offered while a spell is cast without paying its mana cost
 * (kicker is an optional additional cost, so it may still be paid; CR 118.9, CR 601.2b). Queued by
 * {@code FreeCastCostAnnouncementSupport} for the face cast from {@code zone}; the pending ability's target card is the
 * card being cast, and the cast goes on as {@code resume} says.
 */
public record MayPayKickerForFreeCastEffect(Zone zone, PayFreeCastCostIncreaseEffect.PausedCast resume)
        implements CardEffect {

    public MayPayKickerForFreeCastEffect {
        java.util.Objects.requireNonNull(resume, "resume");
    }
}
