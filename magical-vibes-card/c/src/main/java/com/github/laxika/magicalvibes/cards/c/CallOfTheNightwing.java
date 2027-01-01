package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CipherEncodeEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "149")
@CardRegistration(set = "GK1", collectorNumber = "8")
public class CallOfTheNightwing extends Card {

    public CallOfTheNightwing() {
        // Create a 1/1 blue and black Horror creature token with flying.
        addSpellEffect(
                CreateTokenEffect.creature("Horror", 1, 1, List.of(CardColor.BLUE, CardColor.BLACK), CardSubtype.HORROR)
                        .withKeywords(Keyword.FLYING));

        // Cipher
        addSpellEffect(new MayEffect(new CipherEncodeEffect(), "Encode this spell on a creature you control?"));
    }
}
