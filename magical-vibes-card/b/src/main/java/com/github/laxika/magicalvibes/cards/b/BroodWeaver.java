package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MID", collectorNumber = "173")
@CardRegistration(set = "DBL", collectorNumber = "173")
public class BroodWeaver extends Card {

    public BroodWeaver() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Spider", 1, 2, CardColor.GREEN, CardSubtype.SPIDER)
                        .withKeywords(Keyword.REACH));
    }
}
