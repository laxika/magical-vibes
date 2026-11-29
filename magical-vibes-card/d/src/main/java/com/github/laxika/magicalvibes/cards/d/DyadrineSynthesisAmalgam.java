package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOE", collectorNumber = "216")
public class DyadrineSynthesisAmalgam extends Card {

    public DyadrineSynthesisAmalgam() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new ManaSpentToCast()));

        // "Remove a +1/+1 counter from each of two creatures" can't be done in part (CR 118.3): with fewer than two
        // such creatures nothing is removed.
        PermanentPredicate creatureWithCounter = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)));
        addTrigger(Triggers.youAttack(), new MayEffect(
                new ConditionalEffect(new ControlsPermanentCount(2, creatureWithCounter), SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(2, Subjects.controlledBy(Subjects.you(), creatureWithCounter),
                                "two creatures you control with a +1/+1 counter on them"),
                        new RemoveCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE),
                        new ConditionalEffect(HappenedThisWay.atLeast(StepKind.REMOVE_COUNTERS, 2),
                                SequenceEffect.of(new DrawCardEffect(1), robotToken())))),
                "Remove a +1/+1 counter from each of two creatures you control?"));
    }

    private static CreateTokenEffect robotToken() {
        return new CreateTokenEffect("Robot", 2, 2, null,
                List.of(CardSubtype.ROBOT), Set.of(), Set.of(CardType.ARTIFACT));
    }
}
