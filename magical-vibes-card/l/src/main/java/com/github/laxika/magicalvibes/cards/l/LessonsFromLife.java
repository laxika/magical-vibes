package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "TMT", collectorNumber = "155")
public class LessonsFromLife extends Card {

    public LessonsFromLife() {
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield tapped?"));
    }
}
