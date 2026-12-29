package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;


@CardRegistration(set = "ZNR", collectorNumber = "92")
public class BloodBeckoning extends Card {

    public BloodBeckoning() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        addStaticEffect(new KickerEffect("{3}"));
        targetWhenKicked(
                new GraveyardCardPredicateTargetFilter(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                1, 1, 2, 2)
                .addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).atLeast(new Fixed(1))));
    }
}
