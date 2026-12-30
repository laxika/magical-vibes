package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EonFrolicker.class, JaceBeleren.class, Shock.class})
class EonFrolickerTest extends BaseCardTest {

    @Test
    @DisplayName("When cast, gives the target opponent an extra turn and protects you and your planeswalkers")
    void castEtbGrantsExtraTurnAndProtection() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 3);
        castEon(player2.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(extraTurnPlayers(gd)).containsExactly(player2.getId());
        assertThat(gqs.protectionRules().playerHasProtectionFromOpponents(gd, player1.getId(), player2.getId())).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromOpponents(gd, jace, player2.getId())).isTrue();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
        assertThatThrownBy(() -> harness.castInstant(player2, 0, jace.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("The protection ends at the controller's next turn")
    void protectionEndsAtNextTurn() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new JaceBeleren());
        castEon(player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);

        assertThat(gqs.protectionRules().playerHasProtectionFromOpponents(gd, player1.getId(), player2.getId())).isFalse();
    }

    @Test
    @DisplayName("An Eon Frolicker that was not cast does not create the extra turn effect")
    void etbWithoutCastingDoesNotTrigger() {
        harness.enterBattlefieldAndReturn(player1, new EonFrolicker());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.extraTurns).isEmpty();
        assertThat(gqs.protectionRules().playerHasProtectionFromOpponents(gd, player1.getId(), player2.getId())).isFalse();
    }

    @Test
    @DisplayName("The ETB cannot target its controller")
    void cannotTargetController() {
        harness.setHand(player1, List.of(new EonFrolicker()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("opponent");
    }

    @Test
    @DisplayName("Planeswalkers entering after the trigger resolves do not gain protection")
    void laterPlaneswalkerDoesNotGainProtection() {
        castEon(player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 3);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, jace.getId());

        assertThat(jace.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("A protected planeswalker retains protection after changing controller")
    void protectionStaysWithPlaneswalkerAfterControlChange() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 3);
        castEon(player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        gd.playerBattlefields.get(player1.getId()).remove(jace);
        gd.playerBattlefields.get(player2.getId()).add(jace);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, jace.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("Protection persists after Eon Frolicker leaves the battlefield")
    void protectionDoesNotDependOnSourceRemaining() {
        castEon(player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId())
                .removeIf(permanent -> permanent.getCard() instanceof EonFrolicker);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
        assertThat(extraTurnPlayers(gd)).containsExactly(player2.getId());
    }

    @Test
    @DisplayName("Protection from the opponent does not prevent the controller's own spells")
    void ownSpellCanTargetProtectedPlayer() {
        castEon(player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player1.getId());

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Protection prevents combat damage to the player and their planeswalker")
    void opponentCombatDamageIsPrevented() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 3);
        castEon(player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.setLife(player1, 20);

        Permanent playerAttacker = harness.addToBattlefieldAndReturn(player2, new EonFrolicker());
        playerAttacker.setSummoningSick(false);
        playerAttacker.setAttacking(true);
        playerAttacker.setAttackTarget(player1.getId());
        Permanent planeswalkerAttacker = harness.addToBattlefieldAndReturn(player2, new EonFrolicker());
        planeswalkerAttacker.setSummoningSick(false);
        planeswalkerAttacker.setAttacking(true);
        planeswalkerAttacker.setAttackTarget(jace.getId());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();

        harness.assertLife(player1, 20);
        assertThat(jace.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY))
                .isEqualTo(3);
        harness.assertOnBattlefield(player1, "Jace Beleren");
    }
    private void castEon(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new EonFrolicker()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0, targetId);
    }
}
