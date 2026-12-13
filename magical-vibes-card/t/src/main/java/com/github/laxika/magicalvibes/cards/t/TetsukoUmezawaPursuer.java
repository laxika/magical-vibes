package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "252")
public class TetsukoUmezawaPursuer extends Card {

    public TetsukoUmezawaPursuer() {
        // Double strike and prowess are Scryfall-loaded keywords. The blocking creature is the
        // trigger's non-targeting target, so its controller is "that creature's controller".
        addTrigger(Triggers.creatureBlocks().withFilter(new PermanentAllOfPredicate(List.of(
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()),
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentPowerAtMostPredicate(1),
                                new PermanentToughnessAtMostPredicate(1)))))),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.target()), 1));
    }
}
