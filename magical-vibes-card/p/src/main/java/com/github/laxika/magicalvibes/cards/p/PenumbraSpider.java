package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TSP", collectorNumber = "210")
@CardRegistration(set = "MMA", collectorNumber = "157")
@CardRegistration(set = "PC2", collectorNumber = "73")
@CardRegistration(set = "MM3", collectorNumber = "131")
@CardRegistration(set = "PCA", collectorNumber = "73")
@CardRegistration(set = "TSR", collectorNumber = "223")
@CardRegistration(set = "CMD", collectorNumber = "167")
public class PenumbraSpider extends Card {

    public PenumbraSpider() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Spider", 2, 4, CardColor.BLACK, CardSubtype.SPIDER)
                        .withKeywords(Keyword.REACH));
    }
}
