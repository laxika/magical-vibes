package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SummerBloom.class, Forest.class})
class SummerBloomTest extends BaseCardTest {

    @Test
    @DisplayName("Grants three additional land plays this turn")
    void grantsThreeAdditionalLandPlays() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new SummerBloom(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Only the controller gets the additional land plays")
    void grantsAdditionalLandPlaysOnlyToController() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new SummerBloom(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(4);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Additional land plays expire at the end of the turn")
    void additionalLandPlaysExpireAtEndOfTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new SummerBloom(), "{1}{G}");
        harness.passBothPriorities();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(1);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Controller can play four lands in a single turn")
    void canPlayFourLands() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SummerBloom(),
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        for (int i = 0; i < 4; i++) {
            harness.playLand(player1, 0);
        }

        long forests = countPermanents(player1, "Forest");
        assertThat(forests).isEqualTo(4);
    }

    @Test
    @DisplayName("A fifth land is no longer playable once the extra plays are used")
    void fifthLandNotPlayable() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SummerBloom(),
                new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        for (int i = 0; i < 4; i++) {
            harness.playLand(player1, 0);
        }

        // One Forest remains in hand (index 0) but the four-land limit is now reached.
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .doesNotContain(0);
    }

    @Test
    @DisplayName("Additional land plays remain available after playing a land first")
    void addsToLandPlayAlreadyUsedThisTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Forest(), new SummerBloom(),
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.playLand(player1, 0);
        harness.castAndResolveSorcery(player1, 0, 0);
        for (int i = 0; i < 3; i++) {
            harness.playLand(player1, 0);
        }

        assertThat(countPermanents(player1, "Forest")).isEqualTo(4);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .doesNotContain(0);
    }

    @Test
    @DisplayName("Two Summer Blooms grant six additional land plays")
    void multipleSummerBloomsStack() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SummerBloom(), new SummerBloom()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(7);
    }

    @Test
    @DisplayName("Additional land plays are granted only when Summer Bloom resolves")
    void grantsAdditionalPlaysOnlyOnResolution() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new SummerBloom(), "{1}{G}");

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Unused additional land plays remain available in the second main phase")
    void unusedLandPlaysRemainAvailableInSecondMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SummerBloom(),
                new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.playLand(player1, 0);

        harness.passUntilWithNoAttackers(player1, TurnStep.POSTCOMBAT_MAIN);

        for (int i = 0; i < 3; i++) {
            harness.playLand(player1, 0);
        }

        assertThat(countPermanents(player1, "Forest")).isEqualTo(4);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .doesNotContain(0);
    }
}
