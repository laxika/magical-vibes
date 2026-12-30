package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "M20", collectorNumber = "89")
public class BloodForBones extends Card {

    public BloodForBones() {
        addCastingCost(SacrificePermanentCost.creature());
        addSpellEffect(PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                "a creature card"));
        addSpellEffect(PutCardsIntoHandEffect.fromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                "a creature card"));
    }
}
