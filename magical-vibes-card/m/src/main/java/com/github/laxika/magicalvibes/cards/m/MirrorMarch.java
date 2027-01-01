package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.FlipUntilLoseEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RNA", collectorNumber = "108")
public class MirrorMarch extends Card {

    public MirrorMarch() {
        addTrigger(Triggers.enters(Triggers.NONTOKEN_CREATURE, ObjectRelation.YOU_CONTROL),
                FlipUntilLoseEffect.untilLose(),
                CreateTokenCopyOfTargetPermanentEffect.ofTriggeringPermanent()
                        .withAmount(new AmountThisWay(StepKind.FLIP)).gainingHaste().exiledAtNextEndStep());
    }
}
