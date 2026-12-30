package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "SUM", collectorNumber = "77")
@CardRegistration(set = "ATQ", collectorNumber = "12")
@CardRegistration(set = "3ED", collectorNumber = "77")
@CardRegistration(set = "ME4", collectorNumber = "59")
public class Reconstruction extends Card {

    public Reconstruction() {
        // Return target artifact card from your graveyard to your hand.
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.ARTIFACT)));
    }
}
