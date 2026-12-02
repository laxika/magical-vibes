package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "MH2", collectorNumber = "107")
public class VerminGorger extends Card {

    public VerminGorger() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.anotherCreature(),
                        new LoseLifeEffect(2, Subjects.eachOpponent()),
                        new GainLifeEffect(2)
                ),
                "{T}, Sacrifice another creature: Each opponent loses 2 life and you gain 2 life."
        ));
    }
}
