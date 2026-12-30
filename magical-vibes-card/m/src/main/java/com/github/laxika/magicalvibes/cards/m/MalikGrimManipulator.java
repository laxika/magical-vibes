package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "147")
@CardRegistration(set = "SLX", collectorNumber = "23")
public class MalikGrimManipulator extends Card {

    public MalikGrimManipulator() {
        target(opponentTarget())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        ChoosePermanentsEffect.eachChoosesOneOf(
                                Subjects.allOf(Subjects.you(), Subjects.targetPlayerDeclaredElsewhere()),
                                Subjects.controlledBy(Subjects.targetPlayerDeclaredElsewhere(),
                                        new PermanentIsCreaturePredicate()),
                                "a creature for target opponent to sacrifice").secretly(),
                        new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.targetPlayer()));

        addTrigger(Triggers.sacrificed(new PermanentIsCreaturePredicate(), ObjectRelation.OPPONENT_CONTROLS),
                CreateTokenEffect.ofTreasureToken(1));
    }

    private static PlayerPredicateTargetFilter opponentTarget() {
        return new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent");
    }
}
