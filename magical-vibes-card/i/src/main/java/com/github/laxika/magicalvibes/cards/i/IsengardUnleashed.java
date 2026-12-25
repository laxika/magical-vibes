package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

@CardRegistration(set = "LTC", collectorNumber = "495")
@CardRegistration(set = "LTC", collectorNumber = "539")
public class IsengardUnleashed extends Card {

    public IsengardUnleashed() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new DoubleControllerDamageToOpponentsAndTheirPermanentsEffect(3, false, true)));
        addCastingOption(new FlashbackCast("{4}{R}{R}{R}"));
    }
}
