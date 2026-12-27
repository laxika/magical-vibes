package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "135")
@CardRegistration(set = "2X2", collectorNumber = "305")
public class DragonArch extends Card {

    public DragonArch() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(
                                new CardAllOfPredicate(List.of(
                                        new CardTypePredicate(CardType.CREATURE),
                                        new CardIsMulticoloredPredicate())),
                                "a multicolored creature card"),
                        "Put a multicolored creature card from your hand onto the battlefield?"
                )),
                "{2}, {T}: You may put a multicolored creature card from your hand onto the battlefield."
        ));
    }
}
