package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromSubtypesEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "ACR", collectorNumber = "57")
public class HaythamKenway extends Card {

    public HaythamKenway() {
        PermanentHasSubtypePredicate knights = new PermanentHasSubtypePredicate(CardSubtype.KNIGHT);

        addStaticEffect(new ProtectionFromSubtypesEffect(Set.of(CardSubtype.ASSASSIN)));
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.otherCreaturesYouControl(), knights));
        addStaticEffect(new GrantEffectEffect(
                        new ProtectionFromSubtypesEffect(Set.of(CardSubtype.ASSASSIN)),
                        Subjects.otherPermanentsYouControl(), knights));

        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        target(TargetFilters.creatureAnOpponentControls(), 0, 99)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new ExileTargetPermanentUntilSourceLeavesEffect());
    }
}
