package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CivicStalwart;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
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

@CardUsed({AzoriusKnightArbiter.class, CivicStalwart.class, TurnToFrog.class})
class AzoriusKnightArbiterTest extends BaseCardTest {

    @Test
    @DisplayName("Azorius Knight-Arbiter can't be blocked")
    void cannotBeBlocked() {
        addCreatureReady(player2, new AzoriusKnightArbiter());
        addCreatureReady(player1, new AzoriusKnightArbiter());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Vigilance keeps Azorius Knight-Arbiter untapped when it attacks")
    void vigilanceKeepsAttackerUntapped() {
        Permanent attacker = addCreatureReady(player1, new AzoriusKnightArbiter());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("After losing all abilities, Azorius Knight-Arbiter taps to attack and can be blocked")
    void losingAbilitiesRemovesVigilanceAndEvasion() {
        Permanent attacker = addCreatureReady(player1, new AzoriusKnightArbiter());
        Permanent blocker = addCreatureReady(player2, new AzoriusKnightArbiter());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, attacker.getId());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThat(attacker.isTapped()).isTrue();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Azorius Knight-Arbiter can block a creature without evasion")
    void canBlock() {
        addCreatureReady(player1, new CivicStalwart());
        Permanent blocker = addCreatureReady(player2, new AzoriusKnightArbiter());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }
}
