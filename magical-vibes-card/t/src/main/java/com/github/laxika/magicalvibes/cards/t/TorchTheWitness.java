package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "MKM", collectorNumber = "146")
public class TorchTheWitness extends Card {

    public TorchTheWitness() {
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(new Scaled(new XValue(), 2)))
                .addSpellEffect(new ConditionalEffect(Conditions.eventValueAtLeast(1),
                        CreateTokenEffect.ofClueToken(1)));
    }
}
