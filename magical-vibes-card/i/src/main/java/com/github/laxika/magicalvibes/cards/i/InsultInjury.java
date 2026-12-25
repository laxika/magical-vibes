package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

/**
 * Insult // Injury — front half (Insult).
 * Sorcery — Damage can't be prevented this turn. If a source you control would deal damage this
 * turn, it deals double that damage instead.
 * Back half (Injury) is cast only from the graveyard via Aftermath (FlashbackCast on the back face).
 */
@CardRegistration(set = "AKH", collectorNumber = "213")
@CardRegistration(set = "AKR", collectorNumber = "162")
public class InsultInjury extends Card {

    public InsultInjury() {
        setBackFaceCard(new Injury());

        // Damage can't be prevented this turn.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));
        // If a source you control would deal damage this turn, it deals double that damage instead.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DoubleControllerDamageEffect(null, true)));
    }

    @Override
    public String getBackFaceClassName() {
        return "Injury";
    }
}
