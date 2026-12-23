package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeAuraReanimateFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.FlashCastWithCleanupSacrificeEffect;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "VIS", collectorNumber = "64")
@CardRegistration(set = "AA3", collectorNumber = "9")
@CardRegistration(set = "MKC", collectorNumber = "131")
public class Necromancy extends Card {

    public Necromancy() {
        // Mirage flash clause: cast as though it had flash; sacrificed at next cleanup if cast
        // when a sorcery couldn't have been cast.
        addStaticEffect(new FlashCastWithCleanupSacrificeEffect());
        // ETB: become an Aura, put target creature card from a graveyard onto the battlefield
        // under your control, and attach this to it (intervening-if: still on the battlefield).
        // "When this permanent leaves the battlefield, that creature's controller sacrifices it": a delayed triggered ability
        // the same ability makes (CR 603.7a).
        addTrigger(Triggers.enters(ObjectRelation.THIS), new BecomeAuraReanimateFromGraveyardEffect(),
                RegisterDelayedEventTriggerEffect.aboutWhenSourceLeaves(
                        Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentIsChosenPermanentPredicate(LinkedChoice.PUT_ONTO_BATTLEFIELD)),
                        SacrificeSelfEffect.ofTriggeringPermanent(true, null)));
    }
}
