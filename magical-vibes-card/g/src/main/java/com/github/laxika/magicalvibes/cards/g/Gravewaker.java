package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "M19", collectorNumber = "293")
@CardRegistration(set = "M20", collectorNumber = "323")
@CardRegistration(set = "GN3", collectorNumber = "53")
public class Gravewaker extends Card {

    public Gravewaker() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{B}{B}",
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                        CardType.CREATURE))
                        .enteringTapped()),
                "{5}{B}{B}: Return target creature card from your graveyard to the battlefield tapped."
        ));
    }
}
