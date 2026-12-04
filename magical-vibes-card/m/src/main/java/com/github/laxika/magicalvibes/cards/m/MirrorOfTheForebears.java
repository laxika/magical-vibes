package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "C17", collectorNumber = "54")
public class MirrorOfTheForebears extends Card {

    public MirrorOfTheForebears() {
        addStaticEffect(new ChooseSubtypeOnEnterEffect());

        PermanentAllOfPredicate chosenTypeCreatureYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentHasSourceChosenSubtypePredicate()
        ));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(BecomeCopyOfSubjectEffect.of(Subjects.target()).untilEndOfTurn()
                        .except(CopyExceptions.stillA(CardType.ARTIFACT))),
                "{1}: Until end of turn, this artifact becomes a copy of target creature you control of the chosen type, except it's an artifact in addition to its other types.",
                new PermanentPredicateTargetFilter(
                        chosenTypeCreatureYouControl,
                        "Target must be a creature you control of the chosen type"
                )
        ));
    }
}
