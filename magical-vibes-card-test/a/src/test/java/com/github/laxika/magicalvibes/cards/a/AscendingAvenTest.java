package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.t.TrickeryCharm;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AscendingAven.class, GrizzlyBears.class, AirElemental.class, TrickeryCharm.class, Humility.class})
class AscendingAvenTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast face down for {3} and turned face up for {2}{U}")
    void morphsFaceDownAndCanBeTurnedFaceUp() {
        harness.setHand(player1, List.of(new AscendingAven()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent aven = findPermanent(player1, "Ascending Aven");
        assertThat(aven.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aven));
        harness.passBothPriorities();

        assertThat(aven.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("Can't block a creature without flying")
    void cannotBlockNonFlyingCreature() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);

        addCreatureReady(player2, new AscendingAven());

        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can only block creatures with flying");
    }

    @Test
    @DisplayName("Can block a creature with flying")
    void canBlockFlyingCreature() {
        Permanent attacker = addCreatureReady(player1, new AirElemental());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new AscendingAven());

        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Can block a creature that gained flying this turn")
    void canBlockCreatureThatGainedFlying() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new AscendingAven());

        harness.setHand(player1, List.of(new TrickeryCharm()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, 0, attacker.getId());
        harness.passBothPriorities();

        attacker.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Can block a creature without flying after losing all abilities")
    void losingAllAbilitiesRemovesBlockingRestriction() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new AscendingAven());
        harness.addToBattlefield(player2, new Humility());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("While face down, can block a creature without flying")
    void faceDownMorphCanBlockNonFlyingCreature() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);

        Permanent blocker = faceDown(player2, new AscendingAven());

        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("While face down, can't block a creature with flying")
    void faceDownMorphCannotBlockFlyingCreature() {
        Permanent attacker = addCreatureReady(player1, new AscendingAven());
        attacker.setAttacking(true);
        Permanent blocker = faceDown(player2, new AscendingAven());

        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("Turned face up without using the stack, it can't block a face-down creature without flying")
    void turningFaceUpRestoresBlockingRestriction() {
        Permanent attacker = faceDown(player1, new AscendingAven());
        attacker.setAttacking(true);
        Permanent blocker = faceDown(player2, new AscendingAven());

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.turnFaceUp(player2, 0);

        assertThat(blocker.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can only block creatures with flying");
    }

    @Test
    @DisplayName("Can't be turned face up for three mana without blue")
    void morphCostRequiresBlueMana() {
        Permanent aven = faceDown(player1, new AscendingAven());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(aven.isFaceDown()).isTrue();
        assertThat(gd.stack).isEmpty();
    }
}
