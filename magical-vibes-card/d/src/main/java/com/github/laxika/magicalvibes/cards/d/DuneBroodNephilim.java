package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "GPT", collectorNumber = "110")
public class DuneBroodNephilim extends Card {

    public DuneBroodNephilim() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CreateTokenEffect.colorlessCreature("Sand", 1, 1, CardSubtype.SAND)
                        .withAmount(new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER)));
    }
}
