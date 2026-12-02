package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "5ED", collectorNumber = "105")
@CardRegistration(set = "4ED", collectorNumber = "87")
@CardRegistration(set = "DRK", collectorNumber = "33")
public class MindBomb extends Card {

    public MindBomb() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 3,
                "cards to discard").eachChooses(Subjects.eachPlayer()));
        addSpellEffect(new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(DealDamageEffect.eachEvaluatedFor(
                new Sum(new Fixed(3), new Scaled(AmountThisWay.discardedByYou(), -1)), Subjects.eachPlayer()));
    }
}
