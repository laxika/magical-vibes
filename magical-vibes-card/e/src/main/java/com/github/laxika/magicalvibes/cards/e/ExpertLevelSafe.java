package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PutAllCardsExiledWithSourceIntoOwnersHandsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SecretlyChooseNumberEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "133")
@CardRegistration(set = "PIP", collectorNumber = "661")
public class ExpertLevelSafe extends Card {

    public ExpertLevelSafe() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileTopCardsToSourceEffect.faceDownWithoutLookPermission(2));
        // Of two players, both have the highest number only if they chose the same.
        Condition theyMatch = AmountComparison.exactly(
                new PlayerCount(Subjects.playersWithGreatest(StepKind.CHOOSE_NUMBER)), 2);
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(new SecretlyChooseNumberEffect(
                                Subjects.allOf(Subjects.you(), Subjects.targetPlayerDeclaredElsewhere()), 1, 3),
                        new ConditionalEffect(theyMatch, SequenceEffect.of(new SacrificeSelfEffect(),
                                new PutAllCardsExiledWithSourceIntoOwnersHandsEffect())),
                        // "You don't get to look at the cards exiled by Expert-Level Safe's abilities" (its ruling).
                        new ConditionalEffect(new NotCondition(theyMatch),
                                ExileTopCardsToSourceEffect.faceDownWithoutLookPermission(1))),
                "{1}, {T}: You and target opponent each secretly choose 1, 2, or 3. Then those choices are revealed. If they match, sacrifice this artifact and put all cards exiled with it into their owners' hands. Otherwise, exile the top card of your library face down.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent")));
    }
}
