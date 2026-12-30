package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MMQ", collectorNumber = "165")
public class StrongarmThug extends Card {

    public StrongarmThug() {
        // When this creature enters, you may return target Mercenary card from your graveyard to your hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardSubtypePredicate(CardSubtype.MERCENARY)), "Return the targeted Mercenary card to your hand?"));
    }
}
