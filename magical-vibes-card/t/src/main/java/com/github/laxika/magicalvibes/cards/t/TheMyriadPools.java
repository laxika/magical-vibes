package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class TheMyriadPools extends Card {

    public TheMyriadPools() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.BLUE).withProducingSourceForSpellCastTriggers()),
                "{T}: Add {U}."));

        target(new ControlledPermanentPredicateTargetFilter(
                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()),
                        "Target must be another permanent you control"), 0, 1)
                .addTrigger(Triggers.youCastSpell()
                                .withFilter(new CardIsPermanentPredicate())
                                .paidWithManaFromThis(),
                        BecomeCopyOfSubjectEffect.of(Subjects.cardsOf(Subjects.triggeringSpell()))
                                .by(Subjects.target())
                                .untilEndOfTurn());
    }
}
