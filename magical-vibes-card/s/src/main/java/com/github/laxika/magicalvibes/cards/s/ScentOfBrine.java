package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "UDS", collectorNumber = "45")
public class ScentOfBrine extends Card {

    public ScentOfBrine() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.BLUE)), Integer.MAX_VALUE,
                "blue cards to reveal from your hand"));
        addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(UnlessPaysEffect.counterUnlessPays(new AmountThisWay(StepKind.REVEAL)));
    }
}
