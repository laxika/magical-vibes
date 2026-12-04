package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EMN", collectorNumber = "117")
@CardRegistration(set = "SIR", collectorNumber = "141")
public class AssembledAlphas extends Card {

    public AssembledAlphas() {
        addSimultaneousTrigger(Triggers.blocks(),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 3),
                DealDamageEffect.toTargetCreature(3));

        addSimultaneousTrigger(Triggers.becomesBlocked(),
                TriggerOptions.EACH_BLOCKER,
                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 3),
                DealDamageEffect.toTargetCreature(3));
    }
}
