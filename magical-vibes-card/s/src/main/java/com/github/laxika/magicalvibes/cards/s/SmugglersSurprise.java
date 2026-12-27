package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "OTJ", collectorNumber = "180")
public class SmugglersSurprise extends Card {

    public SmugglersSurprise() {
        addCastingCost(new SpreeAdditionalManaCost(List.of("{2}", "{4}{G}", "{1}")));
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Mill four cards. You may put up to two creature and/or land cards from among the milled cards into your hand",
                        SequenceEffect.of(
                                new MillEffect(4, Subjects.you()),
                                ChooseCardEffect.upTo(
                                        Subjects.cardsThisWay(StepKind.MILL, new CardAnyOfPredicate(List.of(
                                                        new CardTypePredicate(CardType.CREATURE),
                                                new CardTypePredicate(CardType.LAND)))), 2,
                                        "creature and/or land cards milled this way"),
                                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))),
                new ChooseOneEffect.ChooseOneOption(
                        "You may put up to two creature cards from your hand onto the battlefield",
                        PutCardsOntoBattlefieldEffect.upToFromYourHand(
                                new Fixed(2), new CardTypePredicate(CardType.CREATURE), "a creature card")),
                new ChooseOneEffect.ChooseOneOption(
                        "Creatures you control with power 4 or greater gain hexproof and indestructible until end of turn",
                        new GrantKeywordEffect(
                                Set.of(Keyword.HEXPROOF, Keyword.INDESTRUCTIBLE),
                                Subjects.otherCreaturesYouControl(),
                                new PermanentPowerAtLeastPredicate(4))
                )
        )));
    }
}
