package com.github.laxika.magicalvibes.model.rules;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The blocks a {@link TurnHistory} records: each creature that blocked an attacking creature, whether it was declared
 * as a blocker (CR 509.1, the band-mates it became blocking with them included, CR 702.22h), an effect made it block,
 * or it entered the battlefield blocking ({@link BlockEvent.Kind#ENTERED_BLOCKING}). An attacker an effect made
 * blocked with no creature blocking it (CR 509.1h) was blocked by no creature, so it is not here.
 *
 * <p>Blocks are kept by permanent id, so they still answer after combat ends or either creature leaves the
 * battlefield. Each block's creatures were controlled, as it happened, by its event's attacking and defending player.
 */
public final class BlockHistory {

    private BlockHistory() {
    }

    /**
     * One block.
     *
     * @param blockerId           the blocking creature
     * @param attackerId          the attacking creature it blocked
     * @param blockerControllerId the blocking creature's controller as it blocked
     * @param attackerControllerId the attacking creature's controller as it was blocked
     * @param enteredBlocking     whether the blocking creature entered the battlefield blocking
     * @param blocker             the blocking creature's characteristics as it blocked, or {@code null}
     * @param attacker            the attacking creature's characteristics as it was blocked, or {@code null}
     */
    public record Block(UUID blockerId, UUID attackerId, UUID blockerControllerId, UUID attackerControllerId,
                        boolean enteredBlocking, BlockEvent.Combatant blocker, BlockEvent.Combatant attacker) {
    }

    /** Every block, oldest first. */
    public static Stream<Block> blocks(TurnHistory history) {
        return history.events(BlockEvent.class).flatMap(event -> event.blocks().stream()
                .map(block -> new Block(block.blockerId(), block.attackerId(), event.defendingPlayerId(),
                        event.attackingPlayerId(), event.kind() == BlockEvent.Kind.ENTERED_BLOCKING, block.blocker(),
                        block.attacker())));
    }

    /** The attacking creatures {@code blockerId} blocked, in the order it blocked them. */
    public static Set<UUID> attackersBlockedBy(TurnHistory history, UUID blockerId) {
        if (blockerId == null) {
            return Set.of();
        }
        return blocks(history).filter(block -> blockerId.equals(block.blockerId())).map(Block::attackerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Whether {@code creatureId} blocked a creature; one put onto the battlefield blocking didn't (CR 509.4). */
    public static boolean blocked(TurnHistory history, UUID creatureId) {
        return creatureId != null && blocks(history)
                .anyMatch(block -> !block.enteredBlocking() && creatureId.equals(block.blockerId()));
    }

    /** Whether {@code attackerId} was blocked by a creature. */
    public static boolean wasBlocked(TurnHistory history, UUID attackerId) {
        return attackerId != null && blocks(history).anyMatch(block -> attackerId.equals(block.attackerId()));
    }

    /** Whether {@code creatureId} entered the battlefield blocking. */
    public static boolean enteredBlocking(TurnHistory history, UUID creatureId) {
        return creatureId != null && blocks(history)
                .anyMatch(block -> block.enteredBlocking() && creatureId.equals(block.blockerId()));
    }

    /** The creatures {@code creatureId} blocked or was blocked by, in the order of the blocks. */
    public static Set<UUID> combatOpponents(TurnHistory history, UUID creatureId) {
        if (creatureId == null) {
            return Set.of();
        }
        Set<UUID> opponents = new LinkedHashSet<>();
        blocks(history).forEach(block -> {
            if (creatureId.equals(block.blockerId())) {
                opponents.add(block.attackerId());
            }
            if (creatureId.equals(block.attackerId())) {
                opponents.add(block.blockerId());
            }
        });
        return opponents;
    }

    /** Whether {@code creatureId} blocked or was blocked by a creature. */
    public static boolean blockedOrWasBlocked(TurnHistory history, UUID creatureId) {
        return blocked(history, creatureId) || wasBlocked(history, creatureId);
    }

    /**
     * Whether {@code creatureId} blocked or was blocked by a creature whose characteristics, as that block happened,
     * match {@code filter}: the creature's characteristics then, not now, so it still answers after the creature changed
     * or left the battlefield.
     */
    public static boolean blockedOrWasBlockedBy(TurnHistory history, UUID creatureId,
                                                Predicate<BlockEvent.Combatant> filter) {
        if (creatureId == null) {
            return false;
        }
        return blocks(history).anyMatch(block -> {
            BlockEvent.Combatant opponent = creatureId.equals(block.blockerId()) ? block.attacker()
                    : creatureId.equals(block.attackerId()) ? block.blocker() : null;
            return opponent != null && filter.test(opponent);
        });
    }

    /**
     * Who controlled {@code opponentId} when it last blocked or was blocked by {@code creatureId}, or {@code null} if
     * they never were in a block together.
     */
    public static UUID combatOpponentController(TurnHistory history, UUID creatureId, UUID opponentId) {
        if (creatureId == null || opponentId == null) {
            return null;
        }
        UUID controllerId = null;
        for (Block block : blocks(history).toList()) {
            if (creatureId.equals(block.blockerId()) && opponentId.equals(block.attackerId())) {
                controllerId = block.attackerControllerId();
            } else if (creatureId.equals(block.attackerId()) && opponentId.equals(block.blockerId())) {
                controllerId = block.blockerControllerId();
            }
        }
        return controllerId;
    }
}
