package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FUT", collectorNumber = "64")
@CardRegistration(set = "TSR", collectorNumber = "105")
public class CutthroatIlDal extends Card {

    public CutthroatIlDal() {
        addStaticEffect(new ConditionalEffect(
                Conditions.noCardsInHand(), new GrantKeywordEffect(Keyword.SHADOW, Subjects.source())));
    }
}
