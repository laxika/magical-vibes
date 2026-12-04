package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.CastDuringMainPhase;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

@CardRegistration(set = "NCC", collectorNumber = "14")
@CardRegistration(set = "NCC", collectorNumber = "115")
public class ContractualSafeguard extends Card {

    public ContractualSafeguard() {
        addSpellEffect(new ConditionalEffect(
                new CastDuringMainPhase(),
                SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature you control"),
                        new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE),
                                CounterType.SHIELD, 1))));
        addSpellEffect(ChoosePermanentsEffect.exactly(1,
                Subjects.narrowed(Subjects.creaturesYouControl(), new PermanentHasCountersPredicate(CounterType.ANY)),
                "a creature you control with a counter on it"));
        addSpellEffect(ChooseOptionEffect.counterKindOn(Subjects.thisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCountersEffect(
                Subjects.except(Subjects.creaturesYouControl(), Subjects.thisWay(StepKind.CHOOSE)),
                CounterType.CHOSEN, 1));
    }
}
