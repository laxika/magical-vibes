package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MMQ", collectorNumber = "267")
public class SaberAnts extends Card {

    public SaberAnts() {
        // Whenever this creature is dealt damage, you may create that many 1/1 green Insect
        // creature tokens.
        addTrigger(Triggers.dealtDamage(), new MayEffect(
                CreateTokenEffect.creature("Insect", 1, 1, CardColor.GREEN, CardSubtype.INSECT)
                        .withAmount(new EventValue()),
                "Create that many 1/1 green Insect creature tokens?"));
    }
}
