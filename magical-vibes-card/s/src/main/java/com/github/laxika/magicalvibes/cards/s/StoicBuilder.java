package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOI", collectorNumber = "231")
@CardRegistration(set = "MB1", collectorNumber = "231")
public class StoicBuilder extends Card {

    public StoicBuilder() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.LAND)), "Return the targeted land card to your hand?"));
    }
}
