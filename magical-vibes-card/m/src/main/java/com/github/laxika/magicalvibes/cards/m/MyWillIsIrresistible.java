package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import java.util.List;

@CardRegistration(set = "DSC", collectorNumber = "347")
public class MyWillIsIrresistible extends Card {

    public MyWillIsIrresistible() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        )).addSpellEffect(ChoosePermanentsEffect.upTo(3, Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentNotPredicate(new PermanentIsLandPredicate()),
                                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())))),
                        "up to three nonland permanents you don't control").keptApart())
                .addSpellEffect(ChoosePermanentsEffect.exactly(1, Subjects.thisWay(StepKind.CHOOSE_APART),
                        "a permanent whose control won't change").chosenBy(Subjects.targetPlayer()))
                .addSpellEffect(GainControlOfTargetEffect.of(Subjects.except(Subjects.thisWay(StepKind.CHOOSE_APART),
                        Subjects.thisWay(StepKind.CHOOSE)), Duration.PERMANENT));
    }
}
