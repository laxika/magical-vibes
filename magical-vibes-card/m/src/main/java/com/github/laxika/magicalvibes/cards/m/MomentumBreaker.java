package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.ControllerSpeed;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "97")
public class MomentumBreaker extends Card {

    public MomentumBreaker() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SacrificePermanentsEffect(1, new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))),
                        Subjects.eachOpponent()),
                new DiscardEffect(1, Subjects.except(Subjects.eachOpponent(),
                        Subjects.playersThisWay(StepKind.SACRIFICE))));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(new SacrificeSelfCost(), new GainLifeEffect(new ControllerSpeed())),
                "{2}, Sacrifice this enchantment: You gain life equal to your speed."
        ));
    }
}
