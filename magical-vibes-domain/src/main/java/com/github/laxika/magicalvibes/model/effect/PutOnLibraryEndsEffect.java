package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.UUID;

/**
 * Internal resolution step: the spells and permanents whose owners have chosen the top or the bottom of their library
 * go there, all at once (CR 101.4, 608.2e). Inserted once the last owner has chosen
 * ({@link PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffect}); never put on a card.
 *
 * @param topIds    what goes on top: permanent ids, and for spells the id they are targeted by
 * @param bottomIds what goes on the bottom, named the same way
 */
public record PutOnLibraryEndsEffect(List<UUID> topIds, List<UUID> bottomIds) implements CardEffect {

    public PutOnLibraryEndsEffect {
        topIds = List.copyOf(topIds);
        bottomIds = List.copyOf(bottomIds);
    }
}
