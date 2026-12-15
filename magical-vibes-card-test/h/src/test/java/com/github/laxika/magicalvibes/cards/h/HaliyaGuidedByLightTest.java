package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HaliyaGuidedByLight.class, GrizzlyBears.class, LotusPetal.class, Memnite.class})
class HaliyaGuidedByLightTest extends BaseCardTest {

    @Test
    @DisplayName("Gains life when Haliya and another creature enter under its controller's control")
    void gainsLifeForSelfAndAllyCreatureEntries() {
        harness.setLife(player1, 20);
        harness.castFromHand(player1, new HaliyaGuidedByLight(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Gains life when a noncreature artifact enters under its controller's control")
    void gainsLifeForNoncreatureArtifactEntry() {
        harness.setLife(player1, 20);
        harness.castFromHand(player1, new HaliyaGuidedByLight(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.castFromHand(player1, new LotusPetal(), "{0}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("An artifact creature entering triggers Haliya only once")
    void artifactCreatureTriggersOnlyOnce() {
        harness.setLife(player1, 20);
        harness.castFromHand(player1, new HaliyaGuidedByLight(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.castFromHand(player1, new Memnite(), "{0}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Draws a card at its controller's end step after gaining three life")
    void drawsAtEndStepAfterGainingThreeLife() {
        harness.addToBattlefield(player1, new HaliyaGuidedByLight());
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 3);

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not draw at the end step after gaining fewer than three life")
    void doesNotDrawAtEndStepBelowThreshold() {
        harness.addToBattlefield(player1, new HaliyaGuidedByLight());
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 2);

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertNotInHand(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Warp casts Haliya for {W} and exiles it at the next end step")
    void warpCastsForAlternateCostAndExilesAtNextEndStep() {
        HaliyaGuidedByLight haliya = new HaliyaGuidedByLight();
        harness.setHand(player1, List.of(haliya));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.passUntil(TurnStep.END_STEP);
        harness.assertOnBattlefield(player1, "Haliya, Guided by Light");
        resolveAllTriggers();

        assertThat(gd.findExiledCard(haliya.getId())).isNotNull();
    }

    @Test
    @DisplayName("Life gained in response to the end-step trigger counts toward drawing")
    void drawsAfterReachingThresholdDuringEndStep() {
        harness.addToBattlefield(player1, new HaliyaGuidedByLight());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new HaliyaGuidedByLight()));
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 2));

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 1));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Haliya, Guided by Light");
    }

    @Test
    @DisplayName("Opponent creature and artifact entries do not gain life")
    void ignoresOpponentEntries() {
        harness.addToBattlefield(player1, new HaliyaGuidedByLight());
        harness.setLife(player1, 20);
        harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.enterBattlefieldAndReturn(player2, new LotusPetal());
        harness.enterBattlefieldAndReturn(player2, new Memnite());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Gaining three life does not draw during the opponent's end step")
    void doesNotDrawDuringOpponentEndStep() {
        harness.addToBattlefield(player1, new HaliyaGuidedByLight());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new HaliyaGuidedByLight()));
        harness.forceActivePlayer(player2);
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 3));

        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        harness.assertNotInHand(player1, "Haliya, Guided by Light");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Life loss does not subtract from the amount of life gained this turn")
    void drawsAfterGainingAndLosingThreeLife() {
        harness.addToBattlefield(player1, new HaliyaGuidedByLight());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new HaliyaGuidedByLight()));
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 3));
        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(gd, player1.getId(), 3, "life loss"));

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Haliya, Guided by Light");
    }

    @Test
    @DisplayName("Warp permits a normal cast from exile on a later turn without another exile")
    void castsWarpedCardOnLaterTurn() {
        HaliyaGuidedByLight haliya = new HaliyaGuidedByLight();
        harness.setHand(player1, List.of(haliya));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.setHand(player2, List.of());
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();
        assertThat(gd.findExiledCard(haliya.getId())).isNotNull();

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, haliya.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Haliya, Guided by Light");
        assertThat(gd.findExiledCard(haliya.getId())).isNull();
    }
}
