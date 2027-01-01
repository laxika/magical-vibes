package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BecomeMonarchEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LTC", collectorNumber = "64")
@CardRegistration(set = "LTC", collectorNumber = "471")
public class OathOfEorl extends Card {

    public OathOfEorl() {
        addTrigger(Triggers.chapter(1),
                CreateTokenEffect.creature("Human Soldier", 1, 1, CardColor.WHITE,
                        CardSubtype.HUMAN, CardSubtype.SOLDIER)
                        .withAmount(2));

        addTrigger(Triggers.chapter(2),
                CreateTokenEffect.creature("Human Knight", 2, 2, CardColor.RED, CardSubtype.HUMAN, CardSubtype.KNIGHT)
                        .withAmount(2).withKeywords(Keyword.TRAMPLE, Keyword.HASTE));

        target(new PermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.HUMAN), "Target must be a Human"), 0, 1)
                .addTrigger(Triggers.chapter(3),
                        new PutCountersEffect(CounterType.INDESTRUCTIBLE),
                        new BecomeMonarchEffect());
    }
}
