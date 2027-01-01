package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "XLN", collectorNumber = "25")
@CardRegistration(set = "MB1", collectorNumber = "194")
public class PaladinOfTheBloodstained extends Card {

    public PaladinOfTheBloodstained() {
        // When Paladin of the Bloodstained enters, create a 1/1 white Vampire creature token with lifelink.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.LIFELINK));
    }
}
