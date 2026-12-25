package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.HasAttacker;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZNR", collectorNumber = "236")
public class SoaringThoughtThief extends Card {

    public SoaringThoughtThief() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(8)),
                new StaticBoostEffect(1, 0, Subjects.creaturesYouControl(),
                        new PermanentHasSubtypePredicate(CardSubtype.ROGUE))));
        addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withEventCondition(
                        new HasAttacker(new PermanentHasSubtypePredicate(CardSubtype.ROGUE))),
                new MillEffect(2, Subjects.eachOpponent()));
    }
}
