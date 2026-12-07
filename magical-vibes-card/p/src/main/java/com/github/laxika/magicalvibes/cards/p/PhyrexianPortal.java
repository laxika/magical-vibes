package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPileDisposition;
import com.github.laxika.magicalvibes.model.condition.CardsInLibraryAtLeast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardsAndSeparateEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "ALL", collectorNumber = "126")
@CardRegistration(set = "ME2", collectorNumber = "217")
public class PhyrexianPortal extends Card {

    public PhyrexianPortal() {
        // {3}: If your library has ten or more cards in it, target opponent looks at the top ten cards
        // of your library and separates them into two face-down piles. Exile one of those piles. Search
        // the other pile for a card, put it into your hand, then shuffle the rest of that pile into
        // your library.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(new ConditionalEffect(new CardsInLibraryAtLeast(10),
                        new RevealTopCardsAndSeparateEffect(10, CardPileDisposition.SEARCH_ONE_TO_HAND,
                                false, true, true))),
                "{3}: If your library has ten or more cards in it, target opponent looks at the top ten "
                        + "cards of your library and separates them into two face-down piles. Exile one of "
                        + "those piles. Search the other pile for a card, put it into your hand, then "
                        + "shuffle the rest of that pile into your library.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent"
                )
        ));
    }
}
