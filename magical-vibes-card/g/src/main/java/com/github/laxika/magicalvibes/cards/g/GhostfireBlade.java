package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ReduceActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;

@CardRegistration(set = "KTK", collectorNumber = "220")
public class GhostfireBlade extends Card {

    public GhostfireBlade() {
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{3}", new ReduceActivationCostEffect(
                new FixedIfCondition(new TargetPermanentMatches(new PermanentIsColorlessPredicate()), 2, 0))));
    }
}
