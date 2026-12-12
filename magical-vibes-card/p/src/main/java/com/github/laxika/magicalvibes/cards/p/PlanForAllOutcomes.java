package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "35")
public class PlanForAllOutcomes extends Card {

    public PlanForAllOutcomes() {
        // When this enchantment enters, the owner of up to one other target nonland permanent
        // puts it on their choice of the top or bottom of their library.
        PermanentPredicate otherNonland = new PermanentAllOfPredicate(List.of(
                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
        ));
        target(new PermanentPredicateTargetFilter(otherNonland,
                "Target must be another nonland permanent"), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect(otherNonland,
                                new StackEntryNotPredicate(new StackEntryTruePredicate())));

        // Whenever you cast your first noncreature spell each turn, empower Jace 1.
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)))
                        .nthThisTurn(1),
                new EmpowerJaceEffect(1));
    }
}
