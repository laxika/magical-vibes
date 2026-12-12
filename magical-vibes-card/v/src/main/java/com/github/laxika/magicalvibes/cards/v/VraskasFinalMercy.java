package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "71")
public class VraskasFinalMercy extends Card {

    public VraskasFinalMercy() {
        // Choose one —
        // • You lose 2 life. Destroy target creature or planeswalker.
        // • You lose 2 life. Empower Jace 6.
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "You lose 2 life. Destroy target creature or planeswalker",
                        List.of(new LoseLifeEffect(2), new DestroyTargetPermanentEffect()),
                        new PermanentPredicateTargetFilter(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsPlaneswalkerPredicate()
                                )),
                                "Target must be a creature or planeswalker"
                        )
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "You lose 2 life. Empower Jace 6",
                        List.of(new LoseLifeEffect(2), new EmpowerJaceEffect(6))
                )
        )));
    }
}
