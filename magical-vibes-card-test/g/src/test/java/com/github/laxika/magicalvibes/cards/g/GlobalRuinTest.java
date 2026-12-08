package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.CoastalTower;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.t.TropicalIsland;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GlobalRuin.class, Forest.class, Island.class, Mountain.class, CoastalTower.class,
        TropicalIsland.class})
class GlobalRuinTest extends BaseCardTest {

    @Test
    @DisplayName("Each player keeps one land of each basic land type and sacrifices the rest")
    void eachPlayerKeepsOneLandOfEachBasicLandType() {
        Permanent p1KeptForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent p1SacrificedForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent p1Island = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent p1NonBasicLand = harness.addToBattlefieldAndReturn(player1, new CoastalTower());

        Permanent p2KeptMountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        Permanent p2SacrificedMountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        Permanent p2Forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        GlobalRuin globalRuin = new GlobalRuin();
        harness.castFromHand(player1, globalRuin, "{4}{W}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        assertThat(firstChoice.validPermanentIds()).containsExactly(p1KeptForest.getId(), p1SacrificedForest.getId());
        assertThat(harness.promptText(player1)).contains("choose a Forest you control");

        harness.handlePermanentChosen(player1, p1KeptForest.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .containsExactly(
                        p1KeptForest.getId(), p1SacrificedForest.getId(), p1Island.getId(), p1NonBasicLand.getId());

        PendingInteraction.PermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());
        assertThat(secondChoice.validPermanentIds()).containsExactly(p2KeptMountain.getId(), p2SacrificedMountain.getId());

        harness.handlePermanentChosen(player2, p2KeptMountain.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .containsExactly(p1KeptForest.getId(), p1Island.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(Permanent::getId)
                .containsExactly(p2KeptMountain.getId(), p2Forest.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(globalRuin, p1SacrificedForest.getCard(), p1NonBasicLand.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .contains(p2SacrificedMountain.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .doesNotContain(p1SacrificedForest.getId(), p1NonBasicLand.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(Permanent::getId)
                .doesNotContain(p2SacrificedMountain.getId());
    }

    @Test
    @DisplayName("A land with multiple basic land types can be kept for both types")
    void keepsMultiTypeLandForEachBasicLandType() {
        Permanent firstForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent secondForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent tropicalIsland = harness.addToBattlefieldAndReturn(player1, new TropicalIsland());

        GlobalRuin globalRuin = new GlobalRuin();
        harness.castFromHand(player1, globalRuin, "{4}{W}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice forestChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(forestChoice).isNotNull();
        assertThat(forestChoice.validPermanentIds())
                .containsExactly(firstForest.getId(), secondForest.getId(), tropicalIsland.getId());

        harness.handlePermanentChosen(player1, tropicalIsland.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .containsExactly(tropicalIsland.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(globalRuin, firstForest.getCard(), secondForest.getCard());
    }

    @Test
    @DisplayName("A dual land may be chosen for Island while a separate Forest is kept")
    void keepsSeparateLandsForOverlappingBasicLandTypes() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent dual = harness.addToBattlefieldAndReturn(player1, new TropicalIsland());
        Permanent otherDual = harness.addToBattlefieldAndReturn(player1, new TropicalIsland());

        harness.castFromHand(player1, new GlobalRuin(), "{4}{W}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice islandChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(islandChoice).isNotNull();
        assertThat(islandChoice.validPermanentIds()).containsExactly(dual.getId(), otherDual.getId());
        harness.handlePermanentChosen(player1, dual.getId());

        PendingInteraction.PermanentChoice forestChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(forestChoice).isNotNull();
        assertThat(forestChoice.validPermanentIds()).containsExactly(forest.getId(), dual.getId(), otherDual.getId());
        harness.handlePermanentChosen(player1, forest.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId).containsExactly(forest.getId(), dual.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(otherDual.getCard());
    }

    @Test
    @DisplayName("Sacrifices every land when no player controls a land with a basic land type")
    void sacrificesAllLandsWithoutBasicLandTypes() {
        Permanent player1Land = harness.addToBattlefieldAndReturn(player1, new CoastalTower());
        Permanent player2Land = harness.addToBattlefieldAndReturn(player2, new CoastalTower());

        GlobalRuin globalRuin = new GlobalRuin();
        harness.castFromHand(player1, globalRuin, "{4}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(globalRuin, player1Land.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .contains(player2Land.getCard());
    }

    @Test
    @DisplayName("Players choose in active-player order before any land is sacrificed")
    void choosesInActivePlayerOrder() {
        Permanent player1Mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent player1OtherMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent player2Forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent player2OtherForest = harness.addToBattlefieldAndReturn(player2, new Forest());

        GlobalRuin globalRuin = new GlobalRuin();
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, globalRuin, "{4}{W}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player2.getId());
        assertThat(firstChoice.validPermanentIds()).containsExactly(player2Forest.getId(), player2OtherForest.getId());

        harness.handlePermanentChosen(player2, player2Forest.getId());

        PendingInteraction.PermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player1.getId());
        assertThat(secondChoice.validPermanentIds()).containsExactly(player1Mountain.getId(), player1OtherMountain.getId());

        harness.handlePermanentChosen(player1, player1Mountain.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .containsExactly(player1Mountain.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(Permanent::getId)
                .containsExactly(player2Forest.getId());
    }
}
