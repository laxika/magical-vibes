package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BOK", collectorNumber = "73")
public class MarkOfTheOni extends Card {

    public MarkOfTheOni() {
        // Enchant creature. You control enchanted creature.
        target(TargetFilters.creature())
                .addStaticEffect(new ControlEnchantedCreatureEffect());

        // At the beginning of the end step, if you control no Demons, sacrifice this Aura.
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.controlsAtMost(0, new PermanentHasSubtypePredicate(CardSubtype.DEMON))),
                new SacrificeSelfEffect());
    }
}
