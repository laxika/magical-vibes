package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AFR", collectorNumber = "98")
@CardRegistration(set = "HBG", collectorNumber = "152")
public class Drider extends Card {

    public Drider() {
        // Whenever this creature deals combat damage to a player, create a 2/1 black Spider
        // creature token with reach and menace.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CreateTokenEffect.creature("Spider", 2, 1, CardColor.BLACK, CardSubtype.SPIDER)
                        .withKeywords(Keyword.REACH, Keyword.MENACE));
    }
}
