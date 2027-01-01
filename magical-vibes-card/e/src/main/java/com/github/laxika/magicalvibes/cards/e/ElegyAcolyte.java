package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.VoidCondition;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "EOE", collectorNumber = "97")
public class ElegyAcolyte extends Card {

    public ElegyAcolyte() {
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer(),
                SequenceEffect.of(new DrawCardEffect(1), new LoseLifeEffect(1)));

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new VoidCondition()),
                CreateTokenEffect.colorlessCreature("Robot", 2, 2, CardSubtype.ROBOT).withTypes(CardType.ARTIFACT));
    }
}
