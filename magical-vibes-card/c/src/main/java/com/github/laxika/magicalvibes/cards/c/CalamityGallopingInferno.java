package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.SourceIsSaddled;
import com.github.laxika.magicalvibes.model.effect.BecomeSaddledUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SaddleCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentThatSaddledSourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "116")
public class CalamityGallopingInferno extends Card {

    public CalamityGallopingInferno() {
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(new SourceIsSaddled()),
                attackingCopyOfASaddler(), attackingCopyOfASaddler());

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new SaddleCost(1), new BecomeSaddledUntilEndOfTurnEffect(Subjects.source())),
                "Saddle 1",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    /**
     * "Choose a nonlegendary creature that saddled it this turn and create a tapped and attacking token that's a copy of
     * it. Sacrifice that token at the beginning of the next end step."
     */
    private static SequenceEffect attackingCopyOfASaddler() {
        return SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY)),
                                        new PermanentThatSaddledSourceThisTurnPredicate()))),
                        "a nonlegendary creature that saddled it this turn"),
                CreateTokenCopyOfTargetPermanentEffect.tappedAndAttackingWithTargetChoice()
                        .sacrificedAtNextEndStep()
                        .withSubject(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
