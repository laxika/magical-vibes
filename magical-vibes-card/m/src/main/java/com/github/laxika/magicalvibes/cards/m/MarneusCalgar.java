package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "40K", collectorNumber = "8")
@CardRegistration(set = "40K", collectorNumber = "175")
public class MarneusCalgar extends Card {

    public MarneusCalgar() {
        addTrigger(new TriggerCondition(Triggers.enters(Triggers.TOKEN, ObjectRelation.YOU_CONTROL)),
                TriggerOptions.ONE_OR_MORE, new DrawCardEffect());

        addActivatedAbility(new ActivatedAbility(
                false,
                "{6}",
                List.of(CreateTokenEffect.creature("Astartes Warrior", 2, 2, CardColor.WHITE,
                        CardSubtype.ASTARTES, CardSubtype.WARRIOR)
                        .withAmount(2).withKeywords(Keyword.VIGILANCE)),
                "{6}: Create two 2/2 white Astartes Warrior creature tokens with vigilance."
        ));
    }
}
