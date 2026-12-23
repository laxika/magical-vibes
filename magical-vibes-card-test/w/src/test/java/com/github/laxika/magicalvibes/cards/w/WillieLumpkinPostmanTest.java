package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.d.Darkblast;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HarmsWay;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WillieLumpkinPostman.class, GrizzlyBears.class, HarmsWay.class, Darkblast.class})
class WillieLumpkinPostmanTest extends BaseCardTest {

    @Test
    @DisplayName("Deals combat damage through blockers and draws for its controller")
    void dealsCombatDamageAndDrawsForController() {
        GrizzlyBears drawn = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        addCreatureReady(player1, new WillieLumpkinPostman());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, 0))))
                .isInstanceOf(IllegalStateException.class);
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The damaged player may draw and is then barred from attacking the controller")
    void acceptedDrawCreatesNextTurnAttackRestriction() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        Permanent attacker = addCreatureReady(player1, new WillieLumpkinPostman());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);

        assertThatThrownBy(() -> declareAttackers(player2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(attacker.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("Declining the optional draw does not restrict attacks")
    void declinedDrawDoesNotRestrictAttacks() {
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        addCreatureReady(player1, new WillieLumpkinPostman());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        declareAttackers(player2, List.of(0));
    }

    @Test
    @DisplayName("An intervening extra turn for Willie's controller does not remove the restriction")
    void controllerExtraTurnDoesNotRemoveRestrictionBeforeDamagedPlayersNextTurn() {
        resolveAcceptedDraw();
        gd.queueExtraTurnFirst(player1.getId(), false, false);

        harness.passUntil(player1, TurnStep.UPKEEP);
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
        declareAttackers(player1, List.of());
        harness.passUntil(player2, TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> declareAttackers(player2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The restriction ends after the damaged player's next turn, even before an extra turn")
    void damagedPlayersSecondConsecutiveTurnIsNotRestricted() {
        resolveAcceptedDraw();
        harness.passUntil(player2, TurnStep.DECLARE_ATTACKERS);
        gd.queueExtraTurnFirst(player2.getId(), false, false);
        declareAttackers(player2, List.of());
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.passUntil(player2, TurnStep.DECLARE_ATTACKERS);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player2, List.of(0)));
        assertThat(gd.playerBattlefields.get(player2.getId()).getFirst().isAttacking()).isTrue();
    }

    private void resolveAcceptedDraw() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        addCreatureReady(player1, new WillieLumpkinPostman());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
    }

    @Test
    @DisplayName("Combat damage redirected to its own controller is not dealt to an opponent, so nothing triggers")
    void combatDamageRedirectedToItsControllerDoesNotTrigger() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        Permanent willie = addCreatureReady(player2, new WillieLumpkinPostman());
        harness.setHand(player1, List.of(new HarmsWay()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, willie.getId());
        harness.setHand(player1, List.of());

        harness.forceActivePlayer(player2);
        willie.setAttacking(true);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The damaged player who chose to draw is restricted even when they dredge instead (CR 118.12)")
    void dredgingTheChosenDrawStillRestrictsAttacks() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new Darkblast()));
        addCreatureReady(player1, new WillieLumpkinPostman());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleGraveyardCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1)
                .first().isInstanceOf(Darkblast.class);
        assertThatThrownBy(() -> declareAttackers(player2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }
}
