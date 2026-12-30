package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "31")
public class StalwartValkyrie extends Card {

    public StalwartValkyrie() {
        addCastingOption(new AlternateHandCast("{1}{W}", List.of(
                ExileCardsFromGraveyardCost.one(CardType.CREATURE)
        )));
    }
}
