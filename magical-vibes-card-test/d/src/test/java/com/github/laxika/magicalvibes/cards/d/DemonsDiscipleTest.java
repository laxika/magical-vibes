package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DemonsDisciple.class, GrizzlyBears.class, ChandraNalaar.class, Forest.class})
@DisplayName("Demon's Disciple")
class DemonsDiscipleTest extends BaseCardTest {

    @Test
    @DisplayName("Each player chooses a creature and sacrifices all choices together")
    void eachPlayerChoosesCreatureToSacrifice() {
        Permanent player1Sacrifice = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Sacrifice = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new DemonsDisciple());
        castDemonsDisciple();

        GameData gameData = harness.getGameData();
        PendingInteraction.PermanentChoice player1Choice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(player1Choice).isNotNull();
        assertThat(player1Choice.playerId()).isEqualTo(player1.getId());
        assertThat(player1Choice.context()).isInstanceOf(PermanentChoiceContext.RecordChosenPermanents.class);

        harness.handlePermanentChosen(player1, player1Sacrifice.getId());
        PendingInteraction.PermanentChoice player2Choice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(player2Choice).isNotNull();
        assertThat(player2Choice.playerId()).isEqualTo(player2.getId());

        harness.handlePermanentChosen(player2, player2Sacrifice.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Demon's Disciple");
        assertThat(gameData.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A planeswalker is eligible while a noncreature nonplaneswalker is not")
    void sacrificesPlaneswalkerAndLeavesForest() {
        harness.addToBattlefield(player2, new ChandraNalaar());
        harness.addToBattlefield(player2, new Forest());
        castDemonsDisciple();

        harness.assertInGraveyard(player1, "Demon's Disciple");
        harness.assertInGraveyard(player2, "Chandra Nalaar");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(harness.getGameData().interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An opponent without an eligible permanent does not prevent the controller sacrificing")
    void skipsOpponentWithOnlyLand() {
        harness.addToBattlefield(player2, new Forest());
        castDemonsDisciple();

        harness.assertInGraveyard(player1, "Demon's Disciple");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A player may choose a planeswalker even when they also control a creature")
    void choosesPlaneswalkerInsteadOfCreature() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new DemonsDisciple());
        Permanent opponentPlaneswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        opponentPlaneswalker.setCounterCount(CounterType.LOYALTY, 4);
        castDemonsDisciple();

        // The controller's only creature is no choice, and it stays until the opponent has chosen.
        harness.assertOnBattlefield(player1, "Demon's Disciple");
        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice).isNotNull();
        assertThat(opponentChoice.playerId()).isEqualTo(player2.getId());
        assertThat(opponentChoice.validIds()).containsExactlyInAnyOrder(
                opponentCreature.getId(), opponentPlaneswalker.getId());
        harness.handlePermanentChosen(player2, opponentPlaneswalker.getId());

        harness.assertInGraveyard(player1, "Demon's Disciple");
        harness.assertInGraveyard(player2, "Chandra Nalaar");
        harness.assertOnBattlefield(player2, "Demon's Disciple");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void castDemonsDisciple() {
        harness.castFromHand(player1, new DemonsDisciple(), "{2}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
