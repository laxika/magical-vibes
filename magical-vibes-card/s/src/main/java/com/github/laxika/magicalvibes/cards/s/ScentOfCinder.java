package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "UDS", collectorNumber = "96")
public class ScentOfCinder extends Card {

    public ScentOfCinder() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.RED)), Integer.MAX_VALUE,
                "red cards to reveal from your hand"));
        addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(DealDamageEffect.toAnyTarget(new AmountThisWay(StepKind.REVEAL)));
    }
}
