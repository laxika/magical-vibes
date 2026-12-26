package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardGreatestManaValueCardEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "YOTJ", collectorNumber = "23")
public class IntrudersInquisition extends Card {

    public IntrudersInquisition() {
        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creatureAnOpponentControls())
                .addSpellEffect(DealDamageEffect.bite())
                .addSpellEffect(new ConditionalEffect(
                        Conditions.eventValueAtLeast(1),
                                DiscardGreatestManaValueCardEffect.forTargetPermanentController()));
    }
}
