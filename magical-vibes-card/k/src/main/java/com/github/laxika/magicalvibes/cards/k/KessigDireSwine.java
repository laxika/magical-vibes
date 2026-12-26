package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SOI", collectorNumber = "214")
public class KessigDireSwine extends Card {

    public KessigDireSwine() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())));
    }
}
