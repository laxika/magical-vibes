package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "Target opponent exiles cards from the top of their library until they exile an instant, sorcery, or creature card.
 * You may cast that card without paying its mana cost. If you cast a creature spell this way, it gains haste and 'At
 * the beginning of the end step, sacrifice this creature.'" (Strago and Relm): the cards not cast stay exiled.
 *
 * <p>Without the creature riders this is {@code ExileCardsFromTopUntilEffect} + {@code CastCardEffect.of(cardsThisWay(
 * EXILE, filter)).withoutPayingItsManaCost()} (+ {@code PutCardsIntoLibraryEffect.onBottomInRandomOrder(cardsThisWay(
 * EXILE))} for "put the exiled cards that weren't cast this way on the bottom": Chaos Wand, Dazzling Sphinx, Gríma);
 * {@code CastCardEffect} has no rider for the permanent a cast creature spell becomes.
 */
public record RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffect(
        CardPredicate predicate,
        boolean grantHaste,
        boolean sacrificeAtEndStep)
        implements CardEffect {

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.harmful(TargetPredicates.player());
    }
}
