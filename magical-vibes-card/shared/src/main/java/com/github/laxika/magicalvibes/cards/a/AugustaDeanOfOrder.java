package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanBecomeTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class AugustaDeanOfOrder extends Card {

    public AugustaDeanOfOrder() {
        PermanentIsCreaturePredicate creature = new PermanentIsCreaturePredicate();
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.otherTappedCreaturesYouControl()));
        addStaticEffect(new StaticBoostEffect(0, 1, Subjects.otherUntappedCreaturesYouControl()));
        addTrigger(Triggers.youAttack(), SequenceEffect.of(
                new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(), creature)),
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(
                        List.of(creature, new PermanentCanBecomeTappedPredicate()))),
                        "any number of untapped creatures you control to tap"),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
