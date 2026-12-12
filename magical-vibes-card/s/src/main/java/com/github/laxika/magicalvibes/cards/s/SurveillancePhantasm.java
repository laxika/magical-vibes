package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.ControllerScriedThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSurveiledThisTurn;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "42")
public class SurveillancePhantasm extends Card {

    public SurveillancePhantasm() {
        // As long as you've scried or surveilled this turn, this creature can attack as though it didn't have defender.
        addStaticEffect(new ConditionalEffect(
                new AnyOf(List.of(new ControllerScriedThisTurn(), new ControllerSurveiledThisTurn())),
                new CanAttackAsThoughNoDefenderEffect()));

        // {3}{U}: Surveil 1.
        addActivatedAbility(new ActivatedAbility(false, "{3}{U}",
                List.of(new SurveilEffect(1)), "{3}{U}: Surveil 1."));
    }
}
