package com.github.laxika.magicalvibes.model.effect;

/**
 * Internal may-ability marker for casting one exiled card with a generic cost reduction. {@code castAsOtherFace} is
 * the face already chosen when the cast paused to choose X: whether it is the card's other face (an Adventure or a
 * modal double-faced card's back face), or {@code null} when no face is chosen yet.
 * {@code putOnBottomOfOwnersLibraryInsteadOfGraveyard} is the paused cast's "put it on the bottom of its owner's
 * library instead of anywhere else", kept for the resumed cast.
 */
public record MayCastExiledCardWithCostReductionEffect(int genericCostReduction, Boolean castAsOtherFace,
                                                       boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard)
        implements CardEffect {

    public MayCastExiledCardWithCostReductionEffect {
        if (genericCostReduction < 1) {
            throw new IllegalArgumentException("genericCostReduction must be positive");
        }
    }

    public MayCastExiledCardWithCostReductionEffect(int genericCostReduction) {
        this(genericCostReduction, null, false);
    }
}
