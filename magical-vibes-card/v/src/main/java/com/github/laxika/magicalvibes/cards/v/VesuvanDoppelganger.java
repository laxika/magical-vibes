package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SUM", collectorNumber = "88")
@CardRegistration(set = "ME1", collectorNumber = "54")
@CardRegistration(set = "3ED", collectorNumber = "88")
@CardRegistration(set = "2ED", collectorNumber = "88")
@CardRegistration(set = "LEA", collectorNumber = "87")
@CardRegistration(set = "LEB", collectorNumber = "88")
public class VesuvanDoppelganger extends Card {

    public VesuvanDoppelganger() {
        // The granted ability has no card of its own to bind its "target creature" to a target group, so it names
        // its target filter itself; "target creature": the Doppelganger itself is a legal target.
        TriggeredAbility becomeCopy = new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(
                BecomeCopyOfSubjectEffect.of(Subjects.target()).keepingThisAbility()
                        .except(CopyExceptions.keepingColor()),
                "Have this creature become a copy of the target creature?"))
                .withTargetFilter(TargetFilters.creature());
        addStaticEffect(new CopyPermanentOnEnterEffect(
                new PermanentIsCreaturePredicate(), "creature", Set.of(), List.of(becomeCopy), false));
    }
}
