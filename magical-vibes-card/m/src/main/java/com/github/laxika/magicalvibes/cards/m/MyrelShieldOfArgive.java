package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastOrActivateDuringYourTurnEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BRO", collectorNumber = "18")
@CardRegistration(set = "SLC", collectorNumber = "13")
@CardRegistration(set = "SLC", collectorNumber = "40")
public class MyrelShieldOfArgive extends Card {

    public MyrelShieldOfArgive() {
        addStaticEffect(new OpponentsCantCastOrActivateDuringYourTurnEffect());
        addTrigger(Triggers.attacks(), CreateTokenEffect.colorlessCreature("Soldier", 1, 1, CardSubtype.SOLDIER)
                .withAmount(new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.SOLDIER), CountScope.CONTROLLER))
                .withTypes(CardType.ARTIFACT));
    }
}
