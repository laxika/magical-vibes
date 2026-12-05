package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "EXO", collectorNumber = "108")
@CardRegistration(set = "TPR", collectorNumber = "168")
@CardRegistration(set = "BTD", collectorNumber = "52")
public class CrashingBoars extends Card {

    public CrashingBoars() {
        addTrigger(Triggers.attacks(), SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.defendingPlayer(),
                                        new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                                                new PermanentNotPredicate(new PermanentIsTappedPredicate())))),
                                "an untapped creature you control to block the attacker")
                        .chosenBy(Subjects.defendingPlayer()),
                MustBlockSourceEffect.blockedBy(Subjects.thisWay(StepKind.CHOOSE))));
    }
}
