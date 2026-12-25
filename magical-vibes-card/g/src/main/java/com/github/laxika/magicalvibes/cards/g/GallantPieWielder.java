package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WOE", collectorNumber = "15")
public class GallantPieWielder extends Card {

    public GallantPieWielder() {
        addStaticEffect(new ConditionalEffect(
                Conditions.permanentsEnteredThisTurnAtLeast(2,
                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.source())));
    }
}
