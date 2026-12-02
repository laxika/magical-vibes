package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "UDS", collectorNumber = "120")
public class ScentOfIvy extends Card {

    public ScentOfIvy() {
        target(TargetFilters.creature())
                .addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.GREEN)),
                        Integer.MAX_VALUE, "green cards to reveal from your hand"))
                .addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)))
                .addSpellEffect(BoostEffect.target(
                        new AmountThisWay(StepKind.REVEAL), new AmountThisWay(StepKind.REVEAL)));
    }
}
