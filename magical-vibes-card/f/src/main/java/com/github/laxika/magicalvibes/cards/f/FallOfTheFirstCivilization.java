package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "4")
public class FallOfTheFirstCivilization extends Card {

    public FallOfTheFirstCivilization() {
        var opponentFilter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent.");
        target(opponentFilter)
                .addTrigger(Triggers.chapter(1), SequenceEffect.of(
                        new DrawCardEffect(2),
                        new DrawCardEffect(2, Subjects.targetPlayer())));

        var opponentArtifact = new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())));
        var opponentArtifactFilter = new PermanentPredicateTargetFilter(
                opponentArtifact,
                "Target must be an artifact an opponent controls.");
        target(opponentArtifactFilter)
                .addTrigger(Triggers.chapter(2), new ExileTargetPermanentEffect(opponentArtifact));

        var nonland = new PermanentNotPredicate(new PermanentIsLandPredicate());
        addTrigger(Triggers.chapter(3),
                ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 3,
                        Subjects.controlledBy(Subjects.eachPlayer(), nonland), "three nonland permanents"),
                DestroyTargetPermanentEffect.sparing(nonland, Subjects.thisWay(StepKind.CHOOSE)));
    }
}
