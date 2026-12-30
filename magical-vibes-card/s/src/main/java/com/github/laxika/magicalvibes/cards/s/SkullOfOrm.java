package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "8ED", collectorNumber = "313")
@CardRegistration(set = "DRK", collectorNumber = "109")
public class SkullOfOrm extends Card {

    public SkullOfOrm() {
        // {5}, {T}: Return target enchantment card from your graveyard to your hand.
        addActivatedAbility(new ActivatedAbility(
                true, "{5}",
                List.of(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.ENCHANTMENT))),
                "{5}, {T}: Return target enchantment card from your graveyard to your hand."
        ));
    }
}
