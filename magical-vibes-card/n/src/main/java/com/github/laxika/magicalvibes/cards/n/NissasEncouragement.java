package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;

@CardRegistration(set = "HOU", collectorNumber = "203")
public class NissasEncouragement extends Card {

    public NissasEncouragement() {
        // Search your library and graveyard for a card named Forest, a card named Brambleweft
        // Behemoth, and a card named Nissa, Genesis Mage. Reveal those cards, put them into your
        // hand, then shuffle.
        addSpellEffect(new SearchLibraryEffect(new CardNamedPredicate("Forest")).andFor(
                new CardNamedPredicate("Brambleweft Behemoth"),
                new CardNamedPredicate("Nissa, Genesis Mage")).inLibraryAndGraveyard());
    }
}
