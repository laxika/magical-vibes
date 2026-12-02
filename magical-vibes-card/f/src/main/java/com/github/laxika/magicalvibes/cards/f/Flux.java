package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "POR", collectorNumber = "55")
@CardRegistration(set = "WTH", collectorNumber = "39")
public class Flux extends Card {

    public Flux() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), Integer.MAX_VALUE,
                "cards to discard").eachChooses(Subjects.eachPlayer()));
        addSpellEffect(new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(DrawCardEffect.eachEvaluatedFor(AmountThisWay.discardedByYou(), Subjects.eachPlayer()));
        addSpellEffect(new DrawCardEffect(1));
    }
}
