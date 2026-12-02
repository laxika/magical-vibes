package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "116")
public class BurntOffering extends Card {

    public BurntOffering() {
        // Additional cost: sacrifice a creature; its mana value is snapshotted into xValue.
        addCastingCost(SacrificePermanentCost.creature().trackingManaValue());
        // Add X mana in any combination of {B} and/or {R}.
        addSpellEffect(new AwardManaOfColorsEffect(
                List.of(ManaColor.BLACK, ManaColor.RED), new XValue()));
    }
}
