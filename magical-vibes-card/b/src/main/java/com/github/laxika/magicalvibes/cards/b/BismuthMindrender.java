package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M3C", collectorNumber = "51")
public class BismuthMindrender extends Card {

    public BismuthMindrender() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), SequenceEffect.of(
                ExileCardsFromTopUntilEffect.untilNonland(Subjects.triggeringPlayer()),
                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).payingLifeEqualToManaValue()));
    }
}
