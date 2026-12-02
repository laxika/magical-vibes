package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "103")
public class LampadOfDeathsVigil extends Card {

    public LampadOfDeathsVigil() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        SacrificePermanentCost.creature(),
                        new LoseLifeEffect(1, Subjects.eachOpponent()),
                        new GainLifeEffect(1)
                ),
                "{1}, Sacrifice a creature: Each opponent loses 1 life and you gain 1 life."
        ));
    }
}
