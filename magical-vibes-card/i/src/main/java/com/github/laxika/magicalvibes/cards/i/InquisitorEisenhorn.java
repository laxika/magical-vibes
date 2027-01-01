package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.RevealDrawnCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "40K", collectorNumber = "127")
public class InquisitorEisenhorn extends Card {

    public InquisitorEisenhorn() {
        CreateTokenEffect cherubael = CreateTokenEffect.creature("Cherubael", 4, 4, CardColor.BLACK, CardSubtype.DEMON)
                .legendary().withKeywords(Keyword.FLYING);

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or
        // sorcery card this way, create Cherubael.
        addStaticEffect(RevealDrawnCardsEffect.mayRevealFirstEachTurn());
        addTrigger(Triggers.youRevealCardThisWay().withFilter(new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)))),
                cherubael);
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CreateTokenEffect.investigate(new EventValue()));
    }
}
