package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;

@CardRegistration(set = "NPH", collectorNumber = "30")
public class ChainedThroatseeker extends Card {

    public ChainedThroatseeker() {
        // Infect is auto-loaded from Scryfall.
        // Can't attack unless defending player is poisoned.
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayer(Conditions.poisonCountersAtLeast(1)),
                "defending player is poisoned"
        ));
    }
}
