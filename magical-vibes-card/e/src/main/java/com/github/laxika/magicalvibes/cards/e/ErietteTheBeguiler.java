package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OTJ", collectorNumber = "202")
public class ErietteTheBeguiler extends Card {

    public ErietteTheBeguiler() {
        addTrigger(Triggers.auraYouControlBecomesAttachedToNonlandPermanentOpponentControls(),
                GainControlOfTargetEffect.of(Subjects.attachedAtTrigger(),
                        Duration.WHILE_REMAINS_ATTACHED.tracking(Subjects.triggering())));
    }
}
