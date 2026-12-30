package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "GRN", collectorNumber = "175")
@CardRegistration(set = "RVR", collectorNumber = "187")
@CardRegistration(set = "KHC", collectorNumber = "86")
public class GolgariFindbroker extends Card {

    public GolgariFindbroker() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardIsPermanentPredicate()));
    }
}
