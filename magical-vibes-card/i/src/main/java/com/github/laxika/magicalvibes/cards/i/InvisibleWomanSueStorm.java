package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSH", collectorNumber = "17")
public class InvisibleWomanSueStorm extends Card {

    public InvisibleWomanSueStorm() {
        addTrigger(Triggers.youPutPlusOneCountersOnAnotherHeroYouControl(),
                new MayEffect(
                        CreateTokenEffect.colorlessCreature("Wall", 0, 4, CardSubtype.WALL)
                                .withKeywords(Keyword.DEFENDER),
                        "Create a Wall token?"));
    }
}
