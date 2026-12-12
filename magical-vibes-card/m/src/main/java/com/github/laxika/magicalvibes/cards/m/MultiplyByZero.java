package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

@CardRegistration(set = "FRA", collectorNumber = "58")
public class MultiplyByZero extends Card {

    public MultiplyByZero() {
        // Target creature has base power and toughness 0/0 until end of turn.
        addSpellEffect(new SetBasePowerToughnessEffect(0, 0));
    }
}
