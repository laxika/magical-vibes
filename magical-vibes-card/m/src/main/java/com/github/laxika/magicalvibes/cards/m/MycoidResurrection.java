package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCreatureCardsInGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "YLCI", collectorNumber = "26")
public class MycoidResurrection extends Card {

    public MycoidResurrection() {
        addSpellEffect(new PerpetuallyBoostCreatureCardsInGraveyardEffect());
        addSpellEffect(PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                "a creature card"));
    }
}
