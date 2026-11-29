package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

@CardRegistration(set = "DKA", collectorNumber = "104")
public class ShatteredPerception extends Card {

    public ShatteredPerception() {
        addSpellEffect(SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));
        addCastingOption(new FlashbackCast("{5}{R}"));
    }
}
