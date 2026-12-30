package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;

import java.util.Objects;

/**
 * Matches a card whose {@code stat} is at least the greatest among the cards {@code cards} names, so a card among them
 * is one tied for the greatest: "a random creature card with the greatest mana value among creature cards in your hand"
 * is a random choice over {@code cardsInYourHand(creature and this)} with this over {@code cardsInYourHand(creature)}
 * (Fuel Tank Feaster), "the creature card in your graveyard with the greatest power" a choice over the graveyard
 * (Desecrator Hag). A card with {X} in its mana cost counts X as 0 there (CR 202.3e). The subject needs the resolving
 * entry, so a handler binds the predicate to that greatest value as the effect applies
 * ({@code SubjectResolutionService.bindCardSubjects}); unbound, or with no card named, it matches nothing.
 */
public record CardHasGreatestAmongCardsPredicate(Stat stat, CardSubject cards) implements CardPredicate {

    public CardHasGreatestAmongCardsPredicate {
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(cards, "cards");
    }
}
