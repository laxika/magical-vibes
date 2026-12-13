package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TomikOrzhovLawmage.class, JaceBeleren.class, GrizzlyBears.class, LlanowarElves.class})
class TomikOrzhovLawmageTest extends BaseCardTest {

    @Nested
    @DisplayName("Granted planeswalker attack limit")
    class AttackLimit {

        @Test
        @DisplayName("No more than one creature can attack a planeswalker Tomik's controller controls")
        void limitsAttacksAgainstOwnPlaneswalker() {
            harness.addToBattlefield(player2, new TomikOrzhovLawmage());
            Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
            addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new LlanowarElves());

            assertThatThrownBy(() -> declare(player1, Map.of(0, jace.getId(), 1, jace.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No more than 1 creature can attack");
        }

        @Test
        @DisplayName("One creature may attack the planeswalker while another attacks its controller")
        void allowsOneAttackerOnPlaneswalker() {
            harness.addToBattlefield(player2, new TomikOrzhovLawmage());
            Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
            addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new LlanowarElves());

            assertThatCode(() -> declare(player1, Map.of(0, jace.getId(), 1, player2.getId())))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Does not limit attacks against an opponent's planeswalker")
        void doesNotProtectOpponentsPlaneswalker() {
            harness.addToBattlefield(player1, new TomikOrzhovLawmage());
            Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
            addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new LlanowarElves());

            assertThatCode(() -> declare(player1, Map.of(1, jace.getId(), 2, jace.getId())))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Without Tomik, several creatures can attack the planeswalker")
        void noLimitWithoutTomik() {
            Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
            addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new LlanowarElves());

            assertThatCode(() -> declare(player1, Map.of(0, jace.getId(), 1, jace.getId())))
                    .doesNotThrowAnyException();
        }

        private void declare(Player player, Map<Integer, UUID> attackTargets) {
            harness.forceActivePlayer(player);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.clearPriorityPassed();
            harness.beginAttackerDeclarationInput();
            gs.declareAttackers(gd, player, List.copyOf(attackTargets.keySet()), attackTargets);
        }
    }

    @Nested
    @DisplayName("Tap ability")
    class TapAbility {

        @Test
        @DisplayName("Target creature with a +1/+1 counter gains flying until end of turn")
        void grantsFlyingUntilEndOfTurn() {
            addCreatureReady(player1, new TomikOrzhovLawmage());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            harness.activateAbility(player1, 0, 0, null, bears.getId());
            harness.passBothPriorities();

            assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();

            harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

            assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        }

        @Test
        @DisplayName("Cannot target a creature without a +1/+1 counter")
        void cannotTargetCreatureWithoutCounter() {
            addCreatureReady(player1, new TomikOrzhovLawmage());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
