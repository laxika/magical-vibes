package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "158")
public class RalsReinforcements extends Card {

    public RalsReinforcements() {
        // Create two 1/1 blue and red Elemental creature tokens.
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", 1, 1, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL)
                        .withAmount(2));
    }
}
