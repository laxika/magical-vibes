package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "101")
public class CompelBrutality extends Card {

    public CompelBrutality() {
        var victim = new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsPlaneswalkerPredicate())),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))),
                "Second target must be a creature or planeswalker an opponent controls.");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature you control deals damage equal to its power to target creature or planeswalker an opponent controls",
                        List.of(DealDamageEffect.bite()),
                        List.of(TargetFilters.creatureYouControl(), victim)),
                new ChooseOneEffect.ChooseOneOption(
                        "Target planeswalker you control deals damage equal to its loyalty to target creature or planeswalker an opponent controls",
                        List.of(DealDamageEffect.toTargetOfGroup(1, new CountersOnSource(CounterType.LOYALTY))
                                .dealtBy(Subjects.target(0))),
                        List.of(new ControlledPermanentPredicateTargetFilter(
                                        new PermanentIsPlaneswalkerPredicate(),
                                        "First target must be a planeswalker you control."),
                                victim))
        )));
    }
}
