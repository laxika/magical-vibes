package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "123")
@CardRegistration(set = "LCI", collectorNumber = "338")
public class StarvingRevenant extends Card {

    public StarvingRevenant() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new SurveilEffect(2),
                new DrawCardEffect(new AmountThisWay(StepKind.PUT_INTO_LIBRARY)),
                new LoseLifeEffect(new Scaled(new AmountThisWay(StepKind.PUT_INTO_LIBRARY), 3), Subjects.you())));

        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.youDrawCard(),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.cardsInGraveyardAtLeast(8, new CardIsPermanentPredicate())),
                SequenceEffect.of(
                        new LoseLifeEffect(1, Subjects.targetPlayer()),
                        new GainLifeEffect(1)));
    }
}
