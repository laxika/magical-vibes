package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "125")
public class ChargeTheSanctum extends Card {

    public ChargeTheSanctum() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Creatures you control get +2/+0 until end of turn",
                        BoostEffect.creaturesYouControl(2, 0)),
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature gets +2/+0 and gains first strike until end of turn. Put a +1/+1 counter on it",
                        List.of(
                                BoostEffect.target(2, 0),
                                new GrantKeywordEffect(Keyword.FIRST_STRIKE, Subjects.target()),
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE)),
                        TargetFilters.creature())
        )));
    }
}
