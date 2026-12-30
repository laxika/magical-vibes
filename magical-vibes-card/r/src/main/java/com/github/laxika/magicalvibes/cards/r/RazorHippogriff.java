package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.TargetCardsManaValueSum;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOM", collectorNumber = "17")
@CardRegistration(set = "C13", collectorNumber = "19")
public class RazorHippogriff extends Card {

    public RazorHippogriff() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.ARTIFACT)),
                new GainLifeEffect(new TargetCardsManaValueSum()));
    }
}
