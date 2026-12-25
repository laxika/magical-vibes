package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeEffect;

@CardRegistration(set = "GTC", collectorNumber = "106")
@CardRegistration(set = "RVR", collectorNumber = "125")
@CardRegistration(set = "OTP", collectorNumber = "27")
public class Skullcrack extends Card {

    public Skullcrack() {
        // Players can't gain life this turn.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new PlayersCantGainLifeEffect()));

        // Damage can't be prevented this turn.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));

        // Skullcrack deals 3 damage to target player or planeswalker.
        addSpellEffect(DealDamageEffect.toTargetPlayerOrPlaneswalker(3));
    }
}
