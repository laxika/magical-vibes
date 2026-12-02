package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "UDS", collectorNumber = "17")
public class ScentOfJasmine extends Card {

    public ScentOfJasmine() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.WHITE)), Integer.MAX_VALUE,
                "white cards to reveal from your hand"));
        addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new GainLifeEffect(new Scaled(
                new AmountThisWay(StepKind.REVEAL),
                2
        )));
    }
}
