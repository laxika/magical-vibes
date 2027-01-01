package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LCI", collectorNumber = "34")
@CardRegistration(set = "LCI", collectorNumber = "356")
public class SanguineEvangelist extends Card {

    public SanguineEvangelist() {
        CreateTokenEffect bat = CreateTokenEffect.creature("Bat", 1, 1, CardColor.BLACK, CardSubtype.BAT)
                .withKeywords(Keyword.FLYING);
        addTrigger(Triggers.enters(ObjectRelation.THIS), bat);
        addTrigger(Triggers.dies(ObjectRelation.THIS), bat);
    }
}
