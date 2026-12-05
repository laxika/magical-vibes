package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.SourceCharacteristicCount;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "EVE", collectorNumber = "10")
public class LightFromWithin extends Card {

    public LightFromWithin() {
        // Chroma — Each creature you control gets +1/+1 for each white mana symbol in its mana cost.
        addStaticEffect(new DynamicStaticBoostEffect(SourceCharacteristicCount.manaSymbols(ManaColor.WHITE),
                SourceCharacteristicCount.manaSymbols(ManaColor.WHITE), Subjects.creaturesYouControl(), null, true));
    }
}
