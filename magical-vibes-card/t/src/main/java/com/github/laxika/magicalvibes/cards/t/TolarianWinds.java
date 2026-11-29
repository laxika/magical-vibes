package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

@CardRegistration(set = "7ED", collectorNumber = "105")
@CardRegistration(set = "USG", collectorNumber = "104")
@CardRegistration(set = "BTD", collectorNumber = "16")
public class TolarianWinds extends Card {

    public TolarianWinds() {
        addSpellEffect(SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));
    }
}
