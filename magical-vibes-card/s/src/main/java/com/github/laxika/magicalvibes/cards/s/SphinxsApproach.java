package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.AllOfCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "41")
public class SphinxsApproach extends Card {

    public SphinxsApproach() {
        // Draw two cards.
        addSpellEffect(new DrawCardEffect(2));
        // Then you may exile this spell and four cards named Sphinx's Approach from your graveyard. If you do,
        // search your library for a Sphinx creature card, put it onto the battlefield, then shuffle.
        addSpellEffect(UnlessPaysEffect.youMayPay(
                AllOfCost.of(
                        new ExileCardsCost(Subjects.sourceObjectCard()),
                        new ExileCardsFromGraveyardCost(4, null, new CardNamedPredicate("Sphinx's Approach"))),
                new SearchLibraryEffect(
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardSubtypePredicate(CardSubtype.SPHINX))),
                        LibrarySearchDestination.BATTLEFIELD)));
    }
}
