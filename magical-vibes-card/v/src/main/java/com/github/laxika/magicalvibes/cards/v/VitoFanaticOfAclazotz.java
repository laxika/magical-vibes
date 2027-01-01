package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "243")
@CardRegistration(set = "LCI", collectorNumber = "311")
public class VitoFanaticOfAclazotz extends Card {

    public VitoFanaticOfAclazotz() {
        addTrigger(Triggers.sacrificed(
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()),
                        ObjectRelation.ANOTHER_YOU_CONTROL),
                new SequenceEffect(List.of(
                                new ConditionalEffect(Conditions.nthResolutionThisTurn(1),
                                        new GainLifeEffect(2)),
                                new ConditionalEffect(Conditions.nthResolutionThisTurn(2),
                                        new LoseLifeEffect(2, Subjects.eachOpponent())),
                                new ConditionalEffect(Conditions.nthResolutionThisTurn(3),
                                        CreateTokenEffect.creature("Vampire Demon", 4, 3, List.of(CardColor.WHITE, CardColor.BLACK),
                                                CardSubtype.VAMPIRE, CardSubtype.DEMON)
                                                .withKeywords(Keyword.FLYING))
                        )));
    }
}
