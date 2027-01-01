package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "INV", collectorNumber = "232")
@CardRegistration(set = "NCC", collectorNumber = "328")
@CardRegistration(set = "C16", collectorNumber = "180")
@CardRegistration(set = "SCD", collectorNumber = "217")
public class AuraMutation extends Card {

    public AuraMutation() {
        // Destroy target enchantment. Create X 1/1 green Saproling creature tokens, where X is
        // that enchantment's mana value.
        target(TargetFilters.enchantment()).addSpellEffect(new DestroyTargetPermanentEffect())
                .addSpellEffect(CreateTokenEffect.creature("Saproling", 1, 1, CardColor.GREEN, CardSubtype.SAPROLING)
                        .withAmount(new TargetManaValue()));
    }
}
