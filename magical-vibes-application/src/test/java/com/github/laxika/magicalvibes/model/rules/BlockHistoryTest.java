package com.github.laxika.magicalvibes.model.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BlockHistoryTest {

    private final UUID attackingPlayer = UUID.randomUUID();
    private final UUID defendingPlayer = UUID.randomUUID();
    private final UUID attacker = UUID.randomUUID();
    private final UUID otherAttacker = UUID.randomUUID();
    private final UUID blocker = UUID.randomUUID();

    @Test
    @DisplayName("A declared block makes the blocker one that blocked and the attacker one that was blocked")
    void declaredBlock() {
        TurnHistory history = TurnHistory.EMPTY.append(block(BlockEvent.Kind.DECLARED, blocker, attacker),
                attackingPlayer);

        assertThat(BlockHistory.attackersBlockedBy(history, blocker)).containsExactly(attacker);
        assertThat(BlockHistory.blocked(history, blocker)).isTrue();
        assertThat(BlockHistory.blocked(history, attacker)).isFalse();
        assertThat(BlockHistory.wasBlocked(history, attacker)).isTrue();
        assertThat(BlockHistory.wasBlocked(history, blocker)).isFalse();
        assertThat(BlockHistory.combatOpponents(history, attacker)).containsExactly(blocker);
        assertThat(BlockHistory.combatOpponents(history, blocker)).containsExactly(attacker);
        assertThat(BlockHistory.enteredBlocking(history, blocker)).isFalse();
    }

    @Test
    @DisplayName("Blocks from several combats and effects add up; a creature put onto the battlefield blocking is marked")
    void blocksAcrossCombats() {
        UUID token = UUID.randomUUID();
        TurnHistory history = TurnHistory.EMPTY
                .append(block(BlockEvent.Kind.DECLARED, blocker, attacker), attackingPlayer)
                .append(block(BlockEvent.Kind.EFFECT, blocker, otherAttacker), attackingPlayer)
                .append(block(BlockEvent.Kind.ENTERED_BLOCKING, token, attacker), attackingPlayer);

        assertThat(BlockHistory.attackersBlockedBy(history, blocker)).containsExactly(attacker, otherAttacker);
        assertThat(BlockHistory.combatOpponents(history, attacker)).containsExactly(blocker, token);
        assertThat(BlockHistory.enteredBlocking(history, token)).isTrue();
        assertThat(BlockHistory.enteredBlocking(history, blocker)).isFalse();
    }

    @Test
    @DisplayName("An attacker made blocked with no creature blocking it wasn't blocked by a creature")
    void blockedWithoutBlockers() {
        TurnHistory history = TurnHistory.EMPTY.append(new BlockEvent(BlockEvent.Kind.WITHOUT_BLOCKERS,
                attackingPlayer, null, List.of(), List.of(attacker), List.of(), true, false), attackingPlayer);

        assertThat(BlockHistory.wasBlocked(history, attacker)).isFalse();
        assertThat(BlockHistory.blockedOrWasBlocked(history, attacker)).isFalse();
    }

    @Test
    @DisplayName("A combat opponent's controller is its controller as the block happened")
    void combatOpponentController() {
        TurnHistory history = TurnHistory.EMPTY.append(block(BlockEvent.Kind.DECLARED, blocker, attacker),
                attackingPlayer);

        assertThat(BlockHistory.combatOpponentController(history, blocker, attacker)).isEqualTo(attackingPlayer);
        assertThat(BlockHistory.combatOpponentController(history, attacker, blocker)).isEqualTo(defendingPlayer);
        assertThat(BlockHistory.combatOpponentController(history, blocker, otherAttacker)).isNull();
    }

    private BlockEvent block(BlockEvent.Kind kind, UUID blockerId, UUID attackerId) {
        return new BlockEvent(kind, attackingPlayer, defendingPlayer, List.of(new BlockEvent.Block(blockerId,
                attackerId)), List.of(attackerId), List.of(), true, false);
    }
}
