package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "88")
public class MasterOfBarbs extends Card {

    public MasterOfBarbs() {
        // Whenever one or more opponents are dealt noncombat damage, creatures you control get +1/+0 until end of turn.
        addTrigger(Triggers.opponentDealtNoncombatDamage().onceEachEvent(), BoostEffect.creaturesYouControl(1, 0));
    }
}
