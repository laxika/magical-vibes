package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

public class NestingInstinct extends Card {

    public NestingInstinct() {
        addSpellEffect(new SeekLibraryEffect(1, new CardTypePredicate(CardType.LAND),
                LibrarySearchDestination.BATTLEFIELD));
    }
}
