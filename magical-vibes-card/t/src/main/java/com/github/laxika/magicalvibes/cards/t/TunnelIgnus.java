package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOM", collectorNumber = "105")
public class TunnelIgnus extends Card {

    public TunnelIgnus() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.OPPONENT_CONTROLS),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.targetPlayer(
                        Conditions.permanentsEnteredThisTurnAtLeast(2, new CardTypePredicate(CardType.LAND)))),
                DealDamageEffect.to(Subjects.targetPlayer(), 3));
    }
}
