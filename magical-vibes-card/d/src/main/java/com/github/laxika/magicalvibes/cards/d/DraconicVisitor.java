package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AddTokenCreationEffect.TokenKind;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceTokenSubtypeCreationEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "80")
public class DraconicVisitor extends Card {

    public DraconicVisitor() {
        // If one or more artifact tokens would be created under your control, that many 5/5 red Dragon
        // creature tokens with flying are created instead.
        addStaticEffect(new ReplaceTokenSubtypeCreationEffect(TokenKind.artifact(), new CreateTokenEffect(
                "Dragon", 5, 5, CardColor.RED, List.of(CardSubtype.DRAGON),
                Set.of(Keyword.FLYING), Set.of()), 0));
    }
}
