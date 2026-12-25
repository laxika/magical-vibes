package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WHO", collectorNumber = "574")
public class TheCheetahPlanet extends Card {

    public TheCheetahPlanet() {
        PermanentPredicate nonCatCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.CAT)))));

        target(new ControlledPermanentPredicateTargetFilter(
                nonCatCreature, "Target must be a non-Cat creature you control"))
                .addTrigger(Triggers.planeswalkToThis(), SequenceEffect.of(
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2),
                        new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.adds(CardSubtype.CAT),
                                Subjects.target())))
                .addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2),
                        new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.adds(CardSubtype.CAT),
                                Subjects.target())));

        addTrigger(Triggers.chaosEnsues(),
                GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new GrantTriggeredAbilityEffect(
                                new TriggeredAbility(Triggers.attacks(),
                                new MayEffect(
                                        SequenceEffect.of(
                                                new UntapPermanentsEffect(Subjects.target(),
                                                        new PermanentControlledByDefendingPlayerPredicate()),
                                                new MustBlockSourceEffect(
                                                        null,
                                                        new PermanentControlledByDefendingPlayerPredicate())),
                                        "Have target creature defending player controls untap and block this Cat if able?")),
                                Subjects.source())),
                        Subjects.narrowed(Subjects.allPermanents(), new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.CAT)))));
    }
}
