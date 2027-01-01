package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "LTC", collectorNumber = "45")
@CardRegistration(set = "LTC", collectorNumber = "128")
@CardRegistration(set = "LTC", collectorNumber = "447")
public class WindswiftSlice extends Card {

    public WindswiftSlice() {
        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creatureAnOpponentControls())
                .addSpellEffect(DealDamageEffect.bite())
                .addSpellEffect(
                        CreateTokenEffect.creature("Elf Warrior", 1, 1, CardColor.GREEN,
                                CardSubtype.ELF, CardSubtype.WARRIOR)
                                .withAmount(new EventValue()));
    }
}
