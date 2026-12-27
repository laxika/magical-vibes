package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

public class ClaimTerritory extends Card {

    public ClaimTerritory() {
        addSpellEffect(new SearchLibraryEffect(new Fixed(2), CardPredicateUtils.basicLand(CardSubtype.FOREST),
                LibrarySearchDestination.BATTLEFIELD_TAPPED).withOthersTo(LibrarySearchDestination.HAND));
    }
}
