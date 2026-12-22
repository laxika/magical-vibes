package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AinokTracker.class})
class AinokTrackerTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast face down for {3} and turned face up for its morph cost")
    void morphsFaceDownAndCanBeTurnedFaceUp() {
        harness.setHand(player1, List.of(new AinokTracker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent tracker = findPermanent(player1, "Ainok Tracker");
        assertThat(tracker.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        int trackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(tracker);
        harness.turnFaceUp(player1, trackerIndex);
        harness.passBothPriorities();

        assertThat(tracker.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("Can't be turned face up without red mana for its morph cost")
    void morphCannotBePaidWithOnlyColorlessMana() {
        Permanent tracker = faceDown(player1, new AinokTracker());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(tracker.isFaceDown()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Two face-down Trackers trade in combat because neither has first strike")
    void faceDownTrackersTradeInCombat() {
        faceDown(player1, new AinokTracker());
        faceDown(player2, new AinokTracker());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertNotOnBattlefield(player1, "Ainok Tracker");
        harness.assertNotOnBattlefield(player2, "Ainok Tracker");
        harness.assertInGraveyard(player1, "Ainok Tracker");
        harness.assertInGraveyard(player2, "Ainok Tracker");
    }

    @Test
    @DisplayName("Turned face up before combat, it kills a face-down blocker with first strike and takes no damage")
    void turningFaceUpBeforeCombatRestoresFirstStrike() {
        Permanent attacker = faceDown(player1, new AinokTracker());
        faceDown(player2, new AinokTracker());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.turnFaceUp(player1, 0);
        assertThat(attacker.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertOnBattlefield(player1, "Ainok Tracker");
        harness.assertInGraveyard(player2, "Ainok Tracker");
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("An attacker turned face up after blocks stays in combat and deals first-strike damage")
    void attackerTurnedFaceUpAfterBlocksHasFirstStrike() {
        Permanent attacker = faceDown(player1, new AinokTracker());
        faceDown(player2, new AinokTracker());

        declareAttackersAndPrepareBlockers(List.of(0));
        blockThenTurnFaceUp(player1);
        assertThat(attacker.isFaceDown()).isFalse();
        assertThat(attacker.isAttacking()).isTrue();
        resolveCombat();

        harness.assertOnBattlefield(player1, "Ainok Tracker");
        harness.assertInGraveyard(player2, "Ainok Tracker");
        harness.assertLife(player2, 20);
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A blocker turned face up after blocks stays in combat and deals first-strike damage")
    void blockerTurnedFaceUpAfterBlocksHasFirstStrike() {
        faceDown(player1, new AinokTracker());
        Permanent blocker = faceDown(player2, new AinokTracker());

        declareAttackersAndPrepareBlockers(List.of(0));
        blockThenTurnFaceUp(player2);
        assertThat(blocker.isFaceDown()).isFalse();
        assertThat(blocker.isBlocking()).isTrue();
        resolveCombat();

        harness.assertOnBattlefield(player2, "Ainok Tracker");
        harness.assertInGraveyard(player1, "Ainok Tracker");
        assertThat(blocker.getMarkedDamage()).isZero();
    }

    /** Blocks player1's attacker with player2's creature, then {@code player} turns their creature face up. */
    private void blockThenTurnFaceUp(Player player) {
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            harness.addMana(player, ManaColor.RED, 1);
            harness.addMana(player, ManaColor.COLORLESS, 4);
            harness.turnFaceUp(player, 0);
        });
    }
}
