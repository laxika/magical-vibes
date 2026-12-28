package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.e.ElaborateFirecannon;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TectonicGiant.class, Forest.class, Shock.class, ElaborateFirecannon.class})
class TectonicGiantTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking can deal 3 damage to each opponent")
    void attackingDealsDamageToEachOpponent() {
        addReadyGiant();
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        declareAttackers(List.of(0));
        harness.handleListChoice(player1, "This creature deals 3 damage to each opponent.");
        harness.passBothPriorities();

        // 3 from the trigger plus 3 unblocked combat damage from the 3/4 Giant.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore - 6);
    }

    @Test
    @DisplayName("Attacking exiles the top two cards and grants play permission to the chosen card")
    void attackingExilesTopTwoAndGrantsChosenCardPermission() {
        addReadyGiant();
        Forest chosen = new Forest();
        Forest other = new Forest();
        harness.setLibrary(player1, List.of(chosen, other));

        declareAttackers(List.of(0));
        harness.handleListChoice(player1,
                "Exile the top two cards of your library. Choose one of them. Until the end of your next turn, you may play that card.");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CardPick.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosen, other);

        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(chosen.getId(), player1.getId());
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(other.getId());
    }

    @Test
    @DisplayName("An opponent's spell targeting it triggers the ability")
    void opponentSpellTargetingItTriggersAbility() {
        Permanent giant = addReadyGiant();
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, giant.getId());

        assertThat(gd.stack).hasSize(2);
        harness.handleListChoice(player1, "This creature deals 3 damage to each opponent.");
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore - 3);
    }

    @Test
    @DisplayName("An opponent's activated ability targeting it does not trigger the ability")
    void opponentAbilityTargetingItDoesNotTriggerAbility() {
        Permanent giant = addReadyGiant();
        harness.addToBattlefield(player2, new ElaborateFirecannon());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.activateAbility(player2, 0, null, giant.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The attack mode is announced before players can respond")
    void attackModeIsChosenBeforeResolution() {
        addReadyGiant();
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            assertThat(gd.interaction.isAwaitingInput()).isTrue();
            harness.handleListChoice(player1, "This creature deals 3 damage to each opponent.");
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
            harness.passBothPriorities();
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 3);
        });
    }

    @Test
    @DisplayName("The opponent-spell mode is announced before the trigger resolves")
    void opponentSpellModeIsChosenBeforeResolution() {
        Permanent giant = addReadyGiant();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.castInstant(player2, 0, giant.getId());
            assertThat(gd.interaction.isAwaitingInput()).isTrue();
            harness.handleListChoice(player1, "This creature deals 3 damage to each opponent.");
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
            harness.passBothPriorities();
            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 3);
        });
    }

    @Test
    @DisplayName("Its controller's spell does not trigger the ability")
    void ownSpellDoesNotTrigger() {
        Permanent giant = addReadyGiant();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, giant.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("With only one card in the library, that card can be chosen and played as a land")
    void singleLibraryCardCanBePlayed() {
        addReadyGiant();
        Forest land = new Forest();
        harness.setLibrary(player1, List.of(land));

        declareAttackers(List.of(0));
        harness.handleListChoice(player1,
                "Exile the top two cards of your library. Choose one of them. Until the end of your next turn, you may play that card.");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(land);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromExile(player1, land.getId());

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(land);
    }

    @Test
    @DisplayName("An empty library creates no card-choice prompt")
    void emptyLibraryDoesNotRequireCardChoice() {
        addReadyGiant();
        harness.setLibrary(player1, List.of());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.passBothPriorities();
            harness.handleListChoice(player1,
                    "Exile the top two cards of your library. Choose one of them. Until the end of your next turn, you may play that card.");

            assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
        });
    }

    @Test
    @DisplayName("The chosen card remains playable through the next turn and then expires")
    void playPermissionLastsUntilEndOfNextTurn() {
        addReadyGiant();
        Forest chosen = new Forest();
        Forest other = new Forest();
        harness.setLibrary(player1, List.of(chosen, other, new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        declareAttackers(List.of(0));
        harness.handleListChoice(player1,
                "Exile the top two cards of your library. Choose one of them. Until the end of your next turn, you may play that card.");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(chosen.getId(), player1.getId());
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(chosen.getId(), player1.getId());
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(chosen.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosen, other);
    }

    private Permanent addReadyGiant() {
        return addCreatureReady(player1, new TectonicGiant());
    }
}
