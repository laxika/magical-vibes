package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FDN", collectorNumber = "75")
public class VampireSoulcaller extends Card {

    public VampireSoulcaller() {
        // This creature can't block.
        addStaticEffect(new CantBlockEffect());

        // When this creature enters, return target creature card from your graveyard to your hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE)));
    }
}
