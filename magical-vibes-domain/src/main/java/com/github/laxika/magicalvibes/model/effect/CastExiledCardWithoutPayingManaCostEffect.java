package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.SpellFace;

import java.util.UUID;

/**
 * Casts an exiled card without paying its mana cost during the resolution of a spell or ability.
 * {@code grantHaste} grants haste until end of turn; {@code suspendHaste} grants haste for as long
 * as the same player controls the resulting permanent, and its player may play the card instead (CR 702.62a), as
 * {@code face}, the one they chose, or {@code null} while they have yet to.
 */
public record CastExiledCardWithoutPayingManaCostEffect(UUID exiledCardId, boolean grantHaste,
                                                        boolean suspendHaste, SpellFace face) implements CardEffect {
    public CastExiledCardWithoutPayingManaCostEffect(UUID exiledCardId) {
        this(exiledCardId, false, false);
    }

    public CastExiledCardWithoutPayingManaCostEffect(UUID exiledCardId, boolean grantHaste, boolean suspendHaste) {
        this(exiledCardId, grantHaste, suspendHaste, null);
    }

    /** Engine-built: this play, of the card as {@code chosen}. */
    public CastExiledCardWithoutPayingManaCostEffect as(SpellFace chosen) {
        return new CastExiledCardWithoutPayingManaCostEffect(exiledCardId, grantHaste, suspendHaste, chosen);
    }
}
