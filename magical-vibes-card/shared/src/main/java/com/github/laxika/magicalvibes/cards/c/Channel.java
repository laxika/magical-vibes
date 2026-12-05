package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeForColorlessManaEffect;

@CardRegistration(set = "4ED", collectorNumber = "236")
@CardRegistration(set = "LEA", collectorNumber = "188")
@CardRegistration(set = "2ED", collectorNumber = "189")
@CardRegistration(set = "SUM", collectorNumber = "188")
@CardRegistration(set = "3ED", collectorNumber = "188")
@CardRegistration(set = "V09", collectorNumber = "3")
@CardRegistration(set = "IMA", collectorNumber = "157")
@CardRegistration(set = "VMA", collectorNumber = "200")
@CardRegistration(set = "STA", collectorNumber = "50")
@CardRegistration(set = "ME4", collectorNumber = "145")
@CardRegistration(set = "LEB", collectorNumber = "189")
public class Channel extends Card {

    public Channel() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new MayPayLifeForColorlessManaEffect()));
    }
}
