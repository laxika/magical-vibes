package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "167")
@CardRegistration(set = "TSB", collectorNumber = "53")
public class Undertaker extends Card {

    public Undertaker() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{B}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))),
                "{B}, {T}, Discard a card: Return target creature card from your graveyard to your hand."
        ));
    }
}
