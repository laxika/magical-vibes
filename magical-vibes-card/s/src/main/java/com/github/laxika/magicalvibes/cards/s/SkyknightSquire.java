package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FDN", collectorNumber = "23")
@CardRegistration(set = "FDN", collectorNumber = "301")
@CardRegistration(set = "FDN", collectorNumber = "370")
@CardRegistration(set = "FDN", collectorNumber = "448")
public class SkyknightSquire extends Card {

    public SkyknightSquire() {
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));

        Condition threePlusOnePlusOneCounters =
                Conditions.countersOnSourceAtLeast(3, CounterType.PLUS_ONE_PLUS_ONE);
        ConditionalEffect isKnight = new ConditionalEffect(
                threePlusOnePlusOneCounters,
                new GrantSubtypeEffect(CardSubtype.KNIGHT, Subjects.source()));
        addStaticEffect(isKnight);
        addStaticEffect(new ConditionalEffect(
                threePlusOnePlusOneCounters,
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source()).partOfSameAbilityAs(isKnight)));
    }
}
