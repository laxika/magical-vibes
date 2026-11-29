package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "GTC", collectorNumber = "217")
public class CoercedConfession extends Card {

    public CoercedConfession() {
        // Target player mills four cards. You draw a card for each creature card put into their
        // graveyard this way.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(new MillEffect(4, Subjects.targetPlayer()))
                .addSpellEffect(new DrawCardEffect(
                        AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.CREATURE))));
    }
}
