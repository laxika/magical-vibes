package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.BiolumeSerpent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INR", collectorNumber = "54")
@CardRegistration(set = "INR", collectorNumber = "455")
@CardRegistration(set = "VOW", collectorNumber = "49")
@CardRegistration(set = "DBL", collectorNumber = "316")
public class BiolumeEgg extends Card {

    public BiolumeEgg() {
        setBackFaceCard(new BiolumeSerpent());

        // Defender is loaded from Scryfall.

        // When this creature enters, scry 2.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ScryEffect(2));

        // When you sacrifice this creature, return it to the battlefield transformed under its
        // owner's control at the beginning of the next end step.
        addTrigger(Triggers.sacrificed(ObjectRelation.THIS), RegisterDelayedStepTriggerEffect.aboutCardAtNext(
                Triggers.endStep(ActivePlayer.ANY), Subjects.sourceCard(),
                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).enteringTransformed()));
    }

    @Override
    public String getBackFaceClassName() {
        return "BiolumeSerpent";
    }
}
