package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "FRA", collectorNumber = "114")
public class SomethingWorthSaving extends Card {

    public SomethingWorthSaving() {
        // Mill four cards. You may put a permanent card from among them into your hand. You gain 1 life.
        addSpellEffect(SequenceEffect.of(
                new MillEffect(4, Subjects.you()),
                ChooseCardEffect.upTo(
                        Subjects.cardsThisWay(StepKind.MILL, new CardIsPermanentPredicate()), 1,
                        "a permanent card milled this way"),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new GainLifeEffect(1)));
    }
}
