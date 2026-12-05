package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;

import java.util.Objects;

/**
 * Matches a card that shares a color with one of the permanents {@code permanents} names: "an instant or sorcery card
 * that shares a color with this planeswalker" over {@code Subjects.source()} (Kasmina, Enigma Sage). Each permanent's
 * colors are those it has on the battlefield, else those it had as it last existed there (CR 608.2h); a colorless
 * permanent shares a color with nothing (CR 105.2c). The subject needs the resolving entry, so a handler binds the
 * predicate to those colors as the effect applies ({@code SubjectResolutionService.bindCardSubjects}); unbound, or with
 * no permanent named, it matches nothing.
 */
public record CardSharesColorWithPermanentsPredicate(PermanentSubject permanents) implements CardPredicate {

    public CardSharesColorWithPermanentsPredicate {
        Objects.requireNonNull(permanents, "permanents");
    }
}
