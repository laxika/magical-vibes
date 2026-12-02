package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "ALL", collectorNumber = "50a")
@CardRegistration(set = "ALL", collectorNumber = "50b")
@CardRegistration(set = "ME3", collectorNumber = "66")
public class FeveredStrength extends Card {

    public FeveredStrength() {
        // "Target creature gets +2/+0 until end of turn."
        addSpellEffect(BoostEffect.target(2, 0));
        // "Draw a card at the beginning of the next turn's upkeep."
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
