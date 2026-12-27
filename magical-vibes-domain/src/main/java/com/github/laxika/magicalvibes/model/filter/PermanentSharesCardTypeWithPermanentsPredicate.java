package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;

import java.util.Objects;

/**
 * Matches a permanent that shares a card type with one of the permanents {@code permanents} names: "each opponent may
 * sacrifice a permanent that shares a card type with it" over {@code Subjects.departedThisWay(StepKind.SACRIFICE)}
 * (Braids, Arisen Nightmare; with an artifact creature named, an artifact or a creature qualifies). The named
 * permanents' card types are read as {@link CardSharesCardTypeWithPermanentsPredicate} reads them, live or as they last
 * existed (CR 608.2h), and fixed once as the effect applies; the reader with the resolving entry binds the predicate to
 * them ({@code SubjectResolutionService.bindPermanentSubjects}, which a resolution-time sacrifice cost's candidates go
 * through). Unbound, or with no card type named, it matches nothing.
 */
public record PermanentSharesCardTypeWithPermanentsPredicate(PermanentSubject permanents)
        implements PermanentRelationPredicate {

    public PermanentSharesCardTypeWithPermanentsPredicate {
        Objects.requireNonNull(permanents, "permanents");
    }
}
