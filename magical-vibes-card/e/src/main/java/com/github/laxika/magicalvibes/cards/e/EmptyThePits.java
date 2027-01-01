package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DelveCost;


@CardRegistration(set = "KTK", collectorNumber = "72")
public class EmptyThePits extends Card {

    public EmptyThePits() {
        addCastingCost(new DelveCost());
        addSpellEffect(CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE)
                .withAmount(new XValue()).tapped());
    }
}
