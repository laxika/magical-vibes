package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "GRN", collectorNumber = "15")
public class HuntedWitness extends Card {

    public HuntedWitness() {
        // When this creature dies, create a 1/1 white Soldier creature token with lifelink.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER)
                        .withKeywords(Keyword.LIFELINK));
    }
}
