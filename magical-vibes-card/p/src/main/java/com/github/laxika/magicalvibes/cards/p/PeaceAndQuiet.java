package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ULG", collectorNumber = "17")
public class PeaceAndQuiet extends Card {

    public PeaceAndQuiet() {
        DestroyTargetPermanentEffect destroy = new DestroyTargetPermanentEffect();
        target(TargetFilters.enchantment())
                .addSpellEffect(destroy);
        target(TargetFilters.enchantment())
                .bindEffect(destroy);
    }
}
