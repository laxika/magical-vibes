package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class BoneOffering extends Card {

    public BoneOffering() {
        addSpellEffect(CreateTokenEffect.creature("Skeleton", 4, 1, CardColor.BLACK, CardSubtype.SKELETON)
                .withKeywords(Keyword.MENACE).tapped());
    }
}
