package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "DIS", collectorNumber = "60")
@CardRegistration(set = "DD2", collectorNumber = "57")
@CardRegistration(set = "JVC", collectorNumber = "57")
@CardRegistration(set = "GK2", collectorNumber = "56")
@CardRegistration(set = "RVR", collectorNumber = "107")
public class Demonfire extends Card {

    public Demonfire() {
        addStaticEffect(new CantBeCounteredEffect(Conditions.noCardsInHand()));
        addSpellEffect(DealDamageEffect.toAnyTarget(new XValue()).exilingDamagedCreaturesThatWouldDie().unpreventableWhen(Conditions.noCardsInHand()));
    }
}
