package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;

@CardRegistration(set = "SCG", collectorNumber = "16")
@CardRegistration(set = "VMA", collectorNumber = "29")
@CardRegistration(set = "MH1", collectorNumber = "12")
public class GildedLight extends Card {

    public GildedLight() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new GrantControllerKeywordEffect(Keyword.SHROUD)));
        addCycling("{2}");
    }
}
