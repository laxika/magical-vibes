package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AllowLoyaltyActivationAtInstantSpeedEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "FRA", collectorNumber = "32")
public class JacesMachinations extends Card {

    public JacesMachinations() {
        // Until end of turn, you may activate loyalty abilities of Jace planeswalkers you control
        // on any player's turn any time you could cast an instant.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new AllowLoyaltyActivationAtInstantSpeedEffect(
                        new PermanentHasSubtypePredicate(CardSubtype.JACE))));
        // Empower Jace 8.
        addSpellEffect(new EmpowerJaceEffect(8));
    }
}
