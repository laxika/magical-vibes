package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * The top card of {@code libraryOwner}'s library matches the given card predicate. The owner is the first player the
 * subject names; {@link PlayerSubject.You} is the condition's controller wherever it is checked, any other subject is
 * judged as {@link PlayerMatches} judges its subject.
 */
public record TopCardOfLibraryMatchesPredicate(CardPredicate predicate, PlayerSubject libraryOwner)
        implements PlayerCondition {

    public TopCardOfLibraryMatchesPredicate {
        Objects.requireNonNull(predicate, "predicate");
        Objects.requireNonNull(libraryOwner, "libraryOwner");
    }

    /** Checks the controller's library. */
    public TopCardOfLibraryMatchesPredicate(CardPredicate predicate) {
        this(predicate, Subjects.you());
    }

    @Override
    public String conditionName() {
        return "top card of library matches the required predicate";
    }

    @Override
    public String conditionNotMetReason() {
        return "top card of library does not match the required predicate";
    }
}
