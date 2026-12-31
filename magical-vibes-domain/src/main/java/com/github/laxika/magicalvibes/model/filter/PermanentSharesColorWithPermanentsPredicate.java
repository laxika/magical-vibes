package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;

import java.util.Objects;

/**
 * Matches a permanent that shares a color with one of the permanents {@code permanents} names: "if it shares a color with
 * that permanent" over {@code Subjects.thisWay(StepKind.CHOOSE)} (Guard Dogs). Each named permanent's colors are those it
 * has on the battlefield, else those it had as it last existed there (CR 608.2h); a colorless permanent shares a color
 * with nothing (CR 105.2c). The subject needs the resolving entry, so the reader binds the predicate to those colors as
 * the effect applies ({@code SubjectResolutionService.bindPermanentSubjects}, which a condition judged as an effect
 * resolves goes through); unbound, or with no permanent named, it matches nothing.
 */
public record PermanentSharesColorWithPermanentsPredicate(PermanentSubject permanents)
        implements PermanentRelationPredicate {

    public PermanentSharesColorWithPermanentsPredicate {
        Objects.requireNonNull(permanents, "permanents");
    }
}
