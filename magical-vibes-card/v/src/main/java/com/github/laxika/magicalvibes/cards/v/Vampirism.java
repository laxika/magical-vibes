package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "VIS", collectorNumber = "73")
@CardRegistration(set = "MGB", collectorNumber = "6")
public class Vampirism extends Card {

    public Vampirism() {
        // Enchant creature
        target(TargetFilters.creature());

        // When this Aura enters, draw a card at the beginning of the next turn's upkeep.
        addTrigger(Triggers.enters(ObjectRelation.THIS), RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));

        PermanentCount otherCreaturesYouControl = new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsHostOfSourceAuraPredicate())
                )),
                CountScope.CONTROLLER);

        // Enchanted creature gets +1/+1 for each other creature you control.
        addStaticEffect(new AttachedBoostEffect(
                otherCreaturesYouControl, otherCreaturesYouControl, Subjects.attachedCreature()));

        // Other creatures you control get -1/-1.
        addStaticEffect(new StaticBoostEffect(-1, -1, Subjects.otherCreaturesYouControl(),
                new PermanentNotPredicate(new PermanentIsHostOfSourceAuraPredicate())));
    }
}
