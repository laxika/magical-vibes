package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.Fixed;

@CardRegistration(set = "WAR", collectorNumber = "199")
public class HeartwarmingRedemption extends Card {

    public HeartwarmingRedemption() {
        addSpellEffect(new DiscardHandEffect());
        addSpellEffect(new DrawCardEffect(new Sum(new AmountThisWay(StepKind.DISCARD), new Fixed(1))));
        addSpellEffect(new GainLifeEffect(new CardsInHand(CountScope.CONTROLLER)));
    }
}
