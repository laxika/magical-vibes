package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SOI", collectorNumber = "179")
@CardRegistration(set = "SIR", collectorNumber = "175")
public class ScourgeWolf extends Card {

    public ScourgeWolf() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.source())));
    }
}
