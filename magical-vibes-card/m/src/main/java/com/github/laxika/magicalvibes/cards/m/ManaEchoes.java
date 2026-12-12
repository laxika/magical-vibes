package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.PermanentSubjectCount;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "218")
@CardRegistration(set = "2XM", collectorNumber = "136")
@CardRegistration(set = "SLZ", collectorNumber = "64")
@CardRegistration(set = "SLZ", collectorNumber = "185")
@CardRegistration(set = "SLZ", collectorNumber = "306")
public class ManaEchoes extends Card {

    public ManaEchoes() {
        // "It" is the entering creature, as it is when the ability resolves, else as it last existed (CR 608.2h); it
        // shares a creature type with itself, so it counts while it is still there.
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANY),
                new MayEffect(new AwardManaEffect(ManaColor.COLORLESS, new PermanentSubjectCount(
                        Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentSharesCreatureTypeWithTriggeringPermanentPredicate()))))),
                        "Add colorless mana?"));
    }
}
