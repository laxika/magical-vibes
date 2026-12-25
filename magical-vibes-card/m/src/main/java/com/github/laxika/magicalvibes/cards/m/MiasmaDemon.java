package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.StepKind;

@CardRegistration(set = "DSK", collectorNumber = "109")
public class MiasmaDemon extends Card {

    public MiasmaDemon() {
        BoostEffect debuff = BoostEffect.target(-2, -2);
        targetUpTo(new EventValue(), TargetFilters.creature(), 100).bindEffect(debuff);
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(SequenceEffect.of(
                        new DiscardAnyNumberEffect(),
                        new ConditionalEffect(new HappenedThisWay(StepKind.DISCARD),
                                QueueReflexiveAbilityEffect.withEventValue(debuff,
                                        new AmountThisWay(StepKind.DISCARD)))),
                "Discard any number of cards?"));
    }
}
