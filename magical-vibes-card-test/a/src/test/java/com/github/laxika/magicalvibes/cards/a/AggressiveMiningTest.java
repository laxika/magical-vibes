package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BackToNature;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.n.NissasExpedition;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AggressiveMining.class, BackToNature.class, Forest.class, NissasExpedition.class})
class AggressiveMiningTest extends BaseCardTest {

    @Test
    @DisplayName("Controller can't play lands while Aggressive Mining is on the battlefield")
    void controllerCantPlayLands() {
        harness.addToBattlefield(player1, new AggressiveMining());

        harness.setHand(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GameActionAvailabilityService gbs = harness.getGameActionAvailabilityService();
        assertThat(gbs.getPlayableCardIndices(gd, player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Opponents can still play lands")
    void opponentUnaffected() {
        harness.addToBattlefield(player1, new AggressiveMining());

        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GameActionAvailabilityService gbs = harness.getGameActionAvailabilityService();
        assertThat(gbs.getPlayableCardIndices(gd, player2.getId())).contains(0);
    }

    @Test
    @DisplayName("Sacrificing a land draws two cards")
    void sacrificeLandDrawsTwo() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(perm -> perm.getCard() instanceof Forest);
    }

    @Test
    @DisplayName("Ability can only be activated once each turn")
    void onlyOncePerTurn() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.addToBattlefield(player1, new Forest());
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Lands can still be put onto the battlefield by a spell")
    void landsCanBePutOntoTheBattlefieldBySpells() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.castFromHand(player1, new NissasExpedition(), "{4}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(perm -> perm.getCard() instanceof Forest)
                .hasSize(2);
    }

    @Test
    @DisplayName("Controller can play lands again once Aggressive Mining leaves the battlefield")
    void landPlayIsAllowedAfterItLeaves() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player1, new BackToNature(), "{1}{G}");
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aggressive Mining");

        harness.setHand(player1, List.of(new Forest()));
        harness.playLand(player1, 0);

        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Controller chooses which of their lands to sacrifice")
    void controllerChoosesTheLandToSacrifice() {
        harness.addToBattlefield(player1, new AggressiveMining());
        Permanent kept = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, sacrificed.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(kept)
                .doesNotContain(sacrificed);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The land is sacrificed as a cost before the cards are drawn")
    void sacrificeIsPaidBeforeCardsAreDrawn() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("An opponent's land can't be sacrificed to pay the cost")
    void cannotSacrificeAnOpponentsLand() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player2, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ability can be activated during an opponent's turn")
    void canActivateDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Each Aggressive Mining can be activated once in the same turn")
    void eachCopyHasItsOwnActivationLimit() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Controller's attempt to play a land is rejected and the land stays in hand")
    void landPlayIsRejectedByTheActionService() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.setHand(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Ability can be activated again on the next player's turn")
    void activationLimitResetsOnTheNextPlayersTurn() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Ability can't be activated again while its first activation is on the stack")
    void cannotActivateAgainWhileFirstActivationIsOnTheStack() {
        harness.addToBattlefield(player1, new AggressiveMining());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.addToBattlefield(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
