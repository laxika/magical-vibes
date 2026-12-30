package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "284")
public class VineDryad extends Card {

    public VineDryad() {
        addCastingOption(new AlternateHandCast(List.of(
                new ExileCardFromHandCost(new CardColorPredicate(CardColor.GREEN), "green", 1))));
    }
}
