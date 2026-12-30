package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.Exploration;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AesiTyrantOfGyreStrait.class, Forest.class})
class AesiTyrantOfGyreStraitTest extends BaseCardTest {

    @Test
    @DisplayName("Lets its controller play one additional land each turn")
    void grantsAdditionalLandPlayToController() {
        harness.addToBattlefield(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(2);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Offers a card draw when a land enters under its controller's control")
    void mayDrawOnControllerLandfall() {
        harness.addToBattlefield(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does not draw when its landfall ability is declined")
    void doesNotDrawWhenLandfallIsDeclined() {
        harness.addToBattlefield(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger for an opponent's land")
    void doesNotTriggerForOpponentsLand() {
        harness.addToBattlefield(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player2, List.of(new Forest()));

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.playLand(player2, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Landfall also draws for a land put onto the battlefield during an opponent's turn")
    void drawsForLandEnteringDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of());
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.enterBattlefieldAndReturn(player1, new Forest());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A landfall trigger still draws after Aesi leaves the battlefield")
    void landfallResolvesWithoutItsSource() {
        var aesi = harness.addToBattlefieldAndReturn(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of(new Forest()));
        Forest drawnCard = new Forest();
        harness.setLibrary(player1, List.of(drawnCard));

        harness.playLand(player1, 0);
        gd.playerBattlefields.get(player1.getId()).remove(aesi);
        gd.playerGraveyards.get(player1.getId()).add(aesi.getCard());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @CardUsed({Exploration.class})
    @DisplayName("The additional land play is cumulative with Exploration's")
    void additionalLandPlayIsCumulativeWithExploration() {
        harness.addToBattlefield(player1, new AesiTyrantOfGyreStrait());
        harness.addToBattlefield(player1, new Exploration());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        for (int landPlay = 0; landPlay < 3; landPlay++) {
            harness.playLand(player1, 0);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, false);
        }

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({TurnToFrog.class})
    @DisplayName("Without its abilities Aesi neither triggers on a land nor allows a second land play")
    void losingAbilitiesStopsLandfallAndAdditionalLandPlay() {
        var aesi = harness.addToBattlefieldAndReturn(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aesi.getId());
        harness.setHand(player1, List.of(new Forest(), new Forest()));

        harness.playLand(player1, 0);

        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Losing Aesi removes the additional land permission immediately")
    void cannotPlayAdditionalLandAfterAesiLeaves() {
        var aesi = harness.addToBattlefieldAndReturn(player1, new AesiTyrantOfGyreStrait());
        harness.setHand(player1, List.of(new Forest(), new Forest()));
        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        gd.playerBattlefields.get(player1.getId()).remove(aesi);
        gd.playerGraveyards.get(player1.getId()).add(aesi.getCard());

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }
}
