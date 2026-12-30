package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "TMP", collectorNumber = "81")
public class RootwaterDiver extends Card {

    public RootwaterDiver() {
        // {T}, Sacrifice this creature: Return target artifact card from your graveyard to your hand.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.ARTIFACT))),
                "{T}, Sacrifice this creature: Return target artifact card from your graveyard to your hand."
        ));
    }
}
