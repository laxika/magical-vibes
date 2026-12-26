package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChooseBlockersThisCombatEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Odric, Master Tactician — First strike. Whenever Odric and at least three other creatures attack,
 * you choose which creatures block this combat and how those creatures block.
 */
@CardRegistration(set = "M13", collectorNumber = "23")
@CardRegistration(set = "C20", collectorNumber = "96")
@CardRegistration(set = "CMM", collectorNumber = "46")
@CardRegistration(set = "CMM", collectorNumber = "468")
@CardRegistration(set = "MIC", collectorNumber = "90")
@CardRegistration(set = "E01", collectorNumber = "17")
public class OdricMasterTactician extends Card {

    public OdricMasterTactician() {
        // First strike is loaded from Scryfall keywords.
        // Odric + 3 others = 4 attackers total; Triggers.attacks() ensures Odric himself is attacking.
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(4)),
                new ChooseBlockersThisCombatEffect());
    }
}
