package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.Objects;

/**
 * The top card of {@code libraryOwner}'s library has the given card type: "if it's a land card" of "reveal the top card
 * of that player's library" (Paroxysm, {@code Subjects.triggeringPlayer()}). The owner is the first player the subject
 * names; {@link PlayerSubject.You} is the condition's controller wherever it is checked, any other subject is judged
 * as {@link PlayerMatches} judges its subject.
 */
public record TopCardOfLibraryType(CardType cardType, PlayerSubject libraryOwner) implements PlayerCondition {

    public TopCardOfLibraryType {
        Objects.requireNonNull(cardType, "cardType");
        Objects.requireNonNull(libraryOwner, "libraryOwner");
    }

    /** Checks the controller's library. */
    public TopCardOfLibraryType(CardType cardType) {
        this(cardType, Subjects.you());
    }

    @Override
    public String conditionName() {
        return "top card of library is a " + cardType.name().toLowerCase();
    }

    @Override
    public String conditionNotMetReason() {
        return "top card of library is not a " + cardType.name().toLowerCase();
    }
}
