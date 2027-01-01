package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOR", collectorNumber = "25")
@CardRegistration(set = "YECL", collectorNumber = "31")
public class StonybrookSchoolmaster extends Card {

    public StonybrookSchoolmaster() {
        // Whenever this creature becomes tapped, you may create a 1/1 blue Merfolk Wizard creature token.
        addTrigger(Triggers.becomesTapped(),
                new MayEffect(
                        CreateTokenEffect.creature("Merfolk Wizard", 1, 1, CardColor.BLUE,
                                CardSubtype.MERFOLK, CardSubtype.WIZARD),
                        "Create a 1/1 blue Merfolk Wizard creature token?"));
    }
}
