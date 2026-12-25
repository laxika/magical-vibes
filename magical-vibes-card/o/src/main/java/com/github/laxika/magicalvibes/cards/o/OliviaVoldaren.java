package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "215")
@CardRegistration(set = "INR", collectorNumber = "246")
@CardRegistration(set = "MM3", collectorNumber = "177")
@CardRegistration(set = "SLD", collectorNumber = "1264")
public class OliviaVoldaren extends Card {

    public OliviaVoldaren() {
        // {1}{R}: Olivia Voldaren deals 1 damage to another target creature.
        // That creature becomes a Vampire in addition to its other types.
        // Put a +1/+1 counter on Olivia Voldaren.
        addActivatedAbility(new ActivatedAbility(
                false, "{1}{R}",
                List.of(
                        DealDamageEffect.toTargetCreature(1),
                        new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.adds(CardSubtype.VAMPIRE),
                                Subjects.target()),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                "{1}{R}: Olivia Voldaren deals 1 damage to another target creature. That creature becomes a Vampire in addition to its other types. Put a +1/+1 counter on Olivia Voldaren.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))),
                        "Target must be another creature")));

        // {3}{B}{B}: Gain control of target Vampire for as long as you control Olivia Voldaren.
        addActivatedAbility(new ActivatedAbility(
                false, "{3}{B}{B}",
                List.of(new GainControlOfTargetEffect(Duration.WHILE_SOURCE_ON_BATTLEFIELD)),
                "{3}{B}{B}: Gain control of target Vampire for as long as you control Olivia Voldaren.",
                new PermanentPredicateTargetFilter(
                        new PermanentHasSubtypePredicate(CardSubtype.VAMPIRE),
                        "Target must be a Vampire")));
    }
}
