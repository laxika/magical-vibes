package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;

@CardRegistration(set = "ROE", collectorNumber = "92")
public class UnifiedWill extends Card {

    public UnifiedWill() {
        addSpellEffect(new ConditionalEffect(
                Conditions.targetPlayerHasLess(PermanentCount.creaturesYouControl()),
                new CounterSpellEffect()));
    }
}
