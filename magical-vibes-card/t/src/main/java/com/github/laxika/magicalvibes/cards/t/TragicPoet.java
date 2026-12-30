package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "DOM", collectorNumber = "37")
@CardRegistration(set = "ULG", collectorNumber = "24")
public class TragicPoet extends Card {

    public TragicPoet() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new SacrificeSelfCost(), PutCardsIntoHandEffect.targetFromYourGraveyard(
                        new CardTypePredicate(CardType.ENCHANTMENT))),
                "{T}, Sacrifice Tragic Poet: Return target enchantment card from your graveyard to your hand."
        ));
    }
}
