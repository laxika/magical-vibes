package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOI", collectorNumber = "157")
@CardRegistration(set = "SIR", collectorNumber = "155")
public class FlamebladeAngel extends Card {

    public FlamebladeAngel() {
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.OPPONENT_CONTROLS).to(Recipient.YOU_OR_YOUR_PERMANENT),
                new MayEffect(
                        DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 1),
                        "Have Flameblade Angel deal 1 damage to that source's controller?"));
    }
}
