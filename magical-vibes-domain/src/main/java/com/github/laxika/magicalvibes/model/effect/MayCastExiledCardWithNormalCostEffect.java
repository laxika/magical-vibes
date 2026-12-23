package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.UUID;

/**
 * Internal pending-choice marker for a normal-cost spell cast from exile. {@code spellFilter}, when set, is what the
 * spell cast must be ("an artifact spell"): only a face it admits may be cast, each face judged by its own
 * characteristics (CR 601.3e, 712.8c, 716.3a). {@code play} says the card may be played, not only cast ("you may play
 * that card"), so a nonland card may be played as its land back face (CR 712.9).
 */
public record MayCastExiledCardWithNormalCostEffect(UUID offerGroupId,
                                                    boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                                    boolean anyManaType,
                                                    DynamicAmount genericCostReduction,
                                                    CardPredicate spellFilter,
                                                    boolean play)
        implements CardEffect {

    public MayCastExiledCardWithNormalCostEffect(UUID offerGroupId,
                                                  boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                                  boolean anyManaType, DynamicAmount genericCostReduction,
                                                  CardPredicate spellFilter) {
        this(offerGroupId, putOnBottomOfOwnersLibraryInsteadOfGraveyard, anyManaType, genericCostReduction,
                spellFilter, false);
    }

    /** "You may play that card": the card may be cast for its mana cost or played as a land. */
    public static MayCastExiledCardWithNormalCostEffect toPlay() {
        return new MayCastExiledCardWithNormalCostEffect(UUID.randomUUID(), false, false, null, null, true);
    }

    public MayCastExiledCardWithNormalCostEffect(UUID offerGroupId,
                                                  boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                                  boolean anyManaType, DynamicAmount genericCostReduction) {
        this(offerGroupId, putOnBottomOfOwnersLibraryInsteadOfGraveyard, anyManaType, genericCostReduction, null);
    }

    /** Creates the source-linked variant, which returns the spell to the bottom of its owner's library. */
    public MayCastExiledCardWithNormalCostEffect(UUID offerGroupId) {
        this(offerGroupId, true, false, null);
    }

    public MayCastExiledCardWithNormalCostEffect(UUID offerGroupId,
                                                  boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard) {
        this(offerGroupId, putOnBottomOfOwnersLibraryInsteadOfGraveyard, false, null);
    }

    public MayCastExiledCardWithNormalCostEffect(UUID offerGroupId,
                                                  boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                                  boolean anyManaType) {
        this(offerGroupId, putOnBottomOfOwnersLibraryInsteadOfGraveyard, anyManaType, null);
    }
}
