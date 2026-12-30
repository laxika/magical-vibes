package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterSourceControlLossSacrificeTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "5ED", collectorNumber = "59")
@CardRegistration(set = "ICE", collectorNumber = "51")
@CardRegistration(set = "ME1", collectorNumber = "26")
public class Seraph extends Card {

    public Seraph() {
        // Flying is loaded from Scryfall. "Whenever a creature dealt damage by this creature this
        // turn dies, put that card onto the battlefield under your control at the beginning of the
        // next end step. Sacrifice the creature when you lose control of this creature."
        addTrigger(Triggers.creatureDies(ObjectRelation.DAMAGED_BY_THIS),
                RegisterDelayedStepTriggerEffect.aboutCardAtNext(
                        Triggers.endStep(ActivePlayer.ANY), Subjects.triggeringCards(), new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()),
                        new RegisterSourceControlLossSacrificeTriggerEffect(Subjects.returnedThisResolution())));
    }
}
