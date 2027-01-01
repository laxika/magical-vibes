package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MH2", collectorNumber = "165")
public class HerdBaloth extends Card {

    public HerdBaloth() {
        // Whenever one or more +1/+1 counters are put on this creature, you may create a 4/4 green
        // Beast creature token.
        addTrigger(Triggers.plusOneCountersPutOnThis(),
                new MayEffect(
                        CreateTokenEffect.creature("Beast", 4, 4, CardColor.GREEN, CardSubtype.BEAST),
                        "Create a 4/4 green Beast creature token?"));
    }
}
