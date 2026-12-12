package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "34")
public class PerfectedTheory extends Card {

    public PerfectedTheory() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature has base power and toughness 1/1 until end of turn",
                        new SetBasePowerToughnessEffect(1, 1),
                        TargetFilters.creature()),
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature has base power and toughness 4/5 until end of turn",
                        new SetBasePowerToughnessEffect(4, 5),
                        TargetFilters.creature())
        )));
    }
}
