package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

@CardRegistration(set = "SLD", collectorNumber = "2228")
public class BorneUponAWind extends Card {

    public BorneUponAWind() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new GrantFlashToCardTypeEffect(null)));
        addSpellEffect(new DrawCardEffect(1));
    }
}
