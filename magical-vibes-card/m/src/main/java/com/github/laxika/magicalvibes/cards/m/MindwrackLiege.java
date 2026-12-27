package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EVE", collectorNumber = "104")
@CardRegistration(set = "2X2", collectorNumber = "255")
public class MindwrackLiege extends Card {

    public MindwrackLiege() {
        // Other blue creatures you control get +1/+1. (OWN_CREATURES scope excludes the source itself.)
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentColorInPredicate(Set.of(CardColor.BLUE))));

        // Other red creatures you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentColorInPredicate(Set.of(CardColor.RED))));

        // {U/R}{U/R}{U/R}{U/R}: You may put a blue or red creature card from your hand onto the battlefield.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{U/R}{U/R}{U/R}{U/R}",
                List.of(new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(
                                new CardAllOfPredicate(List.of(
                                        new CardTypePredicate(CardType.CREATURE),
                                        new CardAnyOfPredicate(List.of(
                                                new CardColorPredicate(CardColor.BLUE),
                                                new CardColorPredicate(CardColor.RED))))),
                                "a blue or red creature card"),
                        "Put a blue or red creature card from your hand onto the battlefield?"
                )),
                "{U/R}{U/R}{U/R}{U/R}: You may put a blue or red creature card from your hand onto the battlefield."
        ));
    }
}
