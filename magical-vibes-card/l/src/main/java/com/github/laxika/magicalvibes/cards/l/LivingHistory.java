package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "121")
public class LivingHistory extends Card {

    public LivingHistory() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Spirit", 2, 2, List.of(CardColor.RED, CardColor.WHITE),
                        CardSubtype.SPIRIT));

        target(TargetFilters.attackingCreature()).addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.cardsLeftGraveyardThisTurnAtLeast(1)),
                BoostEffect.target(2, 0));
    }
}
