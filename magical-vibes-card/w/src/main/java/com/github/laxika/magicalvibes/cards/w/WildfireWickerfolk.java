package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "DSK", collectorNumber = "239")
public class WildfireWickerfolk extends Card {

    public WildfireWickerfolk() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(),
                new StaticBoostEffect(1, 1, Set.of(Keyword.TRAMPLE), Subjects.source())));
    }
}
