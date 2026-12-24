package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.p.PygmyRazorback;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HollowWarrior.class, PygmyRazorback.class, Humility.class})
class HollowWarriorTest extends BaseCardTest {

    @Test
    @DisplayName("Taps another untapped creature its controller controls to attack")
    void tapsAnotherCreatureToAttack() {
        Permanent warrior = addCreatureReady(player1, new HollowWarrior());
        Permanent support = addCreatureReady(player1, new PygmyRazorback());

        declareAttackers(player1, List.of(0));

        assertThat(warrior.isTapped()).isTrue();
        assertThat(support.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Another creature declared as an attacker can't pay its attack cost")
    void cannotUseAnotherDeclaredAttackerToPay() {
        addCreatureReady(player1, new HollowWarrior());
        addCreatureReady(player1, new PygmyRazorback());

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough untapped creatures to attack");
    }

    @Test
    @DisplayName("Is not offered as an attacker without another untapped creature")
    void cannotAttackWithoutAnotherUntappedCreature() {
        addCreatureReady(player1, new HollowWarrior());

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("A tapped creature can't pay its attack cost")
    void cannotAttackWithOnlyTappedCreatureToPay() {
        addCreatureReady(player1, new HollowWarrior());
        Permanent support = addCreatureReady(player1, new PygmyRazorback());
        support.tap();

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Taps another untapped creature its controller controls to block")
    void tapsAnotherCreatureToBlock() {
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        attacker.setAttacking(true);
        Permanent warrior = addCreatureReady(player2, new HollowWarrior());
        Permanent support = addCreatureReady(player2, new PygmyRazorback());

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(warrior.isBlocking()).isTrue();
        assertThat(support.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Is not offered as a blocker without another untapped creature")
    void cannotBlockWithoutAnotherUntappedCreature() {
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        attacker.setAttacking(true);
        addCreatureReady(player2, new HollowWarrior());

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid blocker index");
    }

    @Test
    @DisplayName("Another creature declared as a blocker can't pay its block cost")
    void cannotUseAnotherDeclaredBlockerToPay() {
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        attacker.setAttacking(true);
        addCreatureReady(player2, new HollowWarrior());
        addCreatureReady(player2, new PygmyRazorback());

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough untapped creatures to block");
    }

    @Test
    @DisplayName("A tapped creature can't pay its block cost")
    void cannotBlockWithOnlyTappedCreatureToPay() {
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        attacker.setAttacking(true);
        addCreatureReady(player2, new HollowWarrior());
        Permanent support = addCreatureReady(player2, new PygmyRazorback());
        support.tap();

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid blocker index");
    }

    @Test
    @DisplayName("A summoning-sick creature can be tapped to pay the attack cost")
    void canTapASummoningSickCreatureToAttack() {
        Permanent warrior = addCreatureReady(player1, new HollowWarrior());
        Permanent support = harness.addToBattlefieldAndReturn(player1, new PygmyRazorback());
        support.setSummoningSick(true);

        declareAttackers(player1, List.of(0));

        assertThat(warrior.isTapped()).isTrue();
        assertThat(support.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Two Warriors need a separate creature each to pay their attack costs")
    void twoWarriorsNeedSeparateCreaturesToPayTheirAttackCosts() {
        addCreatureReady(player1, new HollowWarrior());
        addCreatureReady(player1, new HollowWarrior());
        addCreatureReady(player1, new PygmyRazorback());

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough untapped creatures to attack");
    }

    @Test
    @DisplayName("A creature declared as an attacker earlier this combat can't pay the block cost")
    void cannotTapACreaturePreviouslyDeclaredAsAnAttackerThisCombatToBlock() {
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        attacker.setAttacking(true);
        addCreatureReady(player2, new HollowWarrior());
        Permanent support = addCreatureReady(player2, new PygmyRazorback());
        support.setAttacking(true);
        CombatHistoryFixtures.creatureAttacked(gd, support);
        support.setAttacking(false);
        support.untap();

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(support.isTapped()).isFalse();
    }

    @Test
    @CardUsed(Humility.class)
    @DisplayName("Losing all abilities removes the attack cost")
    void losingAllAbilitiesRemovesTheAttackTapCost() {
        harness.addToBattlefieldAndReturn(player1, new Humility());
        Permanent warrior = addCreatureReady(player1, new HollowWarrior());

        declareAttackers(player1, List.of(1));

        assertThat(warrior.isTapped()).isTrue();
    }

    @Test
    @CardUsed(Humility.class)
    @DisplayName("Losing all abilities removes the block cost")
    void losingAllAbilitiesRemovesTheBlockTapCost() {
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        attacker.setAttacking(true);
        harness.addToBattlefieldAndReturn(player2, new Humility());
        Permanent warrior = addCreatureReady(player2, new HollowWarrior());

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));

        assertThat(warrior.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Attacks alongside another attacker by tapping a third creature that isn't attacking")
    void tapsACreatureThatIsNotAttackingWhenAnotherCreatureAttacksToo() {
        Permanent warrior = addCreatureReady(player1, new HollowWarrior());
        Permanent attacker = addCreatureReady(player1, new PygmyRazorback());
        Permanent support = addCreatureReady(player1, new PygmyRazorback());

        declareAttackers(player1, List.of(0, 1));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), warrior.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), attacker.getId())).isTrue();
        assertThat(support.isTapped()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), support.getId())).isFalse();
    }
}
