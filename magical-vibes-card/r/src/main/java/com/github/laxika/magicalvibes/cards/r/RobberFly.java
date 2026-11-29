package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MMQ", collectorNumber = "209")
public class RobberFly extends Card {

    public RobberFly() {
        addTrigger(Triggers.becomesBlocked(), SequenceEffect.of(
                new DiscardHandEffect(Subjects.defendingPlayer()),
                new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.defendingPlayer())));
    }
}
