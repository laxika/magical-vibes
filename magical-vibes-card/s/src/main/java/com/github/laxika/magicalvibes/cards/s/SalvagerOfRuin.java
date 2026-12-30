package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;

import java.util.List;

@CardRegistration(set = "M20", collectorNumber = "237")
public class SalvagerOfRuin extends Card {

    public SalvagerOfRuin() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        PutCardsIntoHandEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                                new CardIsPermanentPredicate(),
                                CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD))))),
                "Sacrifice this creature: Choose target permanent card in your graveyard that was put there from the battlefield this turn. Return it to your hand."
        ));
    }
}
