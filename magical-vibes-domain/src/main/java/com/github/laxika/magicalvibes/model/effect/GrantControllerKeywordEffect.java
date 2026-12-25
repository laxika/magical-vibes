package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Keyword;

/**
 * Static effect: the permanent's controller — the player, not the permanent — has {@code keyword}.
 * Read by {@code GameQueryService.playerHasShroud} / {@code playerHasHexproof} while the source is
 * on that player's battlefield (True Believer, Ivory Mask; Leyline of Sanctity, Witchbane Orb,
 * Shalai, Spirit of the Hearth).
 * Floated on a player by a resolution ({@link GrantStaticEffectToPlayerEffect}: "you gain hexproof until end of turn"),
 * that player has it.
 * <p>
 * Only the keywords a player can have are meaningful here: {@link Keyword#SHROUD} and {@link Keyword#HEXPROOF}, the two
 * "can't be the target of" qualities, and {@link Keyword#FLYING} (Sarah's Wings), which prevents damage from creatures
 * without flying ({@code GameQueryService.playerHasFlying}). A keyword that
 * only a permanent can carry would be silently inert, so it is rejected at construction.
 */
public record GrantControllerKeywordEffect(Keyword keyword) implements CardEffect {

    public GrantControllerKeywordEffect {
        if (keyword != Keyword.SHROUD && keyword != Keyword.HEXPROOF && keyword != Keyword.FLYING) {
            throw new IllegalArgumentException(
                    "GrantControllerKeywordEffect supports only SHROUD, HEXPROOF and FLYING, got " + keyword);
        }
    }
}
