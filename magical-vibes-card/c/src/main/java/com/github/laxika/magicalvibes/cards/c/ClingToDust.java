package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardWithConditionalBonusEffect;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "87")
public class ClingToDust extends Card {

    public ClingToDust() {
        addSpellEffect(ExileGraveyardCardWithConditionalBonusEffect.creatureCardGainsLifeElseDraw(3, 1));
        addCastingOption(new GraveyardCast(null, "{3}{B}",
                List.of(new ExileCardsFromGraveyardCost(5, null)),
                null, false, false, true));
    }
}
