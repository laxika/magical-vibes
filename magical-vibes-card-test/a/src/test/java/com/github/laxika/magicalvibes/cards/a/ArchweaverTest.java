package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.t.TowerDrake;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Archweaver.class, TowerDrake.class})
class ArchweaverTest extends BaseCardTest {

    @Test
    @DisplayName("Reach lets it block a creature with flying")
    void reachAllowsBlockingFlyingAttacker() {
        addCreatureReady(player1, new TowerDrake());
        Permanent archweaver = addCreatureReady(player2, new Archweaver());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(archweaver.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Trample lets damage beyond lethal be assigned to the defending player")
    void trampleDealsExcessDamageToDefendingPlayer() {
        Permanent blocker = attackIntoTowerDrake();

        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 1,
                player2.getId(), 4
        ));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        harness.assertInGraveyard(player2, "Tower Drake");
        harness.assertOnBattlefield(player1, "Archweaver");
    }

    @Test
    @DisplayName("Can't assign trample damage to the defending player without assigning lethal damage to the blocker")
    void trampleRequiresLethalDamageToBlocker() {
        Permanent blocker = attackIntoTowerDrake();

        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 0,
                player2.getId(), 5
        ))).hasMessageContaining("must assign at least 1 damage");

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.assertOnBattlefield(player2, "Tower Drake");
    }

    @Test
    @DisplayName("Its controller may assign all of its trample damage to the blocker")
    void trampleDamageMayAllBeAssignedToBlocker() {
        Permanent blocker = attackIntoTowerDrake();

        harness.handleCombatDamageAssigned(player1, 0, Map.of(blocker.getId(), 5));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        harness.assertInGraveyard(player2, "Tower Drake");
    }

    /** Attacks with Archweaver, blocks with Tower Drake and stops at the damage assignment. */
    private Permanent attackIntoTowerDrake() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new Archweaver());
        Permanent blocker = addCreatureReady(player2, new TowerDrake());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        return blocker;
    }
}
