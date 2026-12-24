package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "THS", collectorNumber = "68")
public class ThassasEmissary extends Card {

    public ThassasEmissary() {
        addCastingOption(new BestowCast("{5}{U}"));

        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(3, 3, Subjects.attachedCreature()))
                .addTrigger(List.of(Triggers.dealsCombatDamageToPlayer(),
                        Triggers.enchantedCreatureDealsCombatDamageToPlayer()), new DrawCardEffect(1));
    }
}
