package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.ManaOfColorSpentToCast;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "BRO", collectorNumber = "229")
public class BladecoilSerpent extends Card {

    public BladecoilSerpent() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new DrawCardEffect(new Divided(new ManaOfColorSpentToCast(ManaColor.BLUE), 2)));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new DiscardEffect(new Divided(new ManaOfColorSpentToCast(ManaColor.BLACK), 2),
                        Subjects.eachOpponent()));
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                BoostEffect.self(new Divided(new ManaOfColorSpentToCast(ManaColor.RED), 2), new Fixed(0)),
                new ConditionalEffect(Conditions.spentToCastAtLeast(2, ManaColor.RED),
                        new GrantKeywordEffect(Set.of(Keyword.TRAMPLE, Keyword.HASTE), Subjects.source()))));
    }
}
