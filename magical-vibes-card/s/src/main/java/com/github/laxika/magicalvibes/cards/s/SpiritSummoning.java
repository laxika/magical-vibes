package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "236")
public class SpiritSummoning extends Card {

    public SpiritSummoning() {
        addSpellEffect(
                CreateTokenEffect.creature("Spirit", 3, 2, List.of(CardColor.RED, CardColor.WHITE),
                        CardSubtype.SPIRIT));
    }
}
