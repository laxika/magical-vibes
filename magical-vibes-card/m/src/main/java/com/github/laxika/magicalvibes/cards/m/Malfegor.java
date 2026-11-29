package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "CON", collectorNumber = "117")
@CardRegistration(set = "IMA", collectorNumber = "205")
@CardRegistration(set = "CMD", collectorNumber = "208")
@CardRegistration(set = "CMA", collectorNumber = "184")
public class Malfegor extends Card {

    public Malfegor() {
        // Flying is auto-loaded from Scryfall.

        // When Malfegor enters, discard your hand. Each opponent sacrifices a creature of their
        // choice for each card discarded this way.
        // The AllOf wrapper takes the multi-permanent sacrifice, which honours the count; a bare creature predicate
        // sacrifices exactly one.
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new DiscardHandEffect(),
                new SacrificePermanentsEffect(new AmountThisWay(StepKind.DISCARD),
                        new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate())),
                        Subjects.eachOpponent())));
    }
}
