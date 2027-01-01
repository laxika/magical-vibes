package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ONE", collectorNumber = "153")
public class UrabrasksForge extends Card {

    public UrabrasksForge() {
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.OIL),
                CreateTokenEffect.creature("Phyrexian Horror", 0, 0, CardColor.RED,
                        CardSubtype.PHYREXIAN, CardSubtype.HORROR)
                        .withPowerToughness(new CountersOnSource(CounterType.OIL), new Fixed(1))
                        .withKeywords(Keyword.TRAMPLE, Keyword.HASTE),
                new SacrificeCreatedPermanentsAtEndStepEffect()));
    }
}
