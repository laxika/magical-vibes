package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.cards.b.BarrinsCodex;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WurmcoilEngine;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OriginOfIronMan.class, BarrinsCodex.class, GrizzlyBears.class, WurmcoilEngine.class})
class OriginOfIronManTest extends BaseCardTest {

    @Test
    void chapterITapsAndLocksAnOptionalCreatureTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        addSagaWithLore(0);

        triggerChapter();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), DoesntUntapEffect.class)).isTrue();
    }

    @Test
    void chapterIAllowsChoosingNoCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        addSagaWithLore(0);

        triggerChapter();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), DoesntUntapEffect.class)).isFalse();
    }

    @Test
    void chapterIIDrawsTwoCards() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Chapter III only puts an eligible artifact from hand onto the battlefield")
    void chapterIIIOnlyPutsAnEligibleArtifactFromHandOntoTheBattlefield() {
        WurmcoilEngine tooExpensiveArtifact = new WurmcoilEngine();
        GrizzlyBears nonArtifact = new GrizzlyBears();
        BarrinsCodex eligibleArtifact = new BarrinsCodex();
        harness.setHand(player1, List.of(tooExpensiveArtifact, nonArtifact, eligibleArtifact));
        addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(choice.validIndices()).containsExactly(2);
        harness.handleCardChosen(player1, 2);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == eligibleArtifact);
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(tooExpensiveArtifact, nonArtifact);
    }

    @Test
    void chapterILockPersistsAcrossUntapStepsAndEndsWhenSagaIsSacrificed() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent saga = addSagaWithLore(0);
        harness.setHand(player1, List.of(new BarrinsCodex()));

        triggerChapter();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();

        saga.setCounterCount(CounterType.LORE, 2);
        triggerChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Origin of Iron Man");
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    void chapterIIICanBeDeclinedWithAnEligibleArtifactInHand() {
        BarrinsCodex artifact = new BarrinsCodex();
        harness.setHand(player1, List.of(artifact));
        addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(artifact);
        harness.assertNotOnBattlefield(player1, "Barrin's Codex");
        harness.assertInGraveyard(player1, "Origin of Iron Man");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void chapterIIIWithNoEligibleArtifactCompletesWithoutPuttingACardOntoBattlefield() {
        GrizzlyBears creature = new GrizzlyBears();
        WurmcoilEngine expensiveArtifact = new WurmcoilEngine();
        harness.setHand(player1, List.of(creature, expensiveArtifact));
        addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature, expensiveArtifact);
        harness.assertNotOnBattlefield(player1, "Wurmcoil Engine");
        harness.assertInGraveyard(player1, "Origin of Iron Man");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
    private Permanent addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new OriginOfIronMan());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void triggerChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
