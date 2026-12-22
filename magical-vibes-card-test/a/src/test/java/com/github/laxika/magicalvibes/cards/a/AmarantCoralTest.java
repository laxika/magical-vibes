package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(AmarantCoral.class)
class AmarantCoralTest extends BaseCardTest {

    @Test
    @DisplayName("Amarant Coral must attack each combat if able")
    void mustAttackWhenAble() {
        addCreatureReady(player1, new AmarantCoral());

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("Combat damage is dealt to each other opponent")
    void damagesEachOtherOpponent() {
        Player player3 = harness.addOpponent("Charlie");
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AmarantCoral());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(15);
        assertThat(gd.getLife(player3.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Amarant Coral does not have to attack while it has summoning sickness")
    void doesNotHaveToAttackWithSummoningSickness() {
        Permanent amarant = harness.addToBattlefieldAndReturn(player1, new AmarantCoral());

        declareAttackers(List.of());

        assertThat(amarant.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("Amarant Coral does not have to attack while it is tapped")
    void doesNotHaveToAttackWhenTapped() {
        Permanent amarant = addCreatureReady(player1, new AmarantCoral());
        amarant.tap();

        declareAttackers(List.of());

        assertThat(amarant.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("With a single opponent, the damaged opponent is not dealt damage again")
    void doesNotDamageTheDamagedOpponentAgain() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AmarantCoral());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.assertLife(player2, 15);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("When Amarant Coral dies in combat, each other opponent is dealt only the damage that trampled over")
    void dealsOnlyTrampleDamageAfterDyingInCombat() {
        Player player3 = harness.addOpponent("Charlie");
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AmarantCoral());
        Permanent blocker = addCreatureReady(player2, new AmarantCoral());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 4,
                player2.getId(), 1));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Amarant Coral");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
        harness.assertLife(player3, 19);
    }
}
