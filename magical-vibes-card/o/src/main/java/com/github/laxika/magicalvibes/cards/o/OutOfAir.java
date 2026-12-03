package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;

import java.util.Set;

@CardRegistration(set = "LCI", collectorNumber = "69")
public class OutOfAir extends Card {

    public OutOfAir() {
        addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                TargetPredicates.spells(new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL))), 2));
        addSpellEffect(new CounterSpellEffect());
    }
}
