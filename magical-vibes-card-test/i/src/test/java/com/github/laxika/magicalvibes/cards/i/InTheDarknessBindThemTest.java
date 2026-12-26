package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.b.BeastWithin;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.RingState;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({InTheDarknessBindThem.class, GrizzlyBears.class, BeastWithin.class, Forest.class})
class InTheDarknessBindThemTest extends BaseCardTest {

    @Test
    void firstThreeChaptersCreateWraithsAndTemptTheRing() {
        Permanent saga = addSagaWithLore(0);

        for (int chapter = 1; chapter <= 3; chapter++) {
            advanceToNextChapter();

            List<Permanent> wraiths = findPermanents(player1, "Wraith");
            assertThat(wraiths).hasSize(chapter);
            Permanent latestWraith = wraiths.getLast();
            assertThat(gqs.getEffectivePower(gd, latestWraith)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, latestWraith)).isEqualTo(3);
            assertThat(gqs.effectiveCreatureSubtypes(gd, latestWraith)).contains(CardSubtype.WRAITH);
            assertThat(gqs.hasKeyword(gd, latestWraith, Keyword.MENACE)).isTrue();

            chooseRingBearer(latestWraith);
            resolveAllTriggers();
        }

        assertThat(gd.ringLevel(player1.getId())).isEqualTo(3);
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(3);
    }

    @Test
    void finalChapterStealsOneCreaturePerOpponentUntapsAndHastesThem() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentCreature.tap();
        Permanent saga = addSagaWithLore(3);

        advanceToNextChapter();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(opponentCreature.getId());
        assertThat(choice.validIds()).doesNotContain(ownCreature.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(opponentCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getId)
                .contains(opponentCreature.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(Permanent::getId)
                .doesNotContain(opponentCreature.getId());
        assertThat(opponentCreature.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isTrue();
        assertThat(gd.isStolenUntilEndOfTurn(opponentCreature.getId())).isTrue();

        chooseRingBearer(opponentCreature);
        resolveAllTriggers();
        assertThat(gd.ringLevel(player1.getId())).isEqualTo(1);
        assertThat(saga).isNotIn(gd.playerBattlefields.get(player1.getId()));

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(Permanent::getId)
                .contains(opponentCreature.getId());
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
        assertThat(gd.isStolenUntilEndOfTurn(opponentCreature.getId())).isFalse();
    }

    @Test
    void enteringTheBattlefieldTriggersTheFirstChapter() {
        harness.castFromHand(player1, new InTheDarknessBindThem(), "{2}{U}{B}{R}");
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent wraith = findPermanent(player1, "Wraith");
        assertThat(gd.ringLevel(player1.getId())).isEqualTo(1);
        assertThat(gd.ringBearerId(player1.getId())).isEqualTo(wraith.getId());
        assertThat(findPermanent(player1, "In the Darkness Bind Them")
                .getCounterCount(CounterType.LORE)).isEqualTo(1);
    }

    @Test
    void finalChapterWithNoCreaturesStillTemptsTheRing() {
        Permanent saga = addSagaWithLore(3);

        advanceToNextChapter();
        resolveAllTriggers();

        assertThat(gd.ringLevel(player1.getId())).isEqualTo(1);
        assertThat(gd.ringBearerId(player1.getId())).isNull();
        assertThat(saga).isNotIn(gd.playerBattlefields.get(player1.getId()));
    }

    @Test
    void finalChapterCanChooseZeroTargetsEvenWhenOpponentHasCreatures() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentCreature.tap();
        addSagaWithLore(3);

        advanceToNextChapter();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentCreature);
        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
        assertThat(gd.ringLevel(player1.getId())).isEqualTo(1);
    }

    @Test
    void finalChapterCannotTakeTwoCreaturesFromTheSameOpponent() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        second.tap();
        addSagaWithLore(3);

        advanceToNextChapter();
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(second).doesNotContain(first);
        assertThat(second.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.HASTE)).isFalse();
        assertThat(gd.ringBearerId(player1.getId())).isEqualTo(first.getId());
    }

    @Test
    void finalChapterDoesNotTemptTheRingWhenItsOnlyTargetBecomesIllegal() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent saga = addSagaWithLore(3);
        harness.setHand(player2, List.of(new BeastWithin()));

        advanceToNextChapter();
        harness.handleMultiplePermanentsChosen(player1, List.of(opponentCreature.getId()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, opponentCreature.getId());
        resolveAllTriggers();

        assertThat(gd.ringLevel(player1.getId())).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(findPermanents(player2, "Beast")).hasSize(1);
        assertThat(saga).isNotIn(gd.playerBattlefields.get(player1.getId()));
    }

    @Test
    @DisplayName("Keeps the Ring-bearer when the Ring tempts you and no creature can be chosen")
    void keepsTheRingBearerWhenNoCreatureCanBeChosen() {
        Permanent formerCreature = harness.addToBattlefieldAndReturn(player1, new Forest());
        gd.ringStates.put(player1.getId(), new RingState(1, formerCreature.getId()));
        addSagaWithLore(3);

        advanceToNextChapter();
        resolveAllTriggers();

        assertThat(gd.ringLevel(player1.getId())).isEqualTo(2);
        assertThat(gd.ringBearerId(player1.getId())).isEqualTo(formerCreature.getId());
    }

    private Permanent addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new InTheDarknessBindThem());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void chooseRingBearer(Permanent creature) {
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (choice != null) {
            assertThat(choice.validPermanentIds()).contains(creature.getId());
            harness.handlePermanentChosen(player1, creature.getId());
        }
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
