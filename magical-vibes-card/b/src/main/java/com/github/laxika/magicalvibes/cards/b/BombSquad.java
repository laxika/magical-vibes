package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "179")
public class BombSquad extends Card {

    public BombSquad() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new PutCountersEffect(CounterType.FUSE)),
                "{T}: Put a fuse counter on target creature.",
                TargetFilters.creature()));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCountersEffect.onEach(CounterType.FUSE, 1, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasCountersPredicate(CounterType.FUSE)))));

        addTrigger(Triggers.state((gameData, sourcePermanent, controllerId) -> true)
                        .referencing(new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentHasAtLeastCountersPredicate(CounterType.FUSE, 4)))),
                RemoveCountersEffect.allFrom(Subjects.triggering(), CounterType.FUSE),
                new DestroyTargetPermanentEffect(Subjects.triggering()),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 4).byTriggeringPermanent());
    }
}
