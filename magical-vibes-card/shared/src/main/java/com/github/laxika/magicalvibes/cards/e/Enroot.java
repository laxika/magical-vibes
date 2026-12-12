package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

/** Enroot, the prepare spell of Carnivorous Cultivator // Enroot (FRA 100). */
public class Enroot extends Card {

    public Enroot() {
        // Search your library for a land card, put it into your graveyard, then shuffle.
        addSpellEffect(new SearchLibraryEffect(new CardTypePredicate(CardType.LAND), LibrarySearchDestination.GRAVEYARD));
    }
}
