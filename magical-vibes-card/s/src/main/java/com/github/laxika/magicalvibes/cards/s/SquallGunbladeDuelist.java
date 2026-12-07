package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.AttackersHavePowerOrToughnessEqualToSourceChosenNumber;
import com.github.laxika.magicalvibes.model.effect.ChooseNumberOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIC", collectorNumber = "453")
public class SquallGunbladeDuelist extends Card {

    public SquallGunbladeDuelist() {
        addStaticEffect(new ChooseNumberOnEnterEffect(0, 20));
        addTrigger(Triggers.playerAttacksOneOfYourOpponents(),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new AttackersHavePowerOrToughnessEqualToSourceChosenNumber()),
                DealDamageEffect.to(Subjects.defendingPlayer(), new SourcePower()));
    }
}
