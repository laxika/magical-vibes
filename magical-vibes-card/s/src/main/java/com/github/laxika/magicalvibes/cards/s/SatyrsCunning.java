package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "152")
public class SatyrsCunning extends Card {

    public SatyrsCunning() {
        addSpellEffect(CreateTokenEffect.creature("Satyr", 1, 1, CardColor.RED, CardSubtype.SATYR)
                .withAbilities(List.of(StaticAbility.of(new CantBlockEffect()))));

        addCastingOption(new GraveyardCast(null, "{2}{R}", List.of(
                new ExileCardsFromGraveyardCost(2, null))));
    }
}
