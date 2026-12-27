package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1875")
@CardRegistration(set = "MKC", collectorNumber = "202")
@CardRegistration(set = "ELD", collectorNumber = "326")
public class ChulaneTellerOfTales extends Card {

    public ChulaneTellerOfTales() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.CREATURE)),
                new DrawCardEffect(1),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(
                                new CardTypePredicate(CardType.LAND), "a land card"),
                        "Put a land card from your hand onto the battlefield?"));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(ReturnToHandEffect.target()),
                "{3}, {T}: Return target creature you control to its owner's hand.",
                TargetFilters.creatureYouControl()
        ));
    }
}
