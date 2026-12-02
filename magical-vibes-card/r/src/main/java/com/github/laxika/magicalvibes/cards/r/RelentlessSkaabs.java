package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

@CardRegistration(set = "DKA", collectorNumber = "45")
@CardRegistration(set = "DDQ", collectorNumber = "46")
public class RelentlessSkaabs extends Card {

    public RelentlessSkaabs() {
        addCastingCost(ExileCardsFromGraveyardCost.one(CardType.CREATURE));
    }
}
