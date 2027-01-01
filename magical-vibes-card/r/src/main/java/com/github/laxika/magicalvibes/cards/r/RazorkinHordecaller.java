package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DSK", collectorNumber = "152")
public class RazorkinHordecaller extends Card {

    public RazorkinHordecaller() {
        addTrigger(Triggers.youAttack(),
                CreateTokenEffect.creature("Gremlin", 1, 1, CardColor.RED, CardSubtype.GREMLIN));
    }
}
