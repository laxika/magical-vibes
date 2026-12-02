package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "5ED", collectorNumber = "230")
@CardRegistration(set = "ICE", collectorNumber = "185")
@CardRegistration(set = "MIR", collectorNumber = "176")
public class Flare extends Card {

    public Flare() {
        // "Flare deals 1 damage to any target."
        addSpellEffect(DealDamageEffect.toAnyTarget(1));
        // "Draw a card at the beginning of the next turn's upkeep."
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
