package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KHM", collectorNumber = "6")
public class ClarionSpirit extends Card {

    public ClarionSpirit() {
        // Whenever you cast your second spell each turn, create a 1/1 white Spirit creature token with flying.
        addTrigger(Triggers.youCastSpell().nthThisTurn(2),
                CreateTokenEffect.creature("Spirit", 1, 1, CardColor.WHITE, CardSubtype.SPIRIT)
                        .withKeywords(Keyword.FLYING));
    }
}
