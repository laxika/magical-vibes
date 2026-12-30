package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "216")
@CardRegistration(set = "ME1", collectorNumber = "141")
public class AdunOakenshield extends Card {

    public AdunOakenshield() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{B}{R}{G}",
                List.of(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))),
                "{B}{R}{G}, {T}: Return target creature card from your graveyard to your hand."
        ));
    }
}
