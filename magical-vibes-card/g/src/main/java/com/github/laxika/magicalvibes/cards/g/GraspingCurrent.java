package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "XLN", collectorNumber = "282")
public class GraspingCurrent extends Card {

    public GraspingCurrent() {
        // Return up to two target creatures to their owner's hand.
        target(TargetFilters.creature(), 0, 2).addSpellEffect(ReturnToHandEffect.target());

        // Search your library and/or graveyard for a card named Jace, Ingenious Mind-Mage,
        // reveal it, and put it into your hand. If you searched your library this way, shuffle.
        addSpellEffect(new SearchLibraryEffect(
                new CardNamedPredicate("Jace, Ingenious Mind-Mage")).andOrIn(Zone.GRAVEYARD));
    }
}
