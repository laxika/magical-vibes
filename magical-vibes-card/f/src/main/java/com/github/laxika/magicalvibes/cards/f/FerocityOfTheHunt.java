package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ReturnEnchantedCreatureToBattlefieldOnDeathEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "134")
public class FerocityOfTheHunt extends Card {

    public FerocityOfTheHunt() {
        // Enchant creature
        target(TargetFilters.creature());

        // Enchanted creature gets +1/+0 and has deathtouch.
        addStaticEffect(new StaticBoostEffect(1, 0, Set.of(Keyword.DEATHTOUCH), Subjects.attachedCreature()));

        // When enchanted creature dies, return that card to the battlefield tapped under its owner's control.
        addTrigger(Triggers.dies(ObjectRelation.ENCHANTED),
                new ReturnEnchantedCreatureToBattlefieldOnDeathEffect(false, true));
    }
}
