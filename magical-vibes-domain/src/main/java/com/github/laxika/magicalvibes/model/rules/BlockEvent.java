package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Creatures blocked or became blocked, or attackers turned out unblocked: the events "whenever this creature blocks",
 * "becomes blocked", "attacks and isn't blocked" and the other block abilities trigger on (CR 509.3, 509.1h). One
 * declaration of blockers, or one block an effect makes, is one occurrence (CR 603.2c).
 *
 * @param kind               how the blocks came to be, which decides which block abilities the occurrence is
 * @param attackingPlayerId  the controller of the attacking creatures
 * @param defendingPlayerId  the controller of the blocking creatures
 * @param blocks             each blocking creature and the attacker it blocks, in declaration order
 * @param blockedAttackerIds the attackers that became blocked, in declaration order (a band's other members with them,
 *                           CR 702.22h)
 * @param unblockedAttackerIds the attackers no creature blocks, after a declaration
 * @param newlyBlocked       whether the attackers weren't blocked before ({@link Kind#ENTERED_BLOCKING})
 * @param blockerWasBlocking whether the blocker an effect made block was already blocking ({@link Kind#EFFECT})
 */
public record BlockEvent(Kind kind, UUID attackingPlayerId, UUID defendingPlayerId, List<Block> blocks,
                         List<UUID> blockedAttackerIds, List<UUID> unblockedAttackerIds, boolean newlyBlocked,
                         boolean blockerWasBlocking) implements RulesEvent {

    public BlockEvent {
        Objects.requireNonNull(kind, "kind");
        blocks = List.copyOf(blocks);
        blockedAttackerIds = List.copyOf(blockedAttackerIds);
        unblockedAttackerIds = List.copyOf(unblockedAttackerIds);
    }

    @Override
    public BlockEvent deepCopy() {
        return this;
    }

    /**
     * A blocking creature and the attacking creature it blocks, each with its characteristics as the block happened
     * ({@code null} where the event doesn't say).
     *
     * @param blockerId the blocking creature
     * @param attackerId the attacking creature it blocks
     * @param blocker   the blocking creature's characteristics as it blocked
     * @param attacker  the attacking creature's characteristics as it was blocked
     */
    public record Block(UUID blockerId, UUID attackerId, Combatant blocker, Combatant attacker) {

        /** A block whose creatures' characteristics the event doesn't say. */
        public Block(UUID blockerId, UUID attackerId) {
            this(blockerId, attackerId, null, null);
        }
    }

    /**
     * A creature's characteristics as it blocked or was blocked, which "blocked or was blocked by a Zombie this turn"
     * and "blocked or was blocked by a green creature this turn" read after combat ends or the creature leaves.
     *
     * @param subtypes   its subtypes then
     * @param colors     its colors then
     * @param changeling whether it had changeling then, so was every creature type (CR 702.73a)
     */
    public record Combatant(Set<CardSubtype> subtypes, Set<CardColor> colors, boolean changeling) {

        public Combatant {
            subtypes = subtypes == null ? Set.of() : Set.copyOf(subtypes);
            colors = colors == null ? Set.of() : Set.copyOf(colors);
        }

        /** Whether it had {@code subtype}: one of its subtypes, or a creature type when it had changeling. */
        public boolean hasSubtype(CardSubtype subtype) {
            return subtypes.contains(subtype) || changeling && subtype != null && subtype.isCreatureType();
        }
    }

    /** How the blocks came to be. */
    public enum Kind {
        /** The defending player declared blockers (CR 509.1): every block ability, then the unblocked attackers'. */
        DECLARED,
        /** No creature could block: every attacker is unblocked. */
        NONE_DECLARED,
        /** An effect made a creature block an attacker. */
        EFFECT,
        /**
         * A creature entered the battlefield blocking an attacker: it didn't block (CR 509.3a), but the attacker became
         * blocked by it (CR 509.3c, 509.3d).
         */
        ENTERED_BLOCKING,
        /** An effect made an attacker blocked with no creature blocking it (CR 509.1h). */
        WITHOUT_BLOCKERS
    }
}
