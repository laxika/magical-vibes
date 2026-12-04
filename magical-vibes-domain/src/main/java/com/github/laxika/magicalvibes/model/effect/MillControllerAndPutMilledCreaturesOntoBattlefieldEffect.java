package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.EventValue;

/**
 * Avatar Destiny: mills cards from the controller's library, then returns the source card to its owner's hand and
 * puts up to {@code maxCount} creature cards milled by this resolution onto the battlefield, in one graveyard-leave
 * event. "Mill, then put creature cards milled this way onto the battlefield" without the source's return is
 * {@code MillEffect} + {@code ChooseCardEffect.upTo(cardsThisWay(MILL, creature), n)} +
 * {@code PutCardsOntoBattlefieldEffect(cardsThisWay(CHOOSE))} (The Grand Evolution).
 */
public record MillControllerAndPutMilledCreaturesOntoBattlefieldEffect(DynamicAmount count, int maxCount)
        implements CardEffect {

    public MillControllerAndPutMilledCreaturesOntoBattlefieldEffect {
        if (maxCount < 0) {
            throw new IllegalArgumentException("maxCount cannot be negative");
        }
    }

    @Override
    public boolean referencesEventValue() {
        return count instanceof EventValue;
    }
}
