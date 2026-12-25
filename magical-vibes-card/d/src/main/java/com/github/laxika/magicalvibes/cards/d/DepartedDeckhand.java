package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M19", collectorNumber = "49")
@CardRegistration(set = "LCC", collectorNumber = "153")
public class DepartedDeckhand extends Card {

    public DepartedDeckhand() {
        // When this creature becomes the target of a spell, sacrifice it.
        addTrigger(Triggers.becomesTargetOfSpell(), new SacrificeSelfEffect());

        // This creature can't be blocked except by Spirits.
        addStaticEffect(new CanBeBlockedOnlyByFilterEffect(
                new PermanentHasSubtypePredicate(CardSubtype.SPIRIT),
                "Spirits"
        ));

        // {3}{U}: Another target creature you control can't be blocked this turn except by Spirits.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{U}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentHasSubtypePredicate(CardSubtype.SPIRIT),
                        "Spirits"
                ), Subjects.target())),
                "{3}{U}: Another target creature you control can't be blocked this turn except by Spirits.",
                new ControlledPermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
                        )),
                        "Target must be a creature you control other than this creature"
                )
        ));
    }
}
