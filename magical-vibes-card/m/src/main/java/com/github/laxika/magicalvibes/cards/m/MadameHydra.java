package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSH", collectorNumber = "221")
public class MadameHydra extends Card {

    public MadameHydra() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardSubtypePredicate(CardSubtype.VILLAIN)),
                CreateTokenEffect.creature("Villain", 2, 1, CardColor.BLACK, CardSubtype.VILLAIN)
                        .withKeywords(Keyword.MENACE));
    }
}
