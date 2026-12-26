package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "SPG", collectorNumber = "71")
@CardRegistration(set = "MH2", collectorNumber = "145")
@CardRegistration(set = "OTC", collectorNumber = "182")
@CardRegistration(set = "MB2", collectorNumber = "63")
public class UnholyHeat extends Card {

    public UnholyHeat() {
        // Unholy Heat deals 2 damage to target creature or planeswalker.
        // Delirium — Unholy Heat deals 6 damage instead if there are four or more card types among
        // cards in your graveyard.
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.delirium(),
                DealDamageEffect.toTargetCreatureOrPlaneswalker(2),
                DealDamageEffect.toTargetCreatureOrPlaneswalker(6)
        ));
    }
}
