package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.NoteAmountEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class FurnaceBlessedConqueror extends Card {

    public FurnaceBlessedConqueror() {
        addTrigger(Triggers.attacks(),
                new NoteAmountEffect(new CountersOnSource(CounterType.PLUS_ONE_PLUS_ONE)),
                CreateTokenCopyOfTargetPermanentEffect.tappedAndAttackingWithTargetChoice().ofSource(),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        AmountThisWay.noted()),
                new SacrificeCreatedPermanentsAtEndStepEffect());
    }
}
