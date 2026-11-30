package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;

import java.util.UUID;

/**
 * The copy effect whose exiles a "target card exiled with this" reader reads, pinned on an ability a copy keeps through
 * "except it has this ability": the kept ability counts as printed on the object (CR 607.1a, 707.9a), so it stays linked
 * to the exile ability it was linked to before the copy, not to the exiles of the copy's own abilities. An unpinned
 * reader reads under the copy effect supplying its card's abilities ({@code Card.getCopyScopeId()}).
 *
 * @param copyScopeId the copy effect the kept ability came from; {@code null} for the object's printed abilities
 */
public record LinkedCopyScope(UUID copyScopeId) {

    /**
     * The copy effect whose exiles a reader of {@code readingCard}'s abilities reads: {@code linked}'s for a kept
     * ability, else the one supplying {@code readingCard}'s abilities ({@code null} for none).
     */
    public static UUID readingScope(LinkedCopyScope linked, Card readingCard) {
        if (linked != null) {
            return linked.copyScopeId();
        }
        return readingCard == null ? null : readingCard.getCopyScopeId();
    }
}
