package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GoblinRaider;
import com.github.laxika.magicalvibes.cards.s.ShivanGorge;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Antagonism.class, ShivanGorge.class})
class AntagonismTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 2 damage to the player whose end step it is when no opponent was damaged")
    void damagesEndStepPlayerWhenNoOpponentWasDamaged() {
        harness.addToBattlefield(player1, new Antagonism());

        advanceToEndStep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Deals 2 damage to its controller on their end step when no opponent was damaged")
    void damagesControllerOnOwnEndStepWhenNoOpponentWasDamaged() {
        harness.addToBattlefield(player1, new Antagonism());

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Checks the end-step player's opponents rather than the enchantment controller's opponents")
    void checksEndStepPlayersOpponents() {
        harness.addToBattlefield(player1, new Antagonism());
        harness.addToBattlefield(player2, new ShivanGorge());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 3);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        advanceToEndStep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Checks whether an opponent was damaged when the trigger resolves")
    void damageAfterTriggerIsPutOnStackPreventsDamage() {
        harness.addToBattlefield(player1, new Antagonism());
        harness.addToBattlefield(player2, new ShivanGorge());

        advanceToEndStep(player2);

        harness.addMana(player2, ManaColor.RED, 3);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Counts damage dealt earlier in the turn before Antagonism entered the battlefield")
    void damageBeforeAntagonismEnteredBattlefieldPreventsDamage() {
        harness.addToBattlefield(player2, new ShivanGorge());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 3);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        harness.addToBattlefield(player1, new Antagonism());
        advanceToEndStep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Damage to the end-step player does not satisfy the opponent-damage condition")
    void damageToEndStepPlayerDoesNotPreventDamage() {
        harness.addToBattlefield(player1, new Antagonism());
        harness.addToBattlefield(player1, new ShivanGorge());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        advanceToEndStep(player2);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Multiple Antagonisms each damage the end-step player")
    void multipleAntagonismsEachDealDamage() {
        harness.addToBattlefield(player1, new Antagonism());
        harness.addToBattlefield(player2, new Antagonism());

        advanceToEndStep(player2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 16);
    }

    @Test
    @CardUsed({ArcLightning.class, GoblinRaider.class})
    @DisplayName("Damage dealt only to an opponent's creature doesn't count as damage to that opponent")
    void damageToOpponentsCreatureDoesNotPreventDamage() {
        harness.addToBattlefield(player1, new Antagonism());
        Permanent raider = harness.addToBattlefieldAndReturn(player1, new GoblinRaider());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ArcLightning()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castSorcery(player2, 0, Map.of(raider.getId(), 3));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Goblin Raider");

        advanceToEndStep(player2);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Damage dealt to an opponent during the previous turn doesn't count")
    void damageDuringPreviousTurnDoesNotPreventDamage() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new Antagonism());
        harness.addToBattlefield(player2, new ShivanGorge());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 3);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        advanceToEndStep(player1);
        harness.passBothPriorities();
        harness.assertLife(player1, 17);

        harness.passUntil(player2, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed(Disenchant.class)
    @DisplayName("Destroying Antagonism in response to its trigger doesn't stop the damage")
    void stillDealsDamageAfterLeavingTheBattlefield() {
        Permanent antagonism = harness.addToBattlefieldAndReturn(player1, new Antagonism());
        harness.setHand(player2, List.of(new Disenchant()));

        advanceToEndStep(player2);
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player2, 0, antagonism.getId());
        harness.assertInGraveyard(player1, "Antagonism");
        harness.assertLife(player2, 20);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(activePlayer, TurnStep.END_STEP);
    }
}
