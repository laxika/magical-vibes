package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "5ED", collectorNumber = "32")
@CardRegistration(set = "ICE", collectorNumber = "30")
@CardRegistration(set = "ME3", collectorNumber = "14")
public class Heal extends Card {

    public Heal() {
        // "Prevent the next 1 damage that would be dealt to any target this turn."
        addSpellEffect(PreventDamageEffect.nextToTarget(1));
        // "Draw a card at the beginning of the next turn's upkeep."
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
