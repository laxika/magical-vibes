package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;

@CardRegistration(set = "POR", collectorNumber = "164")
@CardRegistration(set = "6ED", collectorNumber = "224")
@CardRegistration(set = "VIS", collectorNumber = "105")
public class ElvenCache extends Card {

    public ElvenCache() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(null));
    }
}
