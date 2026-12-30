package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;

@CardRegistration(set = "TDM", collectorNumber = "169")
public class AuroralProcession extends Card {

    public AuroralProcession() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(null));
    }
}
