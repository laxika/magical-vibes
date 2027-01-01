package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "STH", collectorNumber = "129")
@CardRegistration(set = "TPR", collectorNumber = "211")
public class SliverQueen extends Card {

    public SliverQueen() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(CreateTokenEffect.colorlessCreature("Sliver", 1, 1, CardSubtype.SLIVER)),
                "{2}: Create a 1/1 colorless Sliver creature token."
        ));
    }
}
