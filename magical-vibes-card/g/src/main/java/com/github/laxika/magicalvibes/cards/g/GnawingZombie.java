package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "M14", collectorNumber = "99")
@CardRegistration(set = "MM3", collectorNumber = "71")
public class GnawingZombie extends Card {

    public GnawingZombie() {
        // {1}{B}, Sacrifice a creature: Target player loses 1 life and you gain 1 life.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B}",
                List.of(
                        SacrificePermanentCost.creature(),
                        new LoseLifeEffect(1, Subjects.targetPlayer()),
                        new GainLifeEffect(1)
                ),
                "{1}{B}, Sacrifice a creature: Target player loses 1 life and you gain 1 life."
        ));
    }
}
