package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;

import java.util.List;

@CardRegistration(set = "SOI", collectorNumber = "136")
public class StallionOfAshmouth extends Card {

    public StallionOfAshmouth() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B}",
                List.of(BoostEffect.self(1, 1)),
                "{1}{B}: This creature gets +1/+1 until end of turn."
        ).withActivationCondition(
                Conditions.delirium(),
                "Activate only if there are four or more card types among cards in your graveyard."
        ));
    }
}
