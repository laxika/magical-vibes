package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

public class Stomp extends Card {

    public Stomp() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));
        addSpellEffect(DealDamageEffect.toAnyTarget(2));
    }
}
