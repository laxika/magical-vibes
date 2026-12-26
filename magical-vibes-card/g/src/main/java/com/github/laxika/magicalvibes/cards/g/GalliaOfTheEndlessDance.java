package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "THB", collectorNumber = "217")
@CardRegistration(set = "THB", collectorNumber = "338")
public class GalliaOfTheEndlessDance extends Card {

    public GalliaOfTheEndlessDance() {
        addStaticEffect(new StaticBoostEffect(1, 1, Set.of(Keyword.HASTE), Subjects.otherCreaturesYouControl(),
                new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.SATYR))));
        addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(3)),
                UnlessPaysEffect.youMayPay(new DiscardRandomCardCost(), new DrawCardEffect(2)));
    }
}
