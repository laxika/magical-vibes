package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeEffect;

@CardRegistration(set = "SNC", collectorNumber = "103")
public class CallInAProfessional extends Card {

    public CallInAProfessional() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new PlayersCantGainLifeEffect()));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));
        addSpellEffect(DealDamageEffect.toAnyTarget(3));
    }
}
