package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

@CardRegistration(set = "WHO", collectorNumber = "80")
@CardRegistration(set = "WHO", collectorNumber = "685")
public class DecayingTimeLoop extends Card {

    public DecayingTimeLoop() {
        addSpellEffect(SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));
        addCastingOption(new Retrace());
    }
}
