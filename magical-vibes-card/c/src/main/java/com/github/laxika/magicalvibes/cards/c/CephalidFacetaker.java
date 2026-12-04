package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "23")
@CardRegistration(set = "NCC", collectorNumber = "124")
public class CephalidFacetaker extends Card {

    public CephalidFacetaker() {
        // This creature can't be blocked.
        addStaticEffect(new CantBeBlockedEffect());

        // At the beginning of combat on your turn, you may have this creature become a copy of
        // another target creature until end of turn, except it's 1/4 and has this ability.
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
                )),
                "Target must be another creature"
        )).addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), new MayEffect(
                BecomeCopyOfSubjectEffect.of(Subjects.target()).untilEndOfTurn()
                        .except(CopyExceptions.withBasePowerToughness(1, 4)
                                .alsoWithAbilities(StaticAbility.of(List.of(new CantBeBlockedEffect())))),
                "Become a copy of the target creature?"));
    }
}
