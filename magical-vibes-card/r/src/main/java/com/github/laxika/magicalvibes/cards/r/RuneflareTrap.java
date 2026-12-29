package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ZEN", collectorNumber = "146")
public class RuneflareTrap extends Card {

    public RuneflareTrap() {
        addCastingOption(new AlternateHandCast(
                "{R}",
                Conditions.anOpponent(Conditions.cardsDrawnThisTurnAtLeast(3)),
                false
        ));
        addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), new CardsInHand(CountScope.TARGET_PLAYER)));
    }
}
