package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "50")
public class GlimpseOfFreedom extends Card {

    public GlimpseOfFreedom() {
        addSpellEffect(new DrawCardEffect(1));
        addCastingOption(new GraveyardCast(null, "{2}{U}",
                List.of(new ExileCardsFromGraveyardCost(5, null)),
                null, false, false, true));
    }
}
