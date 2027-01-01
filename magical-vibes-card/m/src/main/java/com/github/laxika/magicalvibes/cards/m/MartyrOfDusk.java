package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "RIX", collectorNumber = "14")
@CardRegistration(set = "LCC", collectorNumber = "132")
public class MartyrOfDusk extends Card {

    public MartyrOfDusk() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.LIFELINK));
    }
}
