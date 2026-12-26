package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SOI", collectorNumber = "117")
public class HoundOfTheFarbogs extends Card {

    public HoundOfTheFarbogs() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new GrantKeywordEffect(Keyword.MENACE, Subjects.source())));
    }
}
