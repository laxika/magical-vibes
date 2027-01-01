package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "WWK", collectorNumber = "9")
public class JoinTheRanks extends Card {

    public JoinTheRanks() {
        addSpellEffect(
                CreateTokenEffect.creature("Soldier Ally", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER, CardSubtype.ALLY)
                        .withAmount(2));
    }
}
