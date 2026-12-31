package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ManifestDreadEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSC", collectorNumber = "8")
public class ZimoneMysteryUnraveler extends Card {

    public ZimoneMysteryUnraveler() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL), new ConditionalEffect(
                Conditions.nthResolutionThisTurn(1), ManifestDreadEffect.forController()),
                new ConditionalEffect(
                new NotCondition(Conditions.nthResolutionThisTurn(1)),
                new MayEffect(SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), new PermanentIsFaceDownPredicate()),
                                "a face-down permanent you control"),
                        new TurnSourceFaceUpEffect(Subjects.thisWay(StepKind.CHOOSE))),
                        "Turn a permanent you control face up?")));
    }
}
