package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ONS", collectorNumber = "136")
public class DeathMatch extends Card {

    public DeathMatch() {
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANY),
                MayEffect.byTriggeringPermanentControllerOfTheirChoice(
                        BoostEffect.target(-3, -3),
                        "Have target creature get -3/-3 until end of turn?"));
    }
}
