package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanBecomeTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "139")
@CardRegistration(set = "V13", collectorNumber = "8")
@CardRegistration(set = "SLD", collectorNumber = "694")
public class TangleWire extends Card {

    private static final PermanentPredicate UNTAPPED_ARTIFACT_CREATURE_OR_LAND = new PermanentAllOfPredicate(List.of(
            new PermanentAnyOfPredicate(List.of(
                    new PermanentIsArtifactPredicate(),
                    new PermanentIsCreaturePredicate(),
                    new PermanentIsLandPredicate())),
            new PermanentCanBecomeTappedPredicate()));

    public TangleWire() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.FADE, new Fixed(4)));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                RemoveCountersEffect.fromSelf(CounterType.FADE, 1),
                new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), new SacrificeSelfEffect()));
        CountersOnSource fadeCounters = new CountersOnSource(CounterType.FADE);
        addTrigger(Triggers.upkeep(ActivePlayer.ANY), SequenceEffect.of(
                new ChoosePermanentsEffect(Subjects.controlledBy(Subjects.activePlayer(), UNTAPPED_ARTIFACT_CREATURE_OR_LAND),
                        fadeCounters, fadeCounters, null,
                        "an untapped artifact, creature, or land you control to tap for each fade counter")
                        .chosenBy(Subjects.activePlayer()),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)).tappedBy(Subjects.activePlayer())));
    }
}
