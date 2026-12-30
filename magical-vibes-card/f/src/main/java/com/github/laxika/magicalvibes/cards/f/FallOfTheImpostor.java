package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "208")
public class FallOfTheImpostor extends Card {

    public FallOfTheImpostor() {
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.chapter(1),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.chapter(2),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent"))
                .addTrigger(Triggers.chapter(3),
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(
                                        Subjects.targetPlayerDeclaredElsewhere(),
                                        new PermanentHasGreatestPowerAmongControllerCreaturesPredicate()),
                                "a creature with the greatest power among those target opponent controls to exile")
                                .toExile(),
                        new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
