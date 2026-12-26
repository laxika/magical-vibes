package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "TDM", collectorNumber = "27")
public class StormbeaconBlade extends Card {

    public StormbeaconBlade() {
        addStaticEffect(new StaticBoostEffect(3, 0, Subjects.attachedCreature()));
        // "Draw a card if you control three or more attacking creatures" is the effect's "if", checked as it resolves.
        addTrigger(Triggers.attacks(),
                new ConditionalEffect(Conditions.controlsAtLeast(3, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentIsAttackingPredicate()))),
                        new DrawCardEffect()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
