package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.LinkedChoice;

import java.util.Objects;

/**
 * Has the source keep the permanent {@code permanent} names as its {@code link}, for its linked abilities: "the creature
 * put onto the battlefield with this" after the step that put it there (CR 607.2c; {@code Subjects.returned()},
 * {@link LinkedChoice#PUT_ONTO_BATTLEFIELD}). A permanent the player chooses is kept by its choice step
 * ({@code ChoosePermanentsEffect.keptAs}).
 */
public record LinkPermanentToSourceEffect(LinkedChoice link, PermanentSubject permanent) implements CardEffect {

    public LinkPermanentToSourceEffect {
        Objects.requireNonNull(link, "link");
        Objects.requireNonNull(permanent, "permanent");
        if (permanent.declaresTarget()) {
            throw new IllegalArgumentException("It is named, not targeted: " + permanent);
        }
    }
}
