package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SummonBahamut.class, Forest.class, FountainOfYouth.class, GrizzlyBears.class, LlanowarElves.class})
class SummonBahamutTest extends BaseCardTest {

    @Test
    void chapterIDestroysUpToOneTargetNonlandPermanent() {
        harness.addToBattlefield(player1, new SummonBahamut());
        FountainOfYouth fountain = new FountainOfYouth();
        Forest forest = new Forest();
        Permanent fountainPermanent = harness.addToBattlefieldAndReturn(player2, fountain);
        Permanent forestPermanent = harness.addToBattlefieldAndReturn(player2, forest);

        advanceToNextChapter(0);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(fountainPermanent.getId());
        assertThat(choice.validIds()).doesNotContain(forestPermanent.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(fountainPermanent.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    void chapterIIIdrawsTwoCards() {
        Permanent saga = addSagaWithLore(2);
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Forest(), new FountainOfYouth()));
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        advanceToNextChapter();
        harness.passBothPriorities();

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 2);
    }

    @Test
    void chapterIVDealsDamageEqualToOtherControlledPermanentsManaValuesToEachOpponent() {
        Permanent saga = addSagaWithLore(3);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player2, new GrizzlyBears());
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());
        int controllerLifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToNextChapter();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore - 3);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(controllerLifeBefore);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(saga);
    }

    @Test
    void enteringTriggersChapterIAndCanDestroyItself() {
        harness.castFromHand(player1, new SummonBahamut(), "{9}");
        harness.passBothPriorities();
        Permanent saga = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof SummonBahamut)
                .findFirst().orElseThrow();

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);
        harness.handleMultiplePermanentsChosen(player1, List.of(saga.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Summon: Bahamut");
        harness.assertInGraveyard(player1, "Summon: Bahamut");
    }

    @Test
    void chapterIIDestroysAControlledCreature() {
        Permanent saga = addSagaWithLore(1);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToNextChapter();
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga).doesNotContain(creature);
    }

    @Test
    void bothDestructionChaptersCanChooseNoTarget() {
        Permanent saga = addSagaWithLore(0);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        for (int chapter = 1; chapter <= 2; chapter++) {
            advanceToNextChapter();
            harness.handleMultiplePermanentsChosen(player1, List.of());
            harness.passBothPriorities();

            assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(chapter);
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga);
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        }
    }

    @Test
    void chapterIVWithOnlyLandsDealsNoDamage() {
        addSagaWithLore(3);
        harness.addToBattlefield(player1, new Forest());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToNextChapter();
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore);
        harness.assertInGraveyard(player1, "Summon: Bahamut");
    }

    @Test
    void chapterIVCountsOtherBahamutAndPermanentsPresentAtResolution() {
        Permanent saga = addSagaWithLore(3);
        Permanent otherSaga = harness.addToBattlefieldAndReturn(player1, new SummonBahamut());
        otherSaga.setCounterCount(CounterType.LORE, 2);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToNextChapter();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore - 11);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(otherSaga).doesNotContain(saga);
    }

    private Permanent addSagaWithLore(int lore) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new SummonBahamut());
        saga.setCounterCount(CounterType.LORE, lore);
        return saga;
    }

    private void advanceToNextChapter(int loreCount) {
        Permanent saga = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof SummonBahamut)
                .findFirst()
                .orElseThrow();
        saga.setCounterCount(CounterType.LORE, loreCount);
        advanceToNextChapter();
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.passBothPriorities();
    }
}
