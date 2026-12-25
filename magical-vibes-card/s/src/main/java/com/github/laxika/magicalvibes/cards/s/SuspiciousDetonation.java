package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "MKM", collectorNumber = "145")
public class SuspiciousDetonation extends Card {

    public SuspiciousDetonation() {
        addStaticEffect(new ConditionalEffect(
                Conditions.sacrificedPermanentThisTurn(new CardTypePredicate(CardType.ARTIFACT)),
                        new ReduceOwnCastCostEffect(new Fixed(3))));
        addStaticEffect(new CantBeCounteredEffect());
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(4));
    }
}
