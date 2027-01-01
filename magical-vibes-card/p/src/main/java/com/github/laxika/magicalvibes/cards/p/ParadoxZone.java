package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.NoteAmountEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C21", collectorNumber = "64")
public class ParadoxZone extends Card {

    public ParadoxZone() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.GROWTH, new Fixed(1)));

        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.GROWTH, new CountersOnSource(CounterType.GROWTH)),
                new NoteAmountEffect(new CountersOnSource(CounterType.GROWTH)),
                CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE), CardSubtype.FRACTAL),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        AmountThisWay.noted())));
    }
}
