package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.i.Ixidron;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Seasinger.class, SeedbornMuse.class, Ixidron.class, Island.class, GrizzlyBears.class})
class SeasingerTest extends BaseCardTest {

    @Test
    @DisplayName("{T} gains control of a creature whose controller controls an Island; Seasinger stays tapped")
    void gainsControlWhileTapped() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        harness.passBothPriorities();

        // The creature is now controlled by player1, the ability paid {T}.
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
        assertThat(seasinger.isTapped()).isTrue();
        assertThat(gd.newestControlEffectFor(bears.getId())).isNotNull();
        assertThat(gd.newestControlEffectFor(bears.getId()).sourcePermanentId()).isEqualTo(seasinger.getId());
    }

    @Test
    @DisplayName("Can target a creature whose controller is also Seasinger's controller")
    void canTargetOwnCreature() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        harness.passBothPriorities();

        assertThat(seasinger.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.newestControlEffectFor(bears.getId()).sourcePermanentId()).isEqualTo(seasinger.getId());
    }

    @Test
    @DisplayName("Cannot target a creature whose controller controls no Island")
    void cannotTargetCreatureWithoutIslandController() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        // player2 controls the creature but no Island.
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        assertThatThrownBy(() -> harness.activateAbility(player1, idx, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("controls an Island");
    }

    @Test
    @DisplayName("Cannot target a noncreature even when its controller controls an Island")
    void cannotTargetNoncreature() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        assertThatThrownBy(() -> harness.activateAbility(player1, idx, null, island.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Target becomes illegal if its controller loses their Island before resolution")
    void targetControllerMustControlIslandWhenAbilityResolves() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        gd.playerBattlefields.get(player2.getId()).remove(island);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Ability has no effect if Seasinger loses and regains control before resolution")
    void doesNothingIfSeasingerLosesAndRegainsControlBeforeResolution() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        gd.playerBattlefields.get(player1.getId()).remove(seasinger);
        gd.playerBattlefields.get(player2.getId()).add(seasinger);
        seasinger.recordControlChange();
        gd.playerBattlefields.get(player2.getId()).remove(seasinger);
        gd.playerBattlefields.get(player1.getId()).add(seasinger);
        seasinger.recordControlChange();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Ability has no effect if Seasinger untaps and retaps before resolution")
    void doesNothingIfSeasingerUntapsAndRetapsBeforeResolution() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        seasinger.untap();
        seasinger.tap();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Control is lost when Seasinger untaps during its controller's untap step")
    void controlLostWhenSeasingerUntaps() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(bears.getId()));

        // player2's turn: Seasinger stays tapped, so control is retained.
        advanceToNextTurn(player1);
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(bears.getId()));

        // player1's untap step: choose to untap Seasinger. Control ends immediately.
        advanceToNextTurnWithMayChoice(player2, true);
        assertThat(seasinger.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.controlEffectsFor(bears.getId())).isEmpty();
    }

    @Test
    @DisplayName("Keeping Seasinger tapped retains control across the controller's untap step")
    void keepingTappedRetainsControl() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        harness.passBothPriorities();

        advanceToNextTurn(player1); // player2's turn
        // player1's untap step: choose NOT to untap Seasinger. Control persists.
        advanceToNextTurnWithMayChoice(player2, false);

        assertThat(seasinger.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Control is lost when Seasinger leaves the battlefield")
    void controlLostWhenSeasingerLeaves() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(bears.getId()));

        // Seasinger leaves — the stolen creature reverts to its owner.
        gd.playerBattlefields.get(player1.getId()).remove(seasinger);
        advanceToNextTurn(player1);

        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Seasinger is sacrificed when its controller controls no Island")
    void sacrificedWhenNoIsland() {
        // No Island for player1 — the state-triggered ability sacrifices Seasinger.
        harness.setHand(player1, List.of(new Seasinger()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities(); // resolve creature → state trigger fires
        harness.passBothPriorities(); // resolve state trigger → sacrificed

        harness.assertNotOnBattlefield(player1, "Seasinger");
        harness.assertInGraveyard(player1, "Seasinger");
    }

    @Test
    @DisplayName("State-triggered sacrifice still resolves if an Island returns before resolution")
    void stateTriggerStillSacrificesIfIslandReturnsBeforeResolution() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());

        gd.playerBattlefields.get(player1.getId()).remove(island);
        harness.runStateBasedActions();
        harness.addToBattlefield(player1, new Island());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(seasinger.getId()));
        harness.assertInGraveyard(player1, "Seasinger");
    }

    @Test
    @DisplayName("Losing the original controller's Island after resolution does not end control")
    void losingOriginalControllersIslandAfterResolutionDoesNotEndControl() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        harness.passBothPriorities();

        gd.playerBattlefields.get(player2.getId()).remove(island);
        harness.runStateBasedActions();

        assertThat(seasinger.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("Ability has no effect if Seasinger leaves before resolution")
    void sourceLeavingBeforeResolutionPreventsControl() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());
        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, bears.getId());
        gd.playerBattlefields.get(player1.getId()).remove(seasinger);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        advanceToNextTurn(currentActivePlayer, TurnStep.UPKEEP);
    }

    private void advanceToNextTurn(Player currentActivePlayer, TurnStep targetStep) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        Player newActivePlayer = currentActivePlayer == player1 ? player2 : player1;
        harness.passUntilWithNoAttackers(newActivePlayer, targetStep);
    }

    private void advanceToNextTurnWithMayChoice(Player currentActivePlayer, boolean acceptUntap) {
        advanceToNextTurn(currentActivePlayer, TurnStep.UNTAP);
        Player newActivePlayer = currentActivePlayer == player1 ? player2 : player1;
        harness.handleMayAbilityChosen(newActivePlayer, acceptUntap);
    }

    @Test
    @DisplayName("A face-down Seasinger untaps with the creature it holds, which then returns summoning sick")
    void faceDownSeasingerUntapsTogetherWithHeldCreature() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());
        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        stealWithSeasinger(seasinger, bears);
        Permanent laterIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        bears.tap();
        laterIsland.tap();

        // Turned face down, Seasinger has no "you may choose not to untap" and untaps with everything else.
        harness.castFromHand(player1, new Ixidron(), "{3}{U}{U}");
        harness.passBothPriorities();
        assertThat(seasinger.isFaceDown()).isTrue();

        harness.performUntapStep(player1);

        assertThat(seasinger.isTapped()).isFalse();
        assertThat(bears.isTapped()).isFalse();
        assertThat(laterIsland.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        assertThat(bears.isSummoningSick()).isTrue();
    }

    @Test
    @DisplayName("Seedborn Muse untaps Seasinger and the active player's creature it holds together")
    void seedbornMuseUntapsSeasingerTogetherWithHeldCreature() {
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());
        addCreatureReady(player1, new SeedbornMuse());
        harness.addToBattlefield(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        stealWithSeasinger(seasinger, bears);
        bears.tap();

        harness.performUntapStep(player2);

        assertThat(seasinger.isTapped()).isFalse();
        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
    }

    private void stealWithSeasinger(Permanent seasinger, Permanent target) {
        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(seasinger);
        harness.activateAbility(player1, idx, null, target.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
    }
}
