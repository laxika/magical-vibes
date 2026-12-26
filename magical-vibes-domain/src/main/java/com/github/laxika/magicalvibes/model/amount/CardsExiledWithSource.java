package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/** The number of cards exiled with the source permanent or planar card now; a token exiled with it is no card (CR 108.2b). */
public record CardsExiledWithSource(CardPredicate filter) implements DynamicAmount {

    public CardsExiledWithSource() {
        this(null);
    }
}
