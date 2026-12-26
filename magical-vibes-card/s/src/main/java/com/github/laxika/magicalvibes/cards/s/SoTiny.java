package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ELD", collectorNumber = "64")
public class SoTiny extends Card {

    public SoTiny() {
        target(TargetFilters.creature()).addStaticEffect(new AttachedBoostEffect(
                new FixedIfCondition(Conditions.cardsInGraveyardAtLeast(7), -6, -2),
                new Fixed(0), Subjects.attachedCreature(), true));
    }
}
