package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostTriggeringPermanentPowerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "53")
public class Nihiloor extends Card {

    public Nihiloor() {
        // Up to one creature for each opponent, all tapped at once, then one ability per creature tapped, about that
        // creature and the opponent it was chosen for (its rulings).
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                ChoosePermanentsEffect.upToOneOfThemForEach(Subjects.eachOpponent(),
                        Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsTappedPredicate())))),
                        "an untapped creature you control to tap"),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)),
                QueueReflexiveAbilityEffect.eachAbout(GainControlOfTargetEffect.withTargetPredicate(
                        Duration.WHILE_SOURCE_ON_BATTLEFIELD,
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentControlledByTriggeringPlayerPredicate(),
                                new PermanentPowerAtMostTriggeringPermanentPowerPredicate()))),
                        Subjects.thisWay(StepKind.TAP))));
        addTrigger(Triggers.creatureYouControlAttacks()
                        .withFilter(new PermanentNotPredicate(new PermanentOwnedBySourceControllerPredicate())),
                SequenceEffect.of(new GainLifeEffect(2),
                        new LoseLifeEffect(2, Subjects.ownerOf(Subjects.triggering()))));
    }
}
