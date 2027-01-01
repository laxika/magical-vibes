package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ONS", collectorNumber = "250")
@CardRegistration(set = "A25", collectorNumber = "162")
@CardRegistration(set = "MKC", collectorNumber = "167")
public class BroodhatchNantuko extends Card {

    public BroodhatchNantuko() {
        addTrigger(Triggers.dealtDamage(), new MayEffect(
                CreateTokenEffect.creature("Insect", 1, 1, CardColor.GREEN, CardSubtype.INSECT)
                        .withAmount(new EventValue()),
                "Create that many 1/1 green Insect creature tokens?"));
        addMorph("{2}{G}");
    }
}
