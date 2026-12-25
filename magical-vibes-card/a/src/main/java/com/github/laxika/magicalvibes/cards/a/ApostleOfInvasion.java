package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ONE", collectorNumber = "3")
public class ApostleOfInvasion extends Card {

    public ApostleOfInvasion() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.source())));
    }
}
