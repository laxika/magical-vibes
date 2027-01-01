package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "HBG", collectorNumber = "82")
public class AncientGoldDragon extends Card {

    public AncientGoldDragon() {
        CreateTokenEffect faerieDragon =
                CreateTokenEffect.creature("Faerie Dragon", 1, 1, CardColor.BLUE,
                        CardSubtype.FAERIE, CardSubtype.DRAGON)
                        .withAmount(new EventValue()).withKeywords(Keyword.FLYING);
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new RollD20Effect(faerieDragon, faerieDragon));
    }
}
