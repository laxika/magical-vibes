package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "RIX", collectorNumber = "126")
@CardRegistration(set = "GN2", collectorNumber = "46")
public class CrestedHerdcaller extends Card {

    public CrestedHerdcaller() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Dinosaur", 3, 3, CardColor.GREEN, CardSubtype.DINOSAUR)
                        .withKeywords(Keyword.TRAMPLE));
    }
}
