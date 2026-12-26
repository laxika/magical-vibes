package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "SOI", collectorNumber = "36")
@CardRegistration(set = "SIR", collectorNumber = "41")
public class ReaperOfFlightMoonsilver extends Card {

    public ReaperOfFlightMoonsilver() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        SacrificePermanentCost.anotherCreature(),
                        BoostEffect.self(2, 1)
                ),
                "Sacrifice another creature: Reaper of Flight Moonsilver gets +2/+1 until end of turn."
        ).withActivationCondition(
                Conditions.delirium(),
                "Activate only if there are four or more card types among cards in your graveyard."
        ));
    }
}
