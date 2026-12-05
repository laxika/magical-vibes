package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.effect.CardSubject;

import java.util.Objects;

/**
 * Matches a card whose mana value is at least the greatest mana value among the cards {@code cards} names, so a card
 * among them is one tied for the greatest: "a random creature card with the greatest mana value among creature cards in
 * your hand" is a random choice over {@code cardsInYourHand(creature and this)} with this over
 * {@code cardsInYourHand(creature)} (Fuel Tank Feaster). A card with {X} in its mana cost counts X as 0 there
 * (CR 202.3e). The subject needs the resolving entry, so a handler binds the predicate to that greatest mana value as
 * the effect applies ({@code SubjectResolutionService.bindCardSubjects}); unbound, or with no card named, it matches
 * nothing.
 */
public record CardHasGreatestManaValueAmongCardsPredicate(CardSubject cards) implements CardPredicate {

    public CardHasGreatestManaValueAmongCardsPredicate {
        Objects.requireNonNull(cards, "cards");
    }
}
