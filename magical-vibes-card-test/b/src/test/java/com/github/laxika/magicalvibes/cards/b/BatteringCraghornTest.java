package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.w.WirewoodElf;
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

@CardUsed({BatteringCraghorn.class, WirewoodElf.class})
class BatteringCraghornTest extends BaseCardTest {

    @Test
    @DisplayName("First strike kills a 1/2 blocker before it deals combat damage")
    void firstStrikeKillsBlockerBeforeItDealsCombatDamage() {
        Permanent craghorn = addCreatureReady(player1, new BatteringCraghorn());
        craghorn.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new WirewoodElf());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        harness.assertOnBattlefield(player1, "Battering Craghorn");
        harness.assertInGraveyard(player2, "Wirewood Elf");
    }

    @Test
    @DisplayName("Can be cast face down for {3} and turned face up for {1}{R}{R}")
    void morphsFaceDownAndCanBeTurnedFaceUp() {
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent craghorn = findPermanent(player1, "Battering Craghorn");
        assertThat(craghorn.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int craghornIndex = gd.playerBattlefields.get(player1.getId()).indexOf(craghorn);
        harness.turnFaceUp(player1, craghornIndex);
        harness.passBothPriorities();

        assertThat(craghorn.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("A face-down Craghorn has no first strike and dies to a face-up one")
    void faceDownCraghornDoesNotHaveFirstStrike() {
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent attacker = findPermanent(player1, "Battering Craghorn");
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new BatteringCraghorn());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        resolveCombat();

        harness.assertInGraveyard(player1, "Battering Craghorn");
        harness.assertOnBattlefield(player2, "Battering Craghorn");
    }

    @Test
    @DisplayName("Turned face up before combat, it has first strike")
    void turningFaceUpRestoresFirstStrikeForCombat() {
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent craghorn = findPermanent(player1, "Battering Craghorn");
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, 0);
        assertThat(craghorn.isFaceDown()).isFalse();

        craghorn.setSummoningSick(false);
        craghorn.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new WirewoodElf());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        resolveCombat();

        harness.assertOnBattlefield(player1, "Battering Craghorn");
        harness.assertInGraveyard(player2, "Wirewood Elf");
    }

    @Test
    @DisplayName("Colorless mana can't pay the red part of the morph cost")
    void genericManaCannotPayTheRedMorphRequirement() {
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent craghorn = findPermanent(player1, "Battering Craghorn");
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(craghorn.isFaceDown()).isTrue();
        harness.assertOnBattlefield(player1, "Battering Craghorn");
    }

    @Test
    @DisplayName("An attacker turned face up after blocks deals first-strike damage and takes none")
    void attackerTurnedFaceUpAfterBlocksHasFirstStrike() {
        Permanent attacker = faceDown(player1, new BatteringCraghorn());
        faceDown(player2, new BatteringCraghorn());

        declareAttackersAndPrepareBlockers(List.of(0));
        blockThenTurnFaceUp(player1);
        assertThat(attacker.isFaceDown()).isFalse();
        assertThat(attacker.isAttacking()).isTrue();
        resolveCombat();

        harness.assertOnBattlefield(player1, "Battering Craghorn");
        harness.assertInGraveyard(player2, "Battering Craghorn");
        harness.assertLife(player2, 20);
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A blocker turned face up on the opponent's turn deals first-strike damage and takes none")
    void blockerTurnedFaceUpAfterBlocksHasFirstStrike() {
        faceDown(player1, new BatteringCraghorn());
        Permanent blocker = faceDown(player2, new BatteringCraghorn());

        declareAttackersAndPrepareBlockers(List.of(0));
        blockThenTurnFaceUp(player2);
        assertThat(blocker.isFaceDown()).isFalse();
        assertThat(blocker.isBlocking()).isTrue();
        resolveCombat();

        harness.assertOnBattlefield(player2, "Battering Craghorn");
        harness.assertInGraveyard(player1, "Battering Craghorn");
        assertThat(blocker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Turned face up with 1 damage marked on it, it dies because its toughness is 1")
    void turningFaceUpWithDamageMarkedKillsIt() {
        Permanent craghorn = faceDown(player1, new BatteringCraghorn());
        craghorn.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Battering Craghorn");

        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, 0);

        harness.assertNotOnBattlefield(player1, "Battering Craghorn");
        harness.assertInGraveyard(player1, "Battering Craghorn");
    }

    /** Blocks player1's attacker with player2's creature, then {@code player} turns their creature face up. */
    private void blockThenTurnFaceUp(Player player) {
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            harness.addMana(player, ManaColor.RED, 2);
            harness.addMana(player, ManaColor.COLORLESS, 1);
            harness.turnFaceUp(player, 0);
            assertThat(gd.stack).isEmpty();
        });
    }
}
