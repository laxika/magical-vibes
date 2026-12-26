package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "SOI", collectorNumber = "33")
public class ParanoidParishBlade extends Card {

    public ParanoidParishBlade() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(),
                new StaticBoostEffect(1, 0, Set.of(Keyword.FIRST_STRIKE), Subjects.source())));
    }
}
