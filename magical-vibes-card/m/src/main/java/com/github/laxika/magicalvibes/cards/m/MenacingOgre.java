package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SecretlyChooseNumberEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ONS", collectorNumber = "219")
@CardRegistration(set = "HOP", collectorNumber = "59")
public class MenacingOgre extends Card {

    public MenacingOgre() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SecretlyChooseNumberEffect.eachPlayer(0),
                new LoseLifeEffect(AmountThisWay.highestNumberChosen(),
                        Subjects.playersWithGreatest(StepKind.CHOOSE_NUMBER)),
                new ConditionalEffect(AmountComparison.exactly(AmountThisWay.numberYouChose(),
                        AmountThisWay.highestNumberChosen()),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2)));
    }
}
