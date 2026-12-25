package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

import java.util.List;

@CardRegistration(set = "OGW", collectorNumber = "109")
public class FallOfTheTitans extends Card {

    public FallOfTheTitans() {
        addCastingOption(new AlternateHandCast(
                List.of(new ManaCastingCost("{X}{R}")),
                Conditions.castAnotherSpellThisTurn(), false));
        target(0, 2).addSpellEffect(DealDamageEffect.toEachTarget(new XValue()));
    }
}
