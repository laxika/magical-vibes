package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.ArmguardFamiliar;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FrostbitePyromental.class, ArmguardFamiliar.class})
class FrostbitePyromentalTest extends BaseCardTest {

    @Test
    @DisplayName("Draws two cards when it deals combat damage to a player")
    void drawsTwoOnCombatDamageToPlayer() {
        Permanent pyromental = addCreatureReady(player1, new FrostbitePyromental());
        pyromental.setAttacking(true);
        Card first = new ArmguardFamiliar();
        Card second = new ArmguardFamiliar();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of());
        harness.setLife(player2, 20);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Can attack the turn it comes under your control thanks to haste")
    void canAttackWithHaste() {
        Permanent pyromental = harness.addToBattlefieldAndReturn(player1, new FrostbitePyromental());
        pyromental.setSummoningSick(true);
        harness.setLibrary(player1, List.of(new ArmguardFamiliar(), new ArmguardFamiliar()));
        harness.setLife(player2, 20);

        declareAttackers(player1, List.of(0));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Sacrifices itself at the beginning of an opponent's end step too")
    void sacrificesAtEndStep() {
        harness.addToBattlefield(player1, new FrostbitePyromental());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Frostbite Pyromental");
        harness.assertInGraveyard(player1, "Frostbite Pyromental");
    }
}
