package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;


@CardRegistration(set = "MRD", collectorNumber = "198")
public class LightningCoils extends Card {

    public LightningCoils() {
        // Whenever a nontoken creature you control dies, put a charge counter on this artifact.
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.YOU_CONTROL),
                PutCountersEffect.onSelf(CounterType.CHARGE));

        // At the beginning of your upkeep, if this artifact has five or more charge counters on it,
        // remove all of them and create that many hasty Elemental tokens that are exiled next end step.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.countersOnSourceAtLeast(5, CounterType.CHARGE)),
                SequenceEffect.of(
                        RemoveCountersEffect.allFromSelf(CounterType.CHARGE),
                        CreateTokenEffect.creature("Elemental", 3, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                                .withAmount(new AmountThisWay(StepKind.REMOVE_COUNTERS)).withKeywords(Keyword.HASTE)
                                .exiledAtNextEndStep()));
    }
}
