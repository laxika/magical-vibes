package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "5")
public class MascotExhibition extends Card {

    public MascotExhibition() {
        // The three tokens are created by one instruction, so they are one creation event.
        addSpellEffect(
                CreateTokenEffect.creature("Inkling", 2, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.INKLING)
                        .withKeywords(Keyword.FLYING)
                        .withSimultaneousTokens(List.of(
                CreateTokenEffect.creature("Spirit", 3, 2, List.of(CardColor.RED, CardColor.WHITE), CardSubtype.SPIRIT),
                CreateTokenEffect.creature("Elemental", 4, 4, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL))));
    }
}
