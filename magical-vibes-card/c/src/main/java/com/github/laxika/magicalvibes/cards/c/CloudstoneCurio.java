package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "257")
@CardRegistration(set = "MPS", collectorNumber = "10")
@CardRegistration(set = "RVR", collectorNumber = "255")
@CardRegistration(set = "LTC", collectorNumber = "349")
@CardRegistration(set = "LTC", collectorNumber = "379")
public class CloudstoneCurio extends Card {

    public CloudstoneCurio() {
        // Whenever a nonartifact permanent you control enters, you may return another permanent you control that
        // shares a permanent type with it to its owner's hand.
        addTrigger(Triggers.enters(
                        new PermanentNotPredicate(new PermanentIsArtifactPredicate()),
                        ObjectRelation.YOU_CONTROL),
                new MayEffect(SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(),
                                        new PermanentAllOfPredicate(List.of(
                                                new PermanentNotPredicate(new PermanentIsTriggeringPermanentPredicate()),
                                                PermanentSharesCardTypeWithTriggeringPermanentPredicate.permanentType()))),
                                "another permanent you control that shares a permanent type with it"),
                        new ReturnToHandEffect(Subjects.thisWay(StepKind.CHOOSE))),
                        "Return another permanent you control that shares a permanent type with it to its owner's hand?"));
    }
}
