package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ManifestDreadEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DSK", collectorNumber = "204")
public class ValgavothsOnslaught extends Card {

    public ValgavothsOnslaught() {
        addSpellEffect(RepeatEffect.addingUp(new XValue(), StepKind.MANIFEST, ManifestDreadEffect.forController()));
        addSpellEffect(new PutCountersEffect(Subjects.thisWay(StepKind.MANIFEST), CounterType.PLUS_ONE_PLUS_ONE,
                new XValue()));
    }
}
