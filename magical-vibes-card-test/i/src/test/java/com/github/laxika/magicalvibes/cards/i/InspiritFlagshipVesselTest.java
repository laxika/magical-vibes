package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({InspiritFlagshipVessel.class, GrizzlyBears.class, Millstone.class, Humility.class})
class InspiritFlagshipVesselTest extends BaseCardTest {

    @Test
    @DisplayName("Station adds charge counters equal to the tapped creature's power")
    void stationAddsChargeCounters() {
        Permanent vessel = harness.addToBattlefieldAndReturn(player1, new InspiritFlagshipVessel());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setSummoningSick(false);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(vessel.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Nested
    @DisplayName("1+ beginning-of-combat counters")
    class CombatTrigger {

        @Test
        @DisplayName("Puts a +1/+1 counter on another artifact you control")
        void putsPlusOneCounterOnOwnArtifact() {
            addVessel(1);
            Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());

            advanceToBeginningOfCombat(player1);
            harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
            harness.passBothPriorities();
            harness.handleListChoice(player1, "Put a +1/+1 counter on it");

            assertThat(artifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(artifact.getCounterCount(CounterType.CHARGE)).isZero();
        }

        @Test
        @DisplayName("Can put two charge counters on an artifact an opponent controls")
        void putsChargeCountersOnOpposingArtifact() {
            addVessel(1);
            Permanent opposingArtifact = harness.addToBattlefieldAndReturn(player2, new Millstone());

            advanceToBeginningOfCombat(player1);
            harness.handleMultiplePermanentsChosen(player1, List.of(opposingArtifact.getId()));
            harness.passBothPriorities();
            harness.handleListChoice(player1, "Put two charge counters on it");

            assertThat(opposingArtifact.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
            assertThat(opposingArtifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Choosing no target asks for no mode and puts no counters")
        void noTargetAsksForNoMode() {
            Permanent vessel = addVessel(1);
            Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());

            advanceToBeginningOfCombat(player1);
            harness.handleMultiplePermanentsChosen(player1, List.of());
            harness.passBothPriorities();

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(artifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(artifact.getCounterCount(CounterType.CHARGE)).isZero();
            assertThat(vessel.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Cannot target Inspirit itself or a non-artifact")
        void cannotTargetItselfOrNonArtifact() {
            Permanent vessel = addVessel(1);
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player1, new Millstone());

            advanceToBeginningOfCombat(player1);

            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(vessel.getId())))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId())))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Does not trigger without a charge counter")
        void doesNotTriggerWithoutChargeCounters() {
            addVessel(0);
            Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());

            advanceToBeginningOfCombat(player1);

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.stack).isEmpty();
            assertThat(artifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(artifact.getCounterCount(CounterType.CHARGE)).isZero();
        }

        @Test
        @DisplayName("Does not trigger on an opponent's turn")
        void doesNotTriggerOnOpponentsTurn() {
            addVessel(1);
            harness.addToBattlefieldAndReturn(player1, new Millstone());

            advanceToBeginningOfCombat(player2);

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.stack).isEmpty();
        }
    }

    @Test
    @DisplayName("Becomes an artifact creature with flying only at eight or more charge counters")
    void eightPlusThresholdMakesFlyingCreature() {
        Permanent vessel = addVessel(7);

        assertThat(gqs.isCreature(gd, vessel)).isFalse();
        assertThat(gqs.hasKeyword(gd, vessel, Keyword.FLYING)).isFalse();

        vessel.setCounterCount(CounterType.CHARGE, 8);

        assertThat(gqs.isCreature(gd, vessel)).isTrue();
        assertThat(gqs.hasKeyword(gd, vessel, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Other artifacts you control have hexproof and indestructible")
    void protectsOtherControlledArtifactsOnly() {
        Permanent vessel = addVessel(8);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());
        Permanent opposingArtifact = harness.addToBattlefieldAndReturn(player2, new Millstone());

        assertThat(gqs.hasKeyword(gd, vessel, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, vessel, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingArtifact, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingArtifact, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    private Permanent addVessel(int chargeCounters) {
        Permanent vessel = harness.addToBattlefieldAndReturn(player1, new InspiritFlagshipVessel());
        vessel.setCounterCount(CounterType.CHARGE, chargeCounters);
        return vessel;
    }

    private void advanceToBeginningOfCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Other artifacts get no keywords below eight charge counters")
    void grantsNothingBelowEightCounters() {
        addVessel(7);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());

        assertThat(gqs.hasKeyword(gd, artifact, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Other artifacts keep the keywords with an earlier Humility, which the station ability outlives (CR 613.6)")
    void grantsKeywordsDespiteEarlierHumility() {
        harness.addToBattlefield(player2, new Humility());
        addVessel(8);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());

        assertThat(gqs.hasKeyword(gd, artifact, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.INDESTRUCTIBLE)).isTrue();
    }
}
