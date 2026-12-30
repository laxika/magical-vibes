package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;

import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "243")
public class HolisticWisdom extends Card {

    public HolisticWisdom() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(
                        new ExileCardFromHandCost(null, null, 1, true),
                        new ConditionalEffect(
                                new TargetGraveyardCardMatches(new CardSharesCardTypeWithImprintedCardPredicate(),
                                        "a card that shares a card type with the exiled card"),
                                PutCardsIntoHandEffect.targetFromYourGraveyard(null))
                ),
                "{2}, Exile a card from your hand: Return target card from your graveyard to your hand if it shares a card type with the card exiled this way."
        ));
    }
}
