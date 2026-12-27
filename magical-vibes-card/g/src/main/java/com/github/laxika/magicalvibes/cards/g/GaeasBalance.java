package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "77")
public class GaeasBalance extends Card {

    public GaeasBalance() {
        addCastingCost(SacrificePermanentCost.of(5, new PermanentIsLandPredicate()));
        // One search for a land card of each basic land type; the found lands enter together.
        addSpellEffect(new SearchLibraryEffect(landCard(CardSubtype.PLAINS), LibrarySearchDestination.BATTLEFIELD)
                .andFor(landCard(CardSubtype.ISLAND), landCard(CardSubtype.SWAMP), landCard(CardSubtype.MOUNTAIN),
                        landCard(CardSubtype.FOREST)));
    }

    private static CardPredicate landCard(CardSubtype basicLandType) {
        return new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.LAND), new CardSubtypePredicate(basicLandType)));
    }
}
