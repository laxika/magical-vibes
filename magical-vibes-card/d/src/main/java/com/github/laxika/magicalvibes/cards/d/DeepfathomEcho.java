package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExploreEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "228")
@CardRegistration(set = "LCI", collectorNumber = "385")
public class DeepfathomEcho extends Card {

    public DeepfathomEcho() {
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), SequenceEffect.of(
                new ExploreEffect(),
                new MayEffect(SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.except(Subjects.controlledBy(Subjects.you(),
                                new PermanentIsCreaturePredicate()), Subjects.source()),
                                "another creature you control to copy"),
                        BecomeCopyOfSubjectEffect.of(Subjects.thisWay(StepKind.CHOOSE)).untilEndOfTurn()),
                        "Have Deepfathom Echo become a copy of another creature you control until end of turn?")));
    }
}
