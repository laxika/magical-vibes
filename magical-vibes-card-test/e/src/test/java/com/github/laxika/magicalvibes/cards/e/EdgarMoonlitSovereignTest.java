package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({EdgarMoonlitSovereign.class, GrizzlyBears.class})
class EdgarMoonlitSovereignTest extends BaseCardTest {

    private void advanceToEndStepAndResolve(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        harness.passBothPriorities();
    }

    @Nested
    @DisplayName("End step trigger")
    class EndStepTrigger {

        @Test
        @DisplayName("Puts two +1/+1 counters on Edgar if you didn't cast a spell this turn")
        void addsCountersWhenNoSpellCast() {
            Permanent edgar = harness.addToBattlefieldAndReturn(player1, new EdgarMoonlitSovereign());

            advanceToEndStepAndResolve(player1);

            assertThat(edgar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Does nothing if you cast a spell this turn")
        void noCountersWhenSpellCast() {
            Permanent edgar = harness.addToBattlefieldAndReturn(player1, new EdgarMoonlitSovereign());
            castEarlierThisTurn(gd, player1.getId(), new GrizzlyBears());

            advanceToEndStepAndResolve(player1);

            assertThat(edgar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Does not trigger on an opponent's end step")
        void noCountersOnOpponentsEndStep() {
            Permanent edgar = harness.addToBattlefieldAndReturn(player1, new EdgarMoonlitSovereign());

            advanceToEndStepAndResolve(player2);

            assertThat(edgar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }
    }

    @Nested
    @DisplayName("Activated ability")
    class ActivatedAbility {

        @Test
        @DisplayName("Puts a +1/+1 counter on each creature you control that already has one")
        void boostsOnlyYourCreaturesWithCounters() {
            Permanent edgar = harness.addToBattlefieldAndReturn(player1, new EdgarMoonlitSovereign());
            Permanent withCounter = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            withCounter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            Permanent withoutCounter = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            opponentCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

            harness.addMana(player1, ManaColor.GREEN, 5);
            harness.activateAbility(player1, 0, 0, null, null);
            harness.passBothPriorities();

            assertThat(withCounter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(withoutCounter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(edgar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }
    }
}
