package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.g.GoblinBrigand;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LethalVapors.class, GoblinBrigand.class})
class LethalVaporsTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys every creature as it enters")
    void destroysEnteringCreature() {
        harness.addToBattlefield(player1, new LethalVapors());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new GoblinBrigand(), "{1}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Goblin Brigand");
    }

    @Test
    @DisplayName("Does not destroy a noncreature permanent as it enters")
    void leavesEnteringNoncreaturePermanentAlone() {
        harness.addToBattlefield(player1, new LethalVapors());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new LethalVapors(), "{2}{B}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Lethal Vapors");
    }

    @Test
    @DisplayName("Any player may destroy the enchantment and skip their next turn")
    void anyPlayerMayDestroyItAndSkipTheirNextTurn() {
        Permanent vapors = harness.addToBattlefieldAndReturn(player1, new LethalVapors());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Lethal Vapors");
        assertThat(vapors).isNotIn(gd.playerBattlefields.get(player1.getId()));
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isEqualTo(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();

        advanceTurn(player2);
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isZero();
    }

    @Test
    @DisplayName("Destroys creatures entering under its controller's control too")
    void destroysControllersEnteringCreature() {
        harness.addToBattlefield(player1, new LethalVapors());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new GoblinBrigand(), "{1}{R}");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Goblin Brigand");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Goblin Brigand");
        harness.assertNotOnBattlefield(player1, "Goblin Brigand");
    }

    @Test
    @DisplayName("Each stacked activation skips a separate turn even after the source is destroyed")
    void stackedActivationsSkipSuccessiveTurns() {
        harness.addToBattlefield(player1, new LethalVapors());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateAbility(player2, 0, null, null);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Lethal Vapors");
        harness.passBothPriorities();

        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isEqualTo(2);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();
        advanceTurn(player1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isEqualTo(1);
        advanceTurn(player1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isZero();
        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Removing Lethal Vapors in response does not stop an already triggered destruction")
    void enteringCreatureStillDiesAfterVaporsIsDestroyed() {
        harness.addToBattlefield(player1, new LethalVapors());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new GoblinBrigand(), "{1}{R}");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Goblin Brigand");

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Lethal Vapors");
        harness.assertOnBattlefield(player1, "Goblin Brigand");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Goblin Brigand");
        harness.assertNotOnBattlefield(player1, "Goblin Brigand");
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isZero();
    }

    private void advanceTurn(Player expectedActivePlayer) {
        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(expectedActivePlayer, TurnStep.PRECOMBAT_MAIN);
    }
}
