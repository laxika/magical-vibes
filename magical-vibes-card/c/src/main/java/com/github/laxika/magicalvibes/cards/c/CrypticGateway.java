package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "306")
@CardRegistration(set = "DMR", collectorNumber = "218")
public class CrypticGateway extends Card {

    public CrypticGateway() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(2, new PermanentIsCreaturePredicate(), false, true),
                        new MayEffect(
                                PutCardsOntoBattlefieldEffect.fromYourHand(
                                        new CardAllOfPredicate(List.of(
                                                new CardTypePredicate(CardType.CREATURE),
                                                CardSharesCreatureTypeWithPermanentsPredicate.withEach(
                                                        Subjects.paidAsCost()))),
                                        "a creature card that shares a creature type with each creature tapped"),
                                "Put a creature card from your hand that shares a creature type with each creature tapped this way onto the battlefield?"
                        )
                ),
                "Tap two untapped creatures you control: You may put a creature card from your hand that shares a creature type with each creature tapped this way onto the battlefield."
        ));
    }
}
