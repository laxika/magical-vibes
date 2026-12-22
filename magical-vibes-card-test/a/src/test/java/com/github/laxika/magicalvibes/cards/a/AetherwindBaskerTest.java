package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FabricationModule;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherwindBasker.class, FabricationModule.class})
class AetherwindBaskerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering gives one energy for each creature you control")
    void getsEnergyForEachCreatureOnEntering() {
        addCreatureReady(player1, new AetherwindBasker());

        harness.castFromHand(player1, new AetherwindBasker(), "{4}{G}{G}{G}");
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Attacking gives one energy for each creature you control, attacking or not")
    void getsEnergyForEachCreatureOnAttacking() {
        Permanent basker = addCreatureReady(player1, new AetherwindBasker());
        addCreatureReady(player1, new AetherwindBasker());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(basker.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Paying one energy gives +1/+1 that wears off at end of turn")
    void paysEnergyForPlusOnePlusOneUntilEndOfTurn() {
        Permanent basker = addCreatureReady(player1, new AetherwindBasker());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gqs.getEffectivePower(gd, basker)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, basker)).isEqualTo(8);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, basker)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, basker)).isEqualTo(7);
    }

    @Test
    @DisplayName("The boost can't be activated without energy")
    void cannotActivateWithoutEnergy() {
        Permanent basker = addCreatureReady(player1, new AetherwindBasker());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one energy counter");
        assertThat(gqs.getEffectivePower(gd, basker)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, basker)).isEqualTo(7);
    }

    @Test
    @DisplayName("Entering alone counts itself but not opposing creatures")
    void enteringAloneCountsItselfButNotOpposingCreatures() {
        addCreatureReady(player2, new AetherwindBasker());

        harness.castFromHand(player1, new AetherwindBasker(), "{4}{G}{G}{G}");
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("The enters trigger counts creatures as it resolves, even after its source left")
    void enterTriggerCountsCreaturesAtResolutionEvenAfterSourceLeaves() {
        Permanent other = addCreatureReady(player1, new AetherwindBasker());
        harness.castFromHand(player1, new AetherwindBasker(), "{4}{G}{G}{G}");
        harness.passBothPriorities();
        Permanent entering = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> !permanent.getId().equals(other.getId()))
                .findFirst().orElseThrow();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, entering));
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The attack trigger gives no energy if you control no creatures as it resolves")
    void attackTriggerGivesNothingWhenNoCreaturesRemain() {
        Permanent basker = addCreatureReady(player1, new AetherwindBasker());
        addCreatureReady(player2, new AetherwindBasker());

        declareAttackers(List.of(0));
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, basker));
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Each attacking Basker counts every creature you control")
    void eachAttackingBaskerCountsAllControlledCreatures() {
        addCreatureReady(player1, new AetherwindBasker());
        addCreatureReady(player1, new AetherwindBasker());
        addCreatureReady(player2, new AetherwindBasker());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Energy for several creatures is got all at once, triggering Fabrication Module once, and noncreatures aren't counted")
    void energyIsGotAllAtOnceAndNoncreaturesAreNotCounted() {
        Permanent other = addCreatureReady(player1, new AetherwindBasker());
        harness.addToBattlefield(player1, new FabricationModule());

        harness.castFromHand(player1, new AetherwindBasker(), "{4}{G}{G}{G}");
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, other.getId());
        resolveAllTriggers();

        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Repeated activations pay energy immediately and boost only their source")
    void repeatedActivationsPayImmediatelyAndBoostOnlyTheirSource() {
        Permanent basker = addCreatureReady(player1, new AetherwindBasker());
        Permanent other = addCreatureReady(player1, new AetherwindBasker());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, basker)).isEqualTo(7);
        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, basker)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, basker)).isEqualTo(9);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(7);
    }

    @Test
    @DisplayName("The boost can be activated while the creature is tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent basker = harness.addToBattlefieldAndReturn(player1, new AetherwindBasker());
        basker.tap();
        gd.playerEnergyCounters.put(player1.getId(), 1);

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gqs.getEffectivePower(gd, basker)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, basker)).isEqualTo(8);
    }
}
