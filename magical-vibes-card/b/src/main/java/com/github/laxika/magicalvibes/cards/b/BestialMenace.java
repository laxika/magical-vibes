package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "97")
@CardRegistration(set = "MM2", collectorNumber = "141")
@CardRegistration(set = "MB1", collectorNumber = "141")
@CardRegistration(set = "CMD", collectorNumber = "144")
@CardRegistration(set = "MIC", collectorNumber = "134")
public class BestialMenace extends Card {

    public BestialMenace() {
        addSpellEffect(CreateTokenEffect.creature("Snake", 1, 1, CardColor.GREEN, CardSubtype.SNAKE)
                .withSimultaneousTokens(List.of(
                CreateTokenEffect.creature("Wolf", 2, 2, CardColor.GREEN, CardSubtype.WOLF),
                CreateTokenEffect.creature("Elephant", 3, 3, CardColor.GREEN, CardSubtype.ELEPHANT))));
    }
}
