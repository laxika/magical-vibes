package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WAR", collectorNumber = "206")
public class Neoform extends Card {

    public Neoform() {
        addCastingCost(SacrificePermanentCost.creature().trackingManaValue());
        addSpellEffect(new SearchLibraryEffect(
                new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.KEEP_IN_LIBRARY,
                new ManaValueBound(true, 1),
                false));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay())
                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
