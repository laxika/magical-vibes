package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TSP", collectorNumber = "47")
public class ZealotIlVec extends Card {

    public ZealotIlVec() {
        // Whenever this creature attacks and isn't blocked, you may have it deal 1 damage to
        // target creature. If you do, prevent all combat damage this creature would deal this turn.
        addTrigger(Triggers.attacksUnblocked(),
                new MayEffect(SequenceEffect.of(
                        DealDamageEffect.toTargetCreature(1),
                        PreventDamageEffect.dealtBy(Subjects.source()).combatOnly()),
                        "have it deal 1 damage to a target creature?"));
    }
}
