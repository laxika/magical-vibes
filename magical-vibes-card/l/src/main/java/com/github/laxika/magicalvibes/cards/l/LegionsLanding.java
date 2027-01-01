package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.AdantoTheFirstFort;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "XLN", collectorNumber = "22")
public class LegionsLanding extends Card {

    public LegionsLanding() {
        setBackFaceCard(new AdantoTheFirstFort());

        // When Legion's Landing enters, create a 1/1 white Vampire creature token with lifelink.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.LIFELINK));

        // When you attack with three or more creatures, transform Legion's Landing.
        addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(3)),
                new TransformSelfEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "AdantoTheFirstFort";
    }
}
