package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "UDS", collectorNumber = "10")
public class JasmineSeer extends Card {

    public JasmineSeer() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{W}",
                List.of(
                        ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardColorPredicate(CardColor.WHITE)), Integer.MAX_VALUE,
                                "white cards to reveal from your hand"),
                        RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                        new GainLifeEffect(new Scaled(new AmountThisWay(StepKind.REVEAL), 2))),
                "{2}{W}, {T}: Reveal any number of white cards in your hand. You gain 2 life for each card revealed this way."
        ));
    }
}
