package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ControllerSpeed;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DFT", collectorNumber = "105")
public class TheSpeedDemon extends Card {

    public TheSpeedDemon() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                new DrawCardEffect(new DeterminedOnce(new ControllerSpeed())),
                new LoseLifeEffect(new DeterminedOnce(new ControllerSpeed()), Subjects.you())
        ));
    }
}
