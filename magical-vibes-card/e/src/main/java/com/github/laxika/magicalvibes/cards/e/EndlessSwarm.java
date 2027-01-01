package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EpicEffect;


@CardRegistration(set = "SOK", collectorNumber = "129")
public class EndlessSwarm extends Card {

    public EndlessSwarm() {
        addSpellEffect(CreateTokenEffect.creature("Snake", 1, 1, CardColor.GREEN, CardSubtype.SNAKE)
                .withAmount(new CardsInHand(CountScope.CONTROLLER)));
        addSpellEffect(new EpicEffect());
    }
}
