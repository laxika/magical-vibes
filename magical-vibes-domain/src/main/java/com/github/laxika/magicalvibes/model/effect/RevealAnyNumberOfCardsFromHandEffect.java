package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "{T}: Reveal any number of [filter] cards in your hand. Add [mana] for each card revealed this way" (Metalworker,
 * Sacellum Godspeaker): a mana ability's reveal. A mana ability resolves at once, off the stack, so
 * {@code ActivatedAbilityExecutionService} asks for the cards itself and the {@link AwardManaEffect} after this reads
 * how many were revealed as its event value. Has no handler. A reveal of a spell or an ability on the stack is
 * {@code ChooseCardEffect.upTo(Subjects.cardsInYourHand(filter), Integer.MAX_VALUE, ...)} +
 * {@code RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE))}, its count
 * {@code new AmountThisWay(StepKind.REVEAL)}.
 *
 * @param filter the cards that may be revealed
 */
public record RevealAnyNumberOfCardsFromHandEffect(CardPredicate filter) implements CardEffect {
}
