package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheMatrixOfTime.class, DarkRitual.class, Forest.class})
class TheMatrixOfTimeTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Playing an opponent's land exiled with it makes that land's owner lose 3 life and exile their next top card with it")
    void playingAnOpponentsTrackedLandMakesItsOwnerLoseLife() {
        Card ownTop = new Forest();
        ownTop.setOwnerId(player1.getId());
        Card opposingLand = new Forest();
        opposingLand.setOwnerId(player2.getId());
        Card nextOpposingTop = new Forest();
        nextOpposingTop.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of(ownTop));
        harness.setLibrary(player2, List.of(opposingLand, nextOpposingTop));
        revealMatrix();

        int ownLife = gd.getLife(player1.getId());
        int opposingLife = gd.getLife(player2.getId());
        harness.castFromExile(player1, opposingLand.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(ownLife);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opposingLife - 3);
        assertThat(gd.findExiledCard(nextOpposingTop.getId()).sourcePermanentId())
                .isEqualTo(gd.planechase.faceUp.getFirst().getId());
    }

    @Test
    @DisplayName("Planeswalking to it exiles each player's top card with it")
    void planeswalkingToTheMatrixExilesAndTracksEachTopCard() {
        Card ownTop = new Forest();
        ownTop.setOwnerId(player1.getId());
        Card opposingTop = new Forest();
        opposingTop.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of(ownTop));
        harness.setLibrary(player2, List.of(opposingTop));

        revealMatrix();

        var sourceId = gd.planechase.faceUp.getFirst().getId();
        assertThat(gd.findExiledCard(ownTop.getId()).sourcePermanentId()).isEqualTo(sourceId);
        assertThat(gd.findExiledCard(opposingTop.getId()).sourcePermanentId()).isEqualTo(sourceId);
    }

    @Test
    @DisplayName("Casting an opponent's spell exiled with it makes that card's owner lose 3 life")
    void controllerMayCastOpponentsTrackedCardAndItsOwnerLosesLife() {
        Card ownTop = new Forest();
        ownTop.setOwnerId(player1.getId());
        Card opposingSpell = new DarkRitual();
        opposingSpell.setOwnerId(player2.getId());
        Card nextOpposingTop = new Forest();
        nextOpposingTop.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of(ownTop));
        harness.setLibrary(player2, List.of(opposingSpell, nextOpposingTop));
        revealMatrix();

        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.BLACK, 1);
        int opposingLife = gd.getLife(player2.getId());
        harness.castFromExile(player1, opposingSpell.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(opposingLife - 3);
        assertThat(gd.findExiledCard(nextOpposingTop.getId())).isNotNull();
    }

    @Test
    @DisplayName("The card its follow-up ability exiles is also exiled with it and may be played (CR 607.2a)")
    void followUpExiledCardMayBePlayed() {
        Card ownTop = new Forest();
        ownTop.setOwnerId(player1.getId());
        Card opposingLand = new Forest();
        opposingLand.setOwnerId(player2.getId());
        Card nextOpposingTop = new DarkRitual();
        nextOpposingTop.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of(ownTop));
        harness.setLibrary(player2, List.of(opposingLand, nextOpposingTop));
        revealMatrix();

        harness.castFromExile(player1, opposingLand.getId());
        resolveAllTriggers();
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.BLACK, 1);
        harness.castFromExile(player1, nextOpposingTop.getId());

        assertThat(gd.findExiledCard(nextOpposingTop.getId())).isNull();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() != null && entry.getCard().getId().equals(nextOpposingTop.getId()));
    }

    @Test
    @DisplayName("Cards exiled with it can't be played during an opponent's turn")
    void exiledCardsCannotBePlayedOnOpponentsTurn() {
        Card ownTop = new Forest();
        ownTop.setOwnerId(player1.getId());
        Card opposingSpell = new DarkRitual();
        opposingSpell.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of(ownTop));
        harness.setLibrary(player2, List.of(opposingSpell));
        revealMatrix();

        harness.forceActivePlayer(player2);
        gd.planechase.controllerId = player2.getId();

        assertThat(castingPermissions().getCastableExiledCardIds(gd, player1.getId()))
                .doesNotContain(opposingSpell.getId(), ownTop.getId());
    }

    @Test
    @DisplayName("After planeswalking away the cards exiled with it can no longer be played")
    void planeswalkingAwayEndsThePermission() {
        Card ownTop = new Forest();
        ownTop.setOwnerId(player1.getId());
        Card opposingSpell = new DarkRitual();
        opposingSpell.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of(ownTop));
        harness.setLibrary(player2, List.of(opposingSpell));
        revealMatrix();
        assertThat(castingPermissions().getCastableExiledCardIds(gd, player1.getId()))
                .contains(opposingSpell.getId(), ownTop.getId());

        gd.planechase.faceUp.clear();

        assertThat(castingPermissions().getCastableExiledCardIds(gd, player1.getId()))
                .doesNotContain(opposingSpell.getId(), ownTop.getId());
    }

    @Test
    @DisplayName("Chaos creates two Treasure tokens")
    void chaosCreatesTwoTreasures() {
        revealMatrix();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).hasSize(2);
    }

    private CastingPermissionService castingPermissions() {
        return GameTestEngineContext.get().getBean(CastingPermissionService.class);
    }

    private void revealMatrix() {
        TheMatrixOfTime matrix = new TheMatrixOfTime();
        gd.planechase.deck.addFirst(matrix);
        harness.inMutationScope(() -> planar.planeswalkTo(gd, List.of(matrix), false, player1.getId()));
        harness.passBothPriorities();
    }
}
