package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardFromLibraryByTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "FRA", collectorNumber = "26")
public class CruelCalculations extends Card {

    public CruelCalculations() {
        // Draw X cards, where X is the number of cards that were put into target player's graveyard
        // from their library this turn.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(new DrawCardEffect(new CardsPutIntoGraveyardFromLibraryByTargetPlayerThisTurn()));
    }
}
