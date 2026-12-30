package com.github.laxika.magicalvibes.model.effect;

/**
 * "Reorder your graveyard as you choose": the controller puts their whole graveyard into any
 * order. A graveyard with fewer than two cards has nothing to order and resolves without a
 * decision.
 *
 * @param atRandom "reorder your graveyard at random": put into a random order instead
 */
public record ReorderControllerGraveyardEffect(boolean atRandom) implements CardEffect {

    /** "Reorder your graveyard as you choose." */
    public ReorderControllerGraveyardEffect() {
        this(false);
    }
}
