package com.github.laxika.magicalvibes.cards.i;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "GTC", collectorNumber = "220")
public class ImmortalServitude extends Card {

    public ImmortalServitude() {
        // "Return each creature card with mana value X from your graveyard to the battlefield."
        // Not a choice and not targeted — every match comes back, so maxCount is unbounded.
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardManaValueEqualsXPredicate()))));
    }
}
