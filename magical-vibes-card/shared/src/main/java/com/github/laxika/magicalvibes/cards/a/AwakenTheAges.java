package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

/** Awaken the Ages, the prepare spell of Strife Scholar // Awaken the Ages (SOS 131). */
public class AwakenTheAges extends Card {

    public AwakenTheAges() {
        addSpellEffect(
                CreateTokenEffect.creature("Spirit", 2, 2, List.of(CardColor.RED, CardColor.WHITE), CardSubtype.SPIRIT)
                        .withAmount(2));
    }
}
