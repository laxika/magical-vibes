package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "STH", collectorNumber = "27")
public class Contempt extends Card {

    public Contempt() {
        // The attack trigger is the Aura's own ability, so the Aura is its source and its controller is the
        // Aura's controller even when the enchanted creature is an opponent's.
        setAttackTriggerOwnedByAura(true);

        target(TargetFilters.creature());
        addTrigger(Triggers.attacks(), RegisterDelayedStepTriggerEffect.aboutAtNext(Triggers.endOfCombat(),
                Subjects.triggering(), new ReturnToHandEffect(Subjects.allOf(Subjects.triggering(), Subjects.source()))));
    }
}
