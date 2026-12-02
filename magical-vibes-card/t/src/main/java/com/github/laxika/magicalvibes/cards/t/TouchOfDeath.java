package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "5ED", collectorNumber = "200")
@CardRegistration(set = "ICE", collectorNumber = "167")
public class TouchOfDeath extends Card {

    public TouchOfDeath() {
        // "Touch of Death deals 1 damage to target player or planeswalker." (target auto-derived)
        addSpellEffect(DealDamageEffect.toTargetPlayerOrPlaneswalker(1));
        // "You gain 1 life."
        addSpellEffect(new GainLifeEffect(1));
        // "Draw a card at the beginning of the next turn's upkeep."
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
