package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M21", collectorNumber = "179")
@CardRegistration(set = "M21", collectorNumber = "373")
@CardRegistration(set = "DRC", collectorNumber = "111")
@CardRegistration(set = "FDC", collectorNumber = "200")
public class ElderGargaroth extends Card {

    public ElderGargaroth() {
        ChooseOneEffect attackOrBlockEffect = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 3/3 green Beast creature token.",
                        CreateTokenEffect.creature("Beast", 3, 3, CardColor.GREEN, CardSubtype.BEAST)
                ),
                new ChooseOneEffect.ChooseOneOption("You gain 3 life.", new GainLifeEffect(3)),
                new ChooseOneEffect.ChooseOneOption("Draw a card.", new DrawCardEffect(1))
        ));

        addTrigger(Triggers.attacks(), new ChooseOneAtTriggerTimeEffect(attackOrBlockEffect));
        addTrigger(Triggers.blocks(), TriggerOptions.ONE_OR_MORE, attackOrBlockEffect);
    }
}
