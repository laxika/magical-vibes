package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "LGN", collectorNumber = "64")
public class DarkSupplicant extends Card {

    public DarkSupplicant() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.of(3,
                                new PermanentHasSubtypePredicate(CardSubtype.CLERIC)),
                        new SearchLibraryEffect(new CardNamedPredicate("Scion of Darkness"),
                                LibrarySearchDestination.BATTLEFIELD).andOrIn(Zone.GRAVEYARD, Zone.HAND)
                ),
                "{T}, Sacrifice three Clerics: Search your graveyard, hand, and/or library for a card "
                        + "named Scion of Darkness and put it onto the battlefield. If you search your "
                        + "library this way, shuffle."
        ));
    }
}
