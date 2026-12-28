package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.b.BraveTheElements;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GreaterGargadon;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.q.QuenchableFire;
import com.github.laxika.magicalvibes.cards.r.ReassemblingSkeleton;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SmokyLoungeMistySalon;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.v.VengefulReaper;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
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

        assertThat(WaitingEffects.turnControl(gd)).containsEntry(opponentId, player1.getId());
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
        assertThat(WaitingEffects.turnControl(gd)).isEmpty();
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
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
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

        assertThat(WaitingEffects.turnControl(gd)).containsEntry(selfId, player1.getId());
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

        assertThat(WaitingEffects.turnControl(gd)).containsEntry(opponentId, player1.getId());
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
        assertThat(WaitingEffects.turnControl(gd)).isEmpty();

        harness.passBothPriorities();
        assertThat(WaitingEffects.turnControl(gd)).containsEntry(player2.getId(), player1.getId());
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
        assertThat(WaitingEffects.turnControl(gd)).isEmpty();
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
        assertThat(WaitingEffects.turnControl(gd)).isEmpty();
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
        assertThat(WaitingEffects.turnControl(gd)).containsEntry(player2.getId(), player1.getId());
        advanceTurn(player1);
        assertThat(gd.mindControlledPlayerId()).isNull();
        assertThat(WaitingEffects.turnControl(gd)).containsEntry(player2.getId(), player1.getId());
        advanceTurn(player2);
        assertThat(gd.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.mindControllerPlayerId()).isEqualTo(player1.getId());
        assertThat(WaitingEffects.turnControl(gd)).isEmpty();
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

        assertThatThrownBy(() -> gs.playCard(gd, player2, CastRequest.forCard(0).xValue(0).build()))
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

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player2, CastRequest.forCard(0).build()))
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

        assertThatThrownBy(() -> gs.activateAbility(gd, player2, sorcerer, null, 0, null, player1.getId(), null, null, null, null))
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

        assertThatThrownBy(() -> gs.tapPermanent(gd, player2, forest, null))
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

        gs.tapPermanent(gd, player1, forest, null);
        gs.activateAbility(gd, player1, sorcerer, null, 0, null, player1.getId(), null, null, null, null);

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

        gs.tapPermanent(gd, player1, ownForest, null);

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

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ornithopter");
    }

    @Test
    @CardUsed(ReassemblingSkeleton.class)
    @DisplayName("Controlled player cannot choose to activate an ability of a card in their graveyard themselves")
    void controlledPlayerCannotActivateGraveyardAbilityIndependently() {
        controlPlayer2sTurnTargeting(player2);
        harness.setGraveyard(player2, List.of(new ReassemblingSkeleton()));
        harness.addMana(player2, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> gs.activateGraveyardAbility(gd, player2, 0, 0, null, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        harness.assertInGraveyard(player2, "Reassembling Skeleton");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(GreaterGargadon.class)
    @DisplayName("Controlled player cannot choose to activate an ability of a card in their hand themselves")
    void controlledPlayerCannotActivateHandAbilityIndependently() {
        controlPlayer2sTurnTargeting(player2);
        harness.setHand(player2, List.of(new GreaterGargadon()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> gs.activateHandAbility(gd, player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @CardUsed({GreaterGargadon.class, Forest.class})
    @DisplayName("Controller suspends a card from the controlled hand, and the controlled player cannot activate its exile ability themselves")
    void controlledPlayerCannotActivateExiledAbilityIndependently() {
        controlPlayer2sTurnTargeting(player2);
        GreaterGargadon gargadon = new GreaterGargadon();
        harness.setHand(player2, List.of(gargadon));
        harness.addMana(player2, ManaColor.RED, 1);
        addUntappable(player2, new Forest());

        gs.activateHandAbility(gd, player1, 0, 0, null, null);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThatThrownBy(() -> gs.activateExiledAbility(gd, player2, gargadon.getId(), 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(VengefulReaper.class)
    @DisplayName("Controlled player cannot choose to foretell a card themselves")
    void controlledPlayerCannotForetellIndependently() {
        controlPlayer2sTurnTargeting(player2);
        harness.setHand(player2, List.of(new VengefulReaper()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> gs.foretellCard(gd, player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed(SmokyLoungeMistySalon.class)
    @DisplayName("Controlled player cannot choose to unlock a Room door themselves")
    void controlledPlayerCannotUnlockRoomDoorIndependently() {
        controlPlayer2sTurnTargeting(player2);
        Permanent room = harness.addToBattlefieldAndReturn(player2, new SmokyLoungeMistySalon());
        int roomIndex = gd.playerBattlefields.get(player2.getId()).indexOf(room);
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> gs.unlockRoomDoor(gd, player2, roomIndex, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(room.isRoomDoorUnlocked(1)).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(4);
    }

    @Test
    @CardUsed({CrucibleOfWorlds.class, Forest.class})
    @DisplayName("Controlled player cannot choose to play a land from their graveyard themselves")
    void controlledPlayerCannotPlayGraveyardLandIndependently() {
        controlPlayer2sTurnTargeting(player2);
        harness.addToBattlefield(player2, new CrucibleOfWorlds());
        Forest forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));

        assertThatThrownBy(() -> gs.playGraveyardLand(gd, player2, forest.getId(), 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        harness.assertInGraveyard(player2, "Forest");
        harness.assertNotOnBattlefield(player2, "Forest");
    }

    @Test
    @CardUsed(LeoninArbiter.class)
    @DisplayName("Controlled player cannot pay the Leonin Arbiter search tax themselves")
    void controlledPlayerCannotPaySearchTaxIndependently() {
        controlPlayer2sTurnTargeting(player2);
        harness.addToBattlefield(player1, new LeoninArbiter());
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> gs.paySearchTax(gd, player2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.turnRecords.paidSearchTaxPermanentIds.get(player2.getId())).isNullOrEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed(LeoninArbiter.class)
    @DisplayName("Controller pays the Leonin Arbiter search tax for the controlled player with that player's mana")
    void controllerPaysSearchTaxForControlledPlayer() {
        controlPlayer2sTurnTargeting(player2);
        harness.addToBattlefield(player1, new LeoninArbiter());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        gs.paySearchTax(gd, player1);

        assertThat(gd.turnRecords.paidSearchTaxPermanentIds.get(player2.getId())).hasSize(1);
        assertThat(gd.turnRecords.paidSearchTaxPermanentIds.get(player1.getId())).isNullOrEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    /** Player1 casts Quenchable Fire at player2, then takes control of player2's next turn with Mindslaver. */
    private QuenchableFire burnPlayer2ThenControlTheirTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        QuenchableFire fire = new QuenchableFire();
        harness.setHand(player1, List.of(fire));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();
        controlPlayer2sTurnTargeting(player2);
        return fire;
    }

    @Test
    @CardUsed(QuenchableFire.class)
    @DisplayName("Controlled player cannot pay a delayed trigger's cost themselves")
    void controlledPlayerCannotPayDelayedTriggerCostIndependently() {
        QuenchableFire fire = burnPlayer2ThenControlTheirTurn();
        harness.addMana(player2, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> gs.payDelayedTriggerCost(gd, player2, fire.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @CardUsed(QuenchableFire.class)
    @DisplayName("Controller pays a delayed trigger's cost for the controlled player with that player's mana")
    void controllerPaysDelayedTriggerCostForControlledPlayer() {
        QuenchableFire fire = burnPlayer2ThenControlTheirTurn();
        harness.addMana(player2, ManaColor.BLUE, 1);

        gs.payDelayedTriggerCost(gd, player1, fire.getId(), player2.getId());

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLUE)).isZero();
    }

    /** Makes an Ornithopter player2's commander, alone in their command zone, and returns it. */
    private Card givePlayer2OrnithopterCommander() {
        Card commander = new Ornithopter();
        gd.makeCommander(player2.getId(), commander);
        gd.playerCommandZones.put(player2.getId(), new ArrayList<>(List.of(commander)));
        return commander;
    }

    @Test
    @DisplayName("Controlled player cannot choose to cast their commander from the command zone themselves")
    void controlledPlayerCannotCastCommanderIndependently() {
        controlPlayer2sTurnTargeting(player2);
        Card commander = givePlayer2OrnithopterCommander();

        assertThatThrownBy(() -> gs.castCommander(gd, player2, commander.getId(),
                () -> gs.playCard(gd, player2, CastRequest.forCard(0).xValue(0).build())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");

        assertThat(gd.playerCommandZones.get(player2.getId())).containsExactly(commander);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Controller casts the controlled player's commander from that player's command zone")
    void controllerCastsControlledPlayersCommander() {
        controlPlayer2sTurnTargeting(player2);
        Card commander = givePlayer2OrnithopterCommander();

        gs.castCommander(gd, player1, commander.getId(), () -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build()));

        assertThat(gd.playerCommandZones.get(player2.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player2.getId());
    }

    @Test
    @CardUsed(Opt.class)
    @DisplayName("Controlled player cannot answer their own scry themselves, and the controller answers it for them")
    void controlledPlayerCannotAnswerTheirOwnPromptThemselves() {
        controlPlayer2sTurnTargeting(player2);
        harness.setHand(player2, List.of(new Opt()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        InteractionAnswer keepOnTop = new InteractionAnswer.ScryOrder(List.of(0), List.of());

        assertThatThrownBy(() -> gs.handleInteractionAnswer(gd, player2, keepOnTop))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);

        gs.handleInteractionAnswer(gd, player1, keepOnTop);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @CardUsed({BraveTheElements.class, SuntailHawk.class})
    @DisplayName("Controller's answer to the controlled player's list choice applies for that player; the controlled player's own answer is refused")
    void controllerAnswersControlledPlayersListChoice() {
        controlPlayer2sTurnTargeting(player2);
        Permanent hawk = harness.addToBattlefieldAndReturn(player2, new SuntailHawk());
        harness.setHand(player2, List.of(new BraveTheElements()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.decidingPlayerId()).isEqualTo(player2.getId());

        assertThatThrownBy(() -> harness.handleListChoice(player2, "RED"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");
        assertThat(gd.interaction.activeInteraction()).isSameAs(choice);

        harness.handleListChoice(player1, "RED");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(PermanentGrants.protectionColorsOf(gd, hawk)).contains(CardColor.RED);
    }

    @Test
    @CardUsed(GrizzlyBears.class)
    @DisplayName("Controlled player cannot declare their own attackers themselves, and the controller declares them")
    void controlledPlayerCannotDeclareAttackersThemselves() {
        controlPlayer2sTurnTargeting(player2);
        int bears = addUntappable(player2, new GrizzlyBears());
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        assertThatThrownBy(() -> gs.declareAttackers(gd, player2, List.of(bears), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");
        assertThat(gd.playerBattlefields.get(player2.getId()).get(bears).isAttacking()).isFalse();

        gs.declareAttackers(gd, player1, List.of(bears), null, null);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @CardUsed(Shock.class)
    @DisplayName("Controlled player cannot give up a cast the controller is making for them; the controller can")
    void controlledPlayerCannotCancelTheCastThemselves() {
        controlPlayer2sTurnTargeting(player2);
        Card shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        gs.beginCast(gd, player1, CastStart.fromHand(0));
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        assertThatThrownBy(() -> gs.cancelCast(gd, player2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Another player is making your decisions");
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        gs.cancelCast(gd, player1);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Controlled player may still concede, and the controller wins")
    void controlledPlayerMayConcede() {
        controlPlayer2sTurnTargeting(player2);

        gs.surrender(gd, player2);

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Controller conceding concedes themselves, not the controlled player")
    void controllerCannotMakeTheControlledPlayerConcede() {
        controlPlayer2sTurnTargeting(player2);

        gs.surrender(gd, player1);

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }
}
