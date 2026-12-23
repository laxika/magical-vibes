package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.Clockspinning;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.e.EerieUltimatum;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.r.Replenish;
import com.github.laxika.magicalvibes.cards.v.VedalkenOrrery;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarbaraWright.class, HistoryOfBenalia.class, Clockspinning.class, DoublingSeason.class,
        EerieUltimatum.class, Replenish.class, VedalkenOrrery.class, VorinclexMonstrousRaider.class})
class BarbaraWrightTest extends BaseCardTest {

    @Test
    @DisplayName("A Saga you control can enter with three lore counters and trigger only chapter III")
    void controlledSagaCanReadAheadToChapterThree() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.castFromHand(player1, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "3");

        Permanent saga = findPermanent(player1, "History of Benalia");
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(3);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
                    assertThat(entry.getDescription()).contains("chapter III");
                });
    }

    @Test
    @DisplayName("An opponent's Saga doesn't have read ahead")
    void readAheadDoesNotAffectOpponentSagas() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();

        Permanent saga = findPermanent(player2, "History of Benalia");
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getDescription()).contains("chapter I"));
    }

    @Test
    @DisplayName("Doubled entry counters trigger only the chapter equal to the number of lore counters")
    void doubledEntryCountersTriggerOnlyTheActualChapter() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.castFromHand(player1, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "1");

        assertThat(findPermanent(player1, "History of Benalia").getCounterCount(CounterType.LORE))
                .isEqualTo(2);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getDescription()).contains("chapter II"));
    }

    @Test
    @DisplayName("Two lore counters an effect adds on the entry turn trigger only the chapter reached")
    void addingMultipleLoreCountersOnEntryTurnTriggersOnlyFinalChapter() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.castFromHand(player1, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "1");
        harness.passBothPriorities();
        Permanent saga = findPermanent(player1, "History of Benalia");
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.setHand(player1, List.of(new Clockspinning()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, saga.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "lore counters");
        harness.handleListChoice(player1, "ADD");

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(3);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getDescription()).contains("chapter III"));
    }

    @Test
    @DisplayName("Choosing chapter I makes the Saga enter and resolve its first chapter normally")
    void choosingFirstChapterResolvesNormally() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.castFromHand(player1, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "1");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "History of Benalia").getCounterCount(CounterType.LORE))
                .isEqualTo(1);
        assertThat(countPermanents(player1, "Knight")).isEqualTo(1);
    }

    @Test
    @DisplayName("Choosing chapter II skips chapter I")
    void choosingMiddleChapterSkipsFirstChapter() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.castFromHand(player1, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "2");

        assertThat(findPermanent(player1, "History of Benalia").getCounterCount(CounterType.LORE))
                .isEqualTo(2);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getDescription()).contains("chapter II"));
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Knight")).isEqualTo(1);
    }

    @Test
    @DisplayName("A Saga entering at the same time as Barbara Wright enters with one lore counter and no choice")
    void sagaEnteringTogetherWithBarbaraDoesNotReadAhead() {
        harness.setGraveyard(player1, List.of(new BarbaraWright(), new HistoryOfBenalia()));
        harness.castFromHand(player1, new EerieUltimatum(), "{W}{W}{B}{B}{B}{G}{G}");
        harness.passBothPriorities();
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Barbara Wright");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanent(player1, "History of Benalia").getCounterCount(CounterType.LORE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Two Sagas entering at the same time each get their own chapter choice")
    void eachSimultaneouslyEnteringSagaGetsItsOwnChoice() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.setGraveyard(player1, List.of(new HistoryOfBenalia(), new HistoryOfBenalia()));
        harness.castFromHand(player1, new Replenish(), "{3}{W}");
        harness.passBothPriorities();

        harness.handleListChoice(player1, "2");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "2");

        assertThat(findPermanents(player1, "History of Benalia"))
                .extracting(saga -> saga.getCounterCount(CounterType.LORE))
                .containsExactly(2, 2);
    }

    @Test
    @DisplayName("Doubled precombat main phase lore counters on the entry turn trigger only the chapter reached")
    void doubledTurnBasedLoreCountersOnEntryTurnSkipTheMiddleChapter() {
        harness.addToBattlefield(player1, new BarbaraWright());
        harness.addToBattlefield(player1, new VedalkenOrrery());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new HistoryOfBenalia(), "{1}{W}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "1");
        // With chapter I resolved and nothing to do, the players are passed on into the main phase.
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.passBothPriorities();

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);

        assertThat(findPermanent(player1, "History of Benalia").getCounterCount(CounterType.LORE))
                .isEqualTo(3);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getDescription()).contains("chapter III"));
    }
}
