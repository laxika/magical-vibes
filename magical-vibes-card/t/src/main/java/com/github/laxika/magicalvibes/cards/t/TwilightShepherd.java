package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SHM", collectorNumber = "25")
@CardRegistration(set = "DDC", collectorNumber = "11")
@CardRegistration(set = "DVD", collectorNumber = "11")
@CardRegistration(set = "C14", collectorNumber = "94")
public class TwilightShepherd extends Card {

    public TwilightShepherd() {
        // Flying, vigilance and persist are loaded from Scryfall and resolved automatically.

        // When this creature enters, return to your hand all cards in your graveyard that were put
        // there from the battlefield this turn.
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoHandEffect.allFromYourGraveyard(
                CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD)));
    }
}
