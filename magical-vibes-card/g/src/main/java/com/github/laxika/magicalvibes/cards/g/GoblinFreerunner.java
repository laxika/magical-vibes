package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;

@CardRegistration(set = "OGW", collectorNumber = "111")
public class GoblinFreerunner extends Card {

    public GoblinFreerunner() {
        addCastingOption(new AlternateHandCast(
                "{1}{R}",
                Conditions.castAnotherSpellThisTurn(), false));
    }
}
