package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.Equipped;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "146")
@CardRegistration(set = "SLX", collectorNumber = "20")
public class EnkiraHostileScavenger extends Card {

    public EnkiraHostileScavenger() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Walker", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE).withAmount(2));
        addStaticEffect(new ConditionalEffect(new Equipped(),
                new MustBeBlockedIfAbleEffect()));
        addTrigger(Triggers.attacks(), TriggerOptions.DEFAULT.withEventCondition(
                Conditions.attackedWithAtLeast(2, new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE))),
                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.source()));
    }
}
