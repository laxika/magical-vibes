package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AsThisBecomesAttachedEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

@CardRegistration(set = "M19", collectorNumber = "60")
public class MetamorphicAlteration extends Card {

    public MetamorphicAlteration() {
        target(new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(),
                "Metamorphic Alteration can only enchant a creature."
        ))
                .addStaticEffect(new ChoosePermanentOnEnterEffect(Subjects.allCreatures(), "a creature"))
                .addStaticEffect(new AsThisBecomesAttachedEffect(
                        BecomeCopyOfSubjectEffect.of(Subjects.chosenPermanent()).by(Subjects.triggering())
                                .lasting(Duration.WHILE_ATTACHED)));
    }
}
