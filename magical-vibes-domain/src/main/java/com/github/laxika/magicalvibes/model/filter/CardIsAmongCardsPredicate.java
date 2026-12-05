package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.effect.CardSubject;

import java.util.Objects;

/**
 * Matches a card that is one of the cards {@code cards} names: "until end of turn, you may cast that card without paying
 * its mana cost" after a seek, over {@code Subjects.cardsThisWay(StepKind.SEEK)}, as the filter of a grant judged later
 * without the entry ({@code GrantFreeCastForNextMatchingSpellEffect}). The subject needs the resolving entry, so a
 * handler binds the predicate to those cards' identities as the effect applies
 * ({@code SubjectResolutionService.bindCardSubjects}, CR 608.2h); unbound, or with no card named, it matches nothing.
 */
public record CardIsAmongCardsPredicate(CardSubject cards) implements CardPredicate {

    public CardIsAmongCardsPredicate {
        Objects.requireNonNull(cards, "cards");
    }
}
