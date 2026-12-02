package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KynaiosAndTiroOfMeletis.class, Forest.class, Island.class, GrizzlyBears.class})
class KynaiosAndTiroOfMeletisTest extends BaseCardTest {

    @Test
    @DisplayName("Each player may put a land onto the battlefield; an opponent who did draws nothing")
    void bothPlayersMayPutALandOntoTheBattlefieldAndControllerDraws() {
        Card forest = new Forest();
        Card island = new Island();
        Card controllerDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(forest));
        harness.setHand(player2, List.of(island));
        harness.setLibrary(player1, List.of(controllerDraw));
        harness.setLibrary(player2, List.of());
        harness.addToBattlefield(player1, new KynaiosAndTiroOfMeletis());

        resolveEndStepTrigger();

        chooseLand(player1, forest);
        chooseLand(player2, island);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(controllerDraw);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .map(permanent -> permanent.getCard().getId())).contains(forest.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()).stream()
                .map(permanent -> permanent.getCard().getId())).contains(island.getId());
    }

    @Test
    @DisplayName("An opponent who puts no land onto the battlefield draws a card")
    void opponentWhoDeclinesDrawsAndNoLandEnters() {
        Card controllerDraw = new GrizzlyBears();
        Card opponentDraw = new GrizzlyBears();
        Card forest = new Forest();
        harness.setHand(player1, List.of(forest));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(controllerDraw));
        harness.setLibrary(player2, List.of(opponentDraw));
        harness.addToBattlefield(player1, new KynaiosAndTiroOfMeletis());

        resolveEndStepTrigger();

        chooseNoLand(player1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest, controllerDraw);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentDraw);
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .noneMatch(permanent -> permanent.getCard().getId().equals(forest.getId()))).isTrue();
    }

    @Test
    @DisplayName("The land the controller just drew may be the one put onto the battlefield, once every player chose")
    void drawnLandMayBeChosenAndLandsEnterTogether() {
        Card drawnForest = new Forest();
        Card island = new Island();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(island));
        harness.setLibrary(player1, List.of(drawnForest));
        harness.setLibrary(player2, List.of());
        harness.addToBattlefield(player1, new KynaiosAndTiroOfMeletis());

        resolveEndStepTrigger();

        chooseLand(player1, drawnForest);
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .noneMatch(permanent -> permanent.getCard().getId().equals(drawnForest.getId()))).isTrue();
        chooseLand(player2, island);

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .map(permanent -> permanent.getCard().getId())).contains(drawnForest.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()).stream()
                .map(permanent -> permanent.getCard().getId())).contains(island.getId());
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    private void chooseLand(com.github.laxika.magicalvibes.model.Player player, Card land) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(
                        PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleMultipleCardsChosen(player, List.of(land.getId()));
    }

    private void chooseNoLand(com.github.laxika.magicalvibes.model.Player player) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(
                        PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleMultipleCardsChosen(player, List.of());
    }

    private void resolveEndStepTrigger() {
        harness.forceActivePlayer(player1);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();
    }
}
