package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;

import java.util.Set;

@CardRegistration(set = "SOS", collectorNumber = "39")
public class BrushOff extends Card {

    public BrushOff() {
        // This spell costs {1}{U} less to cast if it targets an instant or sorcery spell.
        addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                TargetPredicates.spells(new StackEntryTypeInPredicate(
                        Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL))), 1)
                .alsoLessColored("{U}"));

        // Counter target spell.
        addSpellEffect(new CounterSpellEffect());
    }
}
