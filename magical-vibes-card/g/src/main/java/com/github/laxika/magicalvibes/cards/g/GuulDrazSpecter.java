package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ZEN", collectorNumber = "92")
public class GuulDrazSpecter extends Card {

    public GuulDrazSpecter() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.noCardsInHand()), new StaticBoostEffect(3, 3, Subjects.source())));
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new DiscardEffect(1, Subjects.targetPlayer(), false));
    }
}
