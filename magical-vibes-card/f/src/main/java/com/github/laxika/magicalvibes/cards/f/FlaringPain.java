package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

@CardRegistration(set = "JUD", collectorNumber = "89")
public class FlaringPain extends Card {

    public FlaringPain() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));
        addCastingOption(new FlashbackCast("{R}"));
    }
}
