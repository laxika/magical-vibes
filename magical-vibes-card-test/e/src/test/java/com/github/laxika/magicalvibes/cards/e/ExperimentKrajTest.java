package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.c.CaptainSisay;
import com.github.laxika.magicalvibes.cards.d.DrudgeSkeletons;
import com.github.laxika.magicalvibes.cards.m.MarvinMurderousMimic;
import com.github.laxika.magicalvibes.cards.p.PlaxcasterFrogling;
import com.github.laxika.magicalvibes.cards.r.RobaranMercenaries;
import com.github.laxika.magicalvibes.cards.s.SimicRagworm;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ExperimentKraj.class, SimicRagworm.class, PlaxcasterFrogling.class, MarvinMurderousMimic.class,
        RobaranMercenaries.class, CaptainSisay.class, DrudgeSkeletons.class})
class ExperimentKrajTest extends BaseCardTest {

    private static final String KRAJ_ABILITY = "{T}: Put a +1/+1 counter on target creature.";
    private static final String SISAY_ABILITY =
            "{T}: Search your library for a legendary card, reveal that card, put it into your hand, then shuffle.";

    @Test
    @DisplayName("Gains and uses an activated ability from each other creature with a +1/+1 counter")
    void gainsActivatedAbilityFromCounteredCreature() {
        Permanent kraj = addCreatureReady(player1, new ExperimentKraj());
        Permanent ragworm = addCreatureReady(player2, new SimicRagworm());
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        kraj.tap();
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(kraj.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Stops gaining an activated ability when the creature loses its +1/+1 counter")
    void stopsGainingAbilityWhenCounterIsRemoved() {
        addCreatureReady(player1, new ExperimentKraj());
        Permanent ragworm = addCreatureReady(player2, new SimicRagworm());
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its tap ability puts a +1/+1 counter on a target creature")
    void putsCounterOnTargetCreature() {
        addCreatureReady(player1, new ExperimentKraj());
        Permanent ragworm = addCreatureReady(player2, new SimicRagworm());

        harness.activateAbility(player1, 0, 0, null, ragworm.getId());
        harness.passBothPriorities();

        assertThat(ragworm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Pays the copied activated ability with its required mana color")
    void copiedAbilityKeepsItsManaColor() {
        addCreatureReady(player1, new ExperimentKraj());
        Permanent ragworm = addCreatureReady(player2, new SimicRagworm());
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not copy its own activated ability when it has a +1/+1 counter")
    void doesNotCopyItsOwnActivatedAbility() {
        addCreatureReady(player1, new ExperimentKraj())
                .setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its tap ability cannot target a player")
    void tapAbilityRequiresCreatureTarget() {
        addCreatureReady(player1, new ExperimentKraj());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not gain an activated ability from a creature without a counter")
    void doesNotGainAbilityFromCreatureWithoutCounter() {
        addCreatureReady(player1, new ExperimentKraj());
        addCreatureReady(player2, new SimicRagworm());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not gain an activated ability from a creature with a counter other than +1/+1")
    void doesNotGainAbilityFromCreatureWithDifferentCounter() {
        addCreatureReady(player1, new ExperimentKraj());
        addCreatureReady(player2, new SimicRagworm())
                .setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can put a +1/+1 counter on itself, tapping as it activates")
    void canPutCounterOnItselfAndPaysTapCost() {
        Permanent kraj = addCreatureReady(player1, new ExperimentKraj());

        harness.activateAbility(player1, 0, 0, null, kraj.getId());

        assertThat(kraj.isTapped()).isTrue();
        assertThat(kraj.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();
        assertThat(kraj.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Gains a creature's ability as soon as its own ability gives that creature a counter")
    void gainsAbilityImmediatelyAfterItsCounterAbilityResolves() {
        Permanent kraj = addCreatureReady(player1, new ExperimentKraj());
        Permanent ragworm = addCreatureReady(player1, new SimicRagworm());
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 0, null, ragworm.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(kraj.isTapped()).isFalse();
        assertThat(ragworm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A gained ability already activated resolves after the lender loses its counter")
    void activatedCopiedAbilityStillResolvesAfterCounterIsRemoved() {
        Permanent kraj = addCreatureReady(player1, new ExperimentKraj());
        Permanent ragworm = addCreatureReady(player2, new SimicRagworm());
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        kraj.tap();
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        harness.passBothPriorities();

        assertThat(kraj.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Gains a targeted ability alongside another creature's ability")
    void gainsTargetedAbilityAlongsideAnotherCreaturesAbility() {
        Permanent kraj = addCreatureReady(player1, new ExperimentKraj());
        kraj.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent ragworm = addCreatureReady(player2, new SimicRagworm());
        ragworm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent frogling = addCreatureReady(player2, new PlaxcasterFrogling());
        frogling.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        kraj.tap();

        harness.activateAbility(player1, 0, 2, null, kraj.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, kraj, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, frogling, Keyword.SHROUD)).isFalse();
        assertThat(kraj.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A gained targeted ability keeps its target restriction")
    void copiedTargetedAbilityKeepsItsTargetRestriction() {
        Permanent kraj = addCreatureReady(player1, new ExperimentKraj());
        Permanent frogling = addCreatureReady(player2, new PlaxcasterFrogling());
        frogling.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, kraj.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Nested
    @DisplayName("Borrowing from other ability borrowers")
    class BorrowingFromBorrowers {

        @Test
        @DisplayName("Of two Experiment Krajs lending to each other, the earlier gains only the later one's printed ability")
        void earlierKrajOfALoopGainsOnlyThePrintedAbility() {
            Permanent earlier = addCreatureReady(player1, new ExperimentKraj());
            earlier.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            Permanent later = addCreatureReady(player2, new ExperimentKraj());
            later.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

            assertThat(borrowedAbilities(earlier)).containsExactly(KRAJ_ABILITY);
        }

        @Test
        @DisplayName("Of two Experiment Krajs lending to each other, the later also gains its own ability back through the earlier")
        void laterKrajOfALoopGainsWhatTheEarlierBorrowed() {
            Permanent earlier = addCreatureReady(player1, new ExperimentKraj());
            earlier.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            Permanent later = addCreatureReady(player2, new ExperimentKraj());
            later.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

            assertThat(borrowedAbilities(later)).containsExactly(KRAJ_ABILITY, KRAJ_ABILITY);
        }

        @Test
        @DisplayName("Borrows what a later borrower it depends on borrowed, when that borrower doesn't borrow from it")
        void appliesAfterALaterBorrowerItDependsOn() {
            Permanent kraj = addCreatureReady(player2, new ExperimentKraj());
            addCreatureReady(player1, new MarvinMurderousMimic())
                    .setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            addCreatureReady(player1, new DrudgeSkeletons());

            assertThat(borrowedAbilities(kraj)).containsExactly("{B}: Regenerate Drudge Skeletons.");
        }

        @Test
        @DisplayName("Waits for a loop of two other borrowers it depends on, which apply in timestamp order")
        void waitsForALoopItDependsOn() {
            Permanent kraj = addCreatureReady(player1, new ExperimentKraj());
            Permanent marvin = addCreatureReady(player1, new MarvinMurderousMimic());
            marvin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            Permanent robaran = addCreatureReady(player1, new RobaranMercenaries());
            robaran.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            addCreatureReady(player1, new CaptainSisay());

            // Kraj's borrowing would change nothing before the others apply, so Marvin's and Robaran's don't depend
            // on it; they depend on each other (a loop, applied in timestamp order), and Kraj's waits for both.
            assertThat(borrowedAbilities(marvin)).containsExactlyInAnyOrder(KRAJ_ABILITY, SISAY_ABILITY);
            assertThat(borrowedAbilities(robaran)).containsExactlyInAnyOrder(
                    KRAJ_ABILITY, KRAJ_ABILITY, SISAY_ABILITY, SISAY_ABILITY);
            assertThat(borrowedAbilities(kraj)).containsExactlyInAnyOrder(
                    KRAJ_ABILITY, KRAJ_ABILITY, KRAJ_ABILITY, SISAY_ABILITY, SISAY_ABILITY, SISAY_ABILITY);
        }

        private List<String> borrowedAbilities(Permanent borrower) {
            return gqs.computeStaticBonus(gd, borrower).grantedActivatedAbilities().stream()
                    .map(ActivatedAbility::getDescription)
                    .toList();
        }
    }
}
