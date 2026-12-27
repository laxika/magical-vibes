package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "227")
public class LureOfPrey extends Card {

    public LureOfPrey() {
        setCastCondition(Conditions.anOpponent(Conditions.castSpellThisTurn(new CardTypePredicate(CardType.CREATURE))));
        addSpellEffect(new MayEffect(PutCardsOntoBattlefieldEffect.fromYourHand(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardColorPredicate(CardColor.GREEN))),
                "a green creature card"),
                "Put a green creature card from your hand onto the battlefield?"));
    }
}
