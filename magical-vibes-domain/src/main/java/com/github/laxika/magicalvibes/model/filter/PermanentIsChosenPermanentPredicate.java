package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.LinkedChoice;

import java.util.Objects;

/**
 * Matches the permanent the source permanent's {@code link} pair of abilities chose (CR 607.1): "the chosen creature"
 * is {@link LinkedChoice#CHOSEN_PERMANENT}, "the creature put onto the battlefield with [this]" is
 * {@link LinkedChoice#PUT_ONTO_BATTLEFIELD}.
 *
 * @param link which of the source's linked choices
 */
public record PermanentIsChosenPermanentPredicate(LinkedChoice link) implements PermanentRelationPredicate {

    public PermanentIsChosenPermanentPredicate {
        Objects.requireNonNull(link, "link");
    }

    /** "The chosen [permanent]". */
    public PermanentIsChosenPermanentPredicate() {
        this(LinkedChoice.CHOSEN_PERMANENT);
    }
}
