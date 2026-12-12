package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "135")
public class FrostbitePyromental extends Card {

    public FrostbitePyromental() {
        // Whenever this creature deals combat damage to a player, draw two cards.
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new DrawCardEffect(2));
        // At the beginning of the end step, sacrifice this creature.
        addTrigger(Triggers.endStep(ActivePlayer.ANY), new SacrificeSelfEffect());
    }
}
