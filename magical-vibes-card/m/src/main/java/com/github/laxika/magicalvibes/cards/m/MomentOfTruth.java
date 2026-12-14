package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsDistributeEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;

@CardRegistration(set = "MOM", collectorNumber = "67")
public class MomentOfTruth extends Card {

    public MomentOfTruth() {
        addSpellEffect(LookAtTopCardsDistributeEffect.oneEach(LookDestination.HAND,
                LookDestination.GRAVEYARD, LookDestination.BOTTOM_OF_LIBRARY));
    }
}
