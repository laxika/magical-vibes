package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "UDS", collectorNumber = "135")
public class Metalworker extends Card {

    public Metalworker() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardTypePredicate(CardType.ARTIFACT)),
                                Integer.MAX_VALUE, "artifact cards to reveal from your hand"),
                        RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                        new AwardManaEffect(ManaColor.COLORLESS, new Scaled(new AmountThisWay(StepKind.REVEAL), 2))
                ),
                "{T}: Reveal any number of artifact cards in your hand. Add {C}{C} for each card revealed this way."
        ));
    }
}
