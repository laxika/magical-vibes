package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOC", collectorNumber = "9")
@CardRegistration(set = "MOC", collectorNumber = "95")
public class SaintTraftAndRemKarolus extends Card {

    public SaintTraftAndRemKarolus() {
        addTrigger(Triggers.becomesTapped(),
                SequenceEffect.of(
                        new ConditionalEffect(Conditions.nthResolutionThisTurn(1),
                                CreateTokenEffect.creature("Human", 1, 1, CardColor.RED, CardSubtype.HUMAN)),
                        new ConditionalEffect(Conditions.nthResolutionThisTurn(2),
                                CreateTokenEffect.creature("Spirit", 1, 1, CardColor.BLUE, CardSubtype.SPIRIT)
                                        .withKeywords(Keyword.FLYING)),
                        new ConditionalEffect(Conditions.nthResolutionThisTurn(3),
                                CreateTokenEffect.creature("Angel", 4, 4, CardColor.WHITE, CardSubtype.ANGEL)
                                        .withKeywords(Keyword.FLYING))));

        addTrigger(Triggers.youCastSpell().withFilter(new CardKeywordPredicate(Keyword.CONVOKE)),
                new UntapPermanentsEffect(Subjects.source()));
    }
}
