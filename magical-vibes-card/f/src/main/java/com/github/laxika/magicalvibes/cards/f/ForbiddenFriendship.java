package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "119")
public class ForbiddenFriendship extends Card {

    public ForbiddenFriendship() {
        addSpellEffect(CreateTokenEffect.creature("Dinosaur", 1, 1, CardColor.RED, CardSubtype.DINOSAUR)
                .withKeywords(Keyword.HASTE)
                .withSimultaneousTokens(List.of(
                CreateTokenEffect.creature("Human Soldier", 1, 1, CardColor.WHITE,
                        CardSubtype.HUMAN, CardSubtype.SOLDIER))));
    }
}
