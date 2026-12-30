package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DOM", collectorNumber = "150")
public class WarcryPhoenix extends Card {

    public WarcryPhoenix() {
        addTrigger(new TriggerCondition(Triggers.youAttack(), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(3)),
                UnlessPaysEffect.youMayPay("{2}{R}", new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .enteringTappedAndAttacking()).withPrompt("Pay {2}{R} to return Warcry Phoenix from your graveyard to the battlefield tapped and attacking?"));
    }
}
