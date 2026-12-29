package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "146")
@CardRegistration(set = "DBL", collectorNumber = "146")
public class LightUpTheNight extends Card {

    public LightUpTheNight() {
        addSpellEffect(new ConditionalReplacementEffect(
                new TargetPermanentMatches(new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentIsPlaneswalkerPredicate()))),
                DealDamageEffect.toAnyTarget(new XValue()),
                DealDamageEffect.toAnyTarget(new Sum(new XValue(), new Fixed(1)))
        ));
        addCastingOption(new FlashbackCast("{3}{R}", List.of(
                new RemoveOneOrMoreCountersFromControlledPermanentsCost(
                        CounterType.LOYALTY, new PermanentIsPlaneswalkerPredicate())
        )));
    }
}
