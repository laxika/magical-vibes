package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "183")
public class ElementalSummoning extends Card {

    public ElementalSummoning() {
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", 4, 4, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL));
    }
}
