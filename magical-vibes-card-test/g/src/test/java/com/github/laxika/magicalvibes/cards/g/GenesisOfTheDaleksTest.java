package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.Cybermat;
import com.github.laxika.magicalvibes.cards.t.TheValeyard;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GenesisOfTheDaleks.class, Cybermat.class, TheValeyard.class})
class GenesisOfTheDaleksTest extends BaseCardTest {

    private static final String DESTROY_DALEKS =
            "Destroy all Dalek creatures and each of your opponents loses life equal to the total power of Daleks that died this turn";
    private static final String DESTROY_NON_DALEKS = "Destroy all non-Dalek creatures";

    @Test
    @DisplayName("Chapters I to III create a Dalek for each lore counter")
    void chaptersCreateDaleksForEachLoreCounter() {
        Permanent saga = addSagaWithLore(0);

        advanceToNextChapter();
        harness.passBothPriorities();
        assertThat(findDaleks()).hasSize(1);

        saga.setCounterCount(CounterType.LORE, 1);
        advanceToNextChapter();
        harness.passBothPriorities();
        assertThat(findDaleks()).hasSize(3);

        saga.setCounterCount(CounterType.LORE, 2);
        advanceToNextChapter();
        harness.passBothPriorities();
        assertThat(findDaleks()).hasSize(6);
    }

    @Test
    @DisplayName("The target opponent can choose the Daleks' destruction and the life loss")
    void opponentCanChooseDalekDestructionAndLifeLoss() {
        Permanent saga = addSagaWithLore(0);
        advanceToNextChapter();
        harness.passBothPriorities();
        Permanent nonDalek = harness.addToBattlefieldAndReturn(player1, new Cybermat());
        Permanent dalek = findDaleks().getFirst();
        saga.setCounterCount(CounterType.LORE, 3);
        harness.setLife(player2, 20);

        advanceToNextChapter();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.handleListChoice(player2, DESTROY_DALEKS);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(dalek);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(nonDalek);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("The target opponent can choose the non-Daleks' destruction")
    void opponentCanChooseNonDalekDestruction() {
        Permanent saga = addSagaWithLore(0);
        advanceToNextChapter();
        harness.passBothPriorities();
        Permanent nonDalek = harness.addToBattlefieldAndReturn(player1, new Cybermat());
        Permanent dalek = findDaleks().getFirst();
        saga.setCounterCount(CounterType.LORE, 3);
        harness.setLife(player2, 20);

        advanceToNextChapter();

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, DESTROY_NON_DALEKS);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(dalek);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(nonDalek);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A chapter counts the lore counters as it resolves")
    void chapterCountsLoreCountersWhenItResolves() {
        Permanent saga = addSagaWithLore(0);
        advanceToNextChapter();
        saga.setCounterCount(CounterType.LORE, 3);

        harness.passBothPriorities();

        assertThat(findDaleks()).hasSize(3);
    }

    @Test
    @DisplayName("A chapter uses the last-known lore counters after the Saga leaves")
    void chapterUsesLastKnownLoreCountersAfterSagaLeaves() {
        Permanent saga = addSagaWithLore(1);
        advanceToNextChapter();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .sacrificePermanentToGraveyard(gd, saga));

        harness.passBothPriorities();

        assertThat(findDaleks()).hasSize(2);
        harness.assertInGraveyard(player1, "Genesis of the Daleks");
    }

    @Test
    @DisplayName("The Dalek choice counts earlier deaths with their power as they died")
    void dalekChoiceIncludesEarlierDeathsAndPowerAtDeath() {
        Permanent saga = addSagaWithLore(1);
        advanceToNextChapter();
        harness.passBothPriorities();
        Permanent earlierDeath = findDaleks().getFirst();
        earlierDeath.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .sacrificePermanentToGraveyard(gd, earlierDeath));
        saga.setCounterCount(CounterType.LORE, 3);

        advanceToNextChapter();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, DESTROY_DALEKS);

        assertThat(findDaleks()).isEmpty();
        harness.assertLife(player2, 12);
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Genesis of the Daleks");
    }

    @Test
    @DisplayName("The non-Dalek choice destroys creatures on both battlefields and spares Daleks")
    void nonDalekChoiceDestroysCreaturesOnBothBattlefieldsAndSparesDaleks() {
        Permanent saga = addSagaWithLore(0);
        advanceToNextChapter();
        harness.passBothPriorities();
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new Cybermat());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new Cybermat());
        Permanent opposingSaga = castOpposingSagaWithChapterOne();
        saga.setCounterCount(CounterType.LORE, 3);

        advanceToNextChapter();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, DESTROY_NON_DALEKS);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposingCreature)
                .contains(opposingSaga).anyMatch(p -> p.getCard().getName().equals("Dalek"));
        assertThat(findDaleks()).hasSize(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The Dalek choice counts Daleks controlled by either player")
    void dalekChoiceCountsDaleksControlledByEitherPlayer() {
        Permanent saga = addSagaWithLore(0);
        advanceToNextChapter();
        harness.passBothPriorities();
        Permanent opposingSaga = castOpposingSagaWithChapterOne();
        saga.setCounterCount(CounterType.LORE, 3);

        advanceToNextChapter();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, DESTROY_DALEKS);

        assertThat(findDaleks()).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingSaga)
                .noneMatch(p -> p.getCard().getName().equals("Dalek"));
        harness.assertLife(player2, 14);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The Dalek choice can be chosen with no Daleks")
    void opponentCanChooseDalekDestructionWithNoDaleks() {
        addSagaWithLore(3);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new Cybermat());

        advanceToNextChapter();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, DESTROY_DALEKS);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Genesis of the Daleks");
    }

    @Test
    @DisplayName("The Valeyard still makes the opponent choose again after the first choice destroyed it")
    void valeyardRepeatsTheChoiceThoughTheFirstDestroyedIt() {
        Permanent saga = addSagaWithLore(0);
        advanceToNextChapter();
        harness.passBothPriorities();
        harness.addToBattlefield(player1, new TheValeyard());
        saga.setCounterCount(CounterType.LORE, 3);

        advanceToNextChapter();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, DESTROY_NON_DALEKS);
        harness.assertInGraveyard(player1, "The Valeyard");
        assertThat(findDaleks()).hasSize(1);

        harness.handleListChoice(player2, DESTROY_DALEKS);

        assertThat(findDaleks()).isEmpty();
        harness.assertLife(player2, 17);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private Permanent castOpposingSagaWithChapterOne() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new GenesisOfTheDaleks(), "{4}{B}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Genesis of the Daleks"))
                .findFirst().orElseThrow();
    }

    private Permanent addSagaWithLore(int lore) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new GenesisOfTheDaleks());
        saga.setCounterCount(CounterType.LORE, lore);
        return saga;
    }

    private java.util.List<Permanent> findDaleks() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Dalek"))
                .toList();
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
    }
}
