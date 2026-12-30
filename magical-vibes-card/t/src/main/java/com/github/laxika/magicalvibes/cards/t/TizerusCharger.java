package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.condition.SourceWasCastWithEscape;
import com.github.laxika.magicalvibes.model.effect.ChooseCounterTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "MH2", collectorNumber = "101")
public class TizerusCharger extends Card {

    public TizerusCharger() {
        addStaticEffect(new ConditionalEffect(
                new SourceWasCastWithEscape(),
                new ChooseCounterTypeOnEnterEffect(CounterType.PLUS_ONE_PLUS_ONE, CounterType.FLYING)));
        addCastingOption(new GraveyardCast(null, "{4}{B}", List.of(
                new ExileCardsFromGraveyardCost(5, null)), null, false, false, true));
    }
}
