package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Mindslaver.class, Ornithopter.class})
class MindslaverTest extends BaseCardTest {

    private void advanceTurn(Player activePlayer) {
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(activePlayer, TurnStep.PRECOMBAT_MAIN);
    }

    /** Player1 activates Mindslaver at {@code target}, and the game reaches player2's next precombat main phase. */
    private void controlPlayer2sTurnTargeting(Player target) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        advanceTurn(player2);
    }

    /** Puts {@code card} onto {@code player}'s battlefield, able to tap, and returns its battlefield index. */
    private int addUntappable(Player player, Card card) {
        harness.addToBattlefield(player, card);
        Permanent permanent = findPermanent(player, card.getName());
        permanent.setSummoningSick(false);
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    // ===== Activation and delayed effect =====

    @Test
    @DisplayName("Activating Mindslaver sets pending turn control")
    void activationSetsPendingControl() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        UUID opponentId = player2.getId();
        harness.activateAbility(player1, 0, null, opponentId);
        harness.passBothPriorities();

        assertThat(gd.pendingTurnControl()).containsEntry(opponentId, player1.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Mindslaver goes to graveyard after activation (sacrifice cost)")
    void sacrificeGoesToGraveyard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        UUID opponentId = player2.getId();
        harness.activateAbility(player1, 0, null, opponentId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Mindslaver");
        harness.assertInGraveyard(player1, "Mindslaver");
    }

    // ===== Turn control activation =====

    @Test
    @DisplayName("Mind control activates when controlled player's turn begins")
    void turnControlActivatesOnOpponentTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        UUID opponentId = player2.getId();
        harness.activateAbility(player1, 0, null, opponentId);
        harness.passBothPriorities();

        // Advance to opponent's turn
        advanceTurn(player2);

        assertThat(gd.activePlayerId).isEqualTo(opponentId);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(opponentId);
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());
        // Pending control should be consumed
        assertThat(gd.pendingTurnControl()).isEmpty();
    }

    // ===== Controller can act for controlled player =====

    @Test
    @DisplayName("Controller can pass priority on behalf of controlled player")
    void controllerCanPassPriority() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        // Advance to opponent's turn
        advanceTurn(player2);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());

        // Controller (player1) passes priority — acts as controlled player (player2)
        // Since player2 is active player with priority, controller's pass maps to player2
        gs.passPriority(gd, player1);
        // player1 also passes as themselves (non-active player)
        gs.passPriority(gd, player1);
        // If we got here without error, the controller successfully passed priority for the controlled player
    }

    @Test
    @DisplayName("Controller can play cards from controlled player's hand")
    void controllerCanPlayControlledPlayerCards() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        // Advance to player2's turn
        advanceTurn(player2);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());

        // Set player2's hand AFTER turn advancement (draw step adds cards)
        Card testCard = new Ornithopter();
        harness.setHand(player2, List.of(testCard));

        // Controller (player1) casts from controlled player's hand
        // Ornithopter costs {0}, so no mana needed
        gs.playCard(gd, player1, 0, 0, null, null);
        harness.passBothPriorities();

        // The creature should be on player2's battlefield (controlled player's resources)
        harness.assertOnBattlefield(player2, "Ornithopter");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    // ===== Turn control deactivation =====

    @Test
    @DisplayName("Mind control ends when controlled turn ends")
    void turnControlEndsAtTurnEnd() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        // Advance to player2's turn (mind control activates)
        advanceTurn(player2);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());

        // Advance past the controlled turn to player1's turn
        advanceTurn(player1);

        // Mind control should be cleared
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.mindControllerPlayerId()).isNull();
    }

    // ===== Targeting and timing =====

    @Test
    @DisplayName("Can target self with Mindslaver (per rulings, does nothing meaningful)")
    void canTargetSelf() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        UUID selfId = player1.getId();
        harness.activateAbility(player1, 0, null, selfId);
        harness.passBothPriorities();

        assertThat(gd.pendingTurnControl()).containsEntry(selfId, player1.getId());
    }

    @Test
    @DisplayName("Can activate Mindslaver at instant speed (no sorcery restriction)")
    void canActivateAtInstantSpeed() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        UUID opponentId = player2.getId();
        harness.activateAbility(player1, 0, null, opponentId);
        harness.passBothPriorities();

        assertThat(gd.pendingTurnControl()).containsEntry(opponentId, player1.getId());
    }

    @Test
    @DisplayName("Sacrifice and mana are paid before Mindslaver's ability resolves")
    void activationPaysCostsImmediately() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, player2.getId());

        harness.assertNotOnBattlefield(player1, "Mindslaver");
        harness.assertInGraveyard(player1, "Mindslaver");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.pendingTurnControl()).isEmpty();

        harness.passBothPriorities();
        assertThat(gd.pendingTurnControl()).containsEntry(player2.getId(), player1.getId());
    }

    @Test
    @DisplayName("Tapped Mindslaver cannot pay its tap cost")
    void cannotActivateWhileTapped() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        findPermanent(player1, "Mindslaver").tap();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Mindslaver");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingTurnControl()).isEmpty();
    }

    @Test
    @DisplayName("Mindslaver cannot activate with only three mana")
    void cannotActivateWithoutEnoughMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Mindslaver");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingTurnControl()).isEmpty();
    }

    @Test
    @DisplayName("Activation during the target's turn controls their following turn")
    void activationDuringTargetTurnWaitsForNextTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.pendingTurnControl()).containsEntry(player2.getId(), player1.getId());
        advanceTurn(player1);
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(gd.pendingTurnControl()).containsEntry(player2.getId(), player1.getId());
        advanceTurn(player2);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());
        assertThat(gd.pendingTurnControl()).isEmpty();
    }

    @Test
    @DisplayName("Controlled player cannot choose to cast a spell themselves")
    void controlledPlayerCannotCastIndependently() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        advanceTurn(player2);
        harness.setHand(player2, List.of(new Ornithopter()));

        assertThatThrownBy(() -> gs.playCard(gd, player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(ThinkTwice.class)
    @DisplayName("Controlled player cannot choose to flash back a spell themselves")
    void controlledPlayerCannotFlashBackIndependently() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        advanceTurn(player2);
        harness.setGraveyard(player2, List.of(new ThinkTwice()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player2, "Think Twice");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(ProdigalSorcerer.class)
    @DisplayName("Controlled player cannot choose to activate an ability themselves")
    void controlledPlayerCannotActivateIndependently() {
        controlPlayer2sTurnTargeting(player2);
        int sorcerer = addUntappable(player2, new ProdigalSorcerer());

        assertThatThrownBy(() -> gs.activateAbility(gd, player2, sorcerer, 0, null, player1.getId(), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(findPermanent(player2, "Prodigal Sorcerer").isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Controlled player cannot pass priority themselves")
    void controlledPlayerCannotPassIndependently() {
        controlPlayer2sTurnTargeting(player2);
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player2.getId());

        assertThatThrownBy(() -> gs.passPriority(gd, player2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.priorityPassedBy).isEmpty();
        assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
    }

    @Test
    @CardUsed(Forest.class)
    @DisplayName("Controlled player cannot choose to tap a land for mana themselves")
    void controlledPlayerCannotTapForManaIndependently() {
        controlPlayer2sTurnTargeting(player2);
        int forest = addUntappable(player2, new Forest());

        assertThatThrownBy(() -> gs.tapPermanent(gd, player2, forest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.playerBattlefields.get(player2.getId()).get(forest).isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ProdigalSorcerer.class, Forest.class})
    @DisplayName("Controller activates abilities and taps lands of the controlled player with that player's resources")
    void controllerActsWithControlledPlayersPermanents() {
        controlPlayer2sTurnTargeting(player2);
        int ownForest = addUntappable(player1, new Forest());
        int forest = addUntappable(player2, new Forest());
        int sorcerer = addUntappable(player2, new ProdigalSorcerer());

        gs.tapPermanent(gd, player1, forest);
        gs.activateAbility(gd, player1, sorcerer, 0, null, player1.getId(), null);

        assertThat(gd.playerBattlefields.get(player2.getId()).get(forest).isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId()).get(ownForest).isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(findPermanent(player2, "Prodigal Sorcerer").isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player2.getId());
    }

    @Test
    @CardUsed(Forest.class)
    @DisplayName("Controller holding priority as themselves taps their own land")
    void controllerWithOwnPriorityTapsOwnLand() {
        controlPlayer2sTurnTargeting(player2);
        int ownForest = addUntappable(player1, new Forest());
        int forest = addUntappable(player2, new Forest());
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> gs.passPriority(gd, player1));
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player1.getId());

        gs.tapPermanent(gd, player1, ownForest);

        assertThat(gd.playerBattlefields.get(player1.getId()).get(ownForest).isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player2.getId()).get(forest).isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A player who controls their own turn with Mindslaver still casts their own spells")
    void selfControlChangesNothing() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mindslaver());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        advanceTurn(player2);
        advanceTurn(player1);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player1.getId());
        harness.setHand(player1, List.of(new Ornithopter()));

        gs.playCard(gd, player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ornithopter");
    }
}
