package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AVR", collectorNumber = "18")
public class DivineDeflection extends Card {

    public DivineDeflection() {
        addSpellEffect(PreventDamageEffect.toYouAnd(Subjects.permanentsYouControl())
                .preventingNextInTotal(new XValue()).andThen(DealDamageEffect.toAnyTarget(new EventValue())));
    }
}
