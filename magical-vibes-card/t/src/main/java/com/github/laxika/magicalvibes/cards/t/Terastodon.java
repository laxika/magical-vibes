package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WWK", collectorNumber = "115")
@CardRegistration(set = "PD3", collectorNumber = "7")
@CardRegistration(set = "SLD", collectorNumber = "1318")
@CardRegistration(set = "2XM", collectorNumber = "182")
@CardRegistration(set = "C14", collectorNumber = "218")
@CardRegistration(set = "C15", collectorNumber = "204")
@CardRegistration(set = "M3C", collectorNumber = "249")
@CardRegistration(set = "C21", collectorNumber = "207")
@CardRegistration(set = "CMA", collectorNumber = "153")
public class Terastodon extends Card {

    public Terastodon() {
        target(new PermanentPredicateTargetFilter(
                new PermanentNotPredicate(new PermanentIsCreaturePredicate()),
                "Target must be a noncreature permanent"), 0, 3)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                        SequenceEffect.of(
                                DestroyTargetPermanentEffect.eachTarget(),
                                new CreateTokenEffect("Elephant", 3, 3, CardColor.GREEN,
                                        List.of(CardSubtype.ELEPHANT), Set.of(), Set.of())
                                        .withAmount(AmountThisWay.died(StepKind.DESTROY).controlledByYou())
                                                .forController(Subjects.eachPlayer())),
                        "Destroy the targeted noncreature permanents?"));
    }
}
