package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "40")
public class SphinxOfFalseConclusions extends Card {

    public SphinxOfFalseConclusions() {
        addTrigger(Triggers.attacks(),
                SequenceEffect.of(new DrawCardEffect(1), new DiscardEffect(1, Subjects.you())));
        // "if it isn't a token" is judged on the creature as it last existed (CR 603.10a).
        addTrigger(Triggers.dies(Triggers.NONTOKEN, ObjectRelation.THIS),
                CreateTokenCopyOfTargetPermanentEffect.sourceCopy());
    }
}
