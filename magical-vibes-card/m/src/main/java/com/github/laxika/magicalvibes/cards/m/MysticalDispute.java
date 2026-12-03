package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;

import java.util.Set;

@CardRegistration(set = "ELD", collectorNumber = "58")
@CardRegistration(set = "MB2", collectorNumber = "31")
public class MysticalDispute extends Card {

    public MysticalDispute() {
        addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                TargetPredicates.spells(new StackEntryColorInPredicate(Set.of(CardColor.BLUE))), 2));
        addSpellEffect(UnlessPaysEffect.counterUnlessPays(3));
    }
}
