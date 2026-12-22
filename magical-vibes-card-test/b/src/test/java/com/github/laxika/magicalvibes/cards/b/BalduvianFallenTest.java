package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalduvianFallen.class, Humble.class})
class BalduvianFallenTest extends BaseCardTest {

    @BeforeEach
    void giveBothPlayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Paying cumulative upkeep after Balduvian Fallen lost all abilities doesn't trigger the boost")
    void losingAbilitiesInResponseStopsBoostTrigger() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, fallen.getId());

        // The cumulative upkeep ability is already on the stack, so it still resolves.
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(fallen.getCounterCount(CounterType.AGE)).isEqualTo(1);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.withAutoStop(TurnStep.UPKEEP,
                () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(fallen);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isZero();
    }

    @Test
    @DisplayName("Paying cumulative upkeep boosts Balduvian Fallen for black and red mana spent")
    void payingCumulativeUpkeepBoostsForBlackAndRedMana() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());
        fallen.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(fallen.getCounterCount(CounterType.AGE)).isEqualTo(2);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, fallen)).isZero();
    }

    @Test
    @DisplayName("Cumulative upkeep boost does not count colorless mana and wears off at cleanup")
    void boostCountsOnlyBlackAndRedAndWearsOff() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());
        fallen.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isEqualTo(1);

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isZero();
    }

    @Test
    @DisplayName("Cumulative upkeep triggers only during Balduvian Fallen's controller's upkeep")
    void cumulativeUpkeepTriggersOnlyDuringControllersUpkeep() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());

        advanceToUpkeep(player2);

        assertThat(fallen.getCounterCount(CounterType.AGE)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(fallen);
    }

    @Test
    @DisplayName("Declining cumulative upkeep sacrifices Balduvian Fallen")
    void decliningCumulativeUpkeepSacrifices() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fallen);
        harness.assertInGraveyard(player1, "Balduvian Fallen");
    }

    @Test
    @DisplayName("Paying upkeep puts a separate boost trigger on the stack before the boost applies")
    void paymentBoostCanBeRespondedTo() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.withAutoStop(TurnStep.UPKEEP,
                () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isZero();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, fallen)).isZero();
    }

    @Test
    @DisplayName("White, blue, and green mana pay cumulative upkeep without boosting power")
    void otherColoredManaDoesNotBoostPower() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());
        fallen.setCounterCount(CounterType.AGE, 2);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.withAutoStop(TurnStep.UPKEEP, () -> {
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });

        assertThat(fallen.getCounterCount(CounterType.AGE)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(fallen);
        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, fallen)).isZero();
    }

    @Test
    @DisplayName("Insufficient mana cannot partially pay cumulative upkeep or produce a boost")
    void insufficientManaSacrificesWithoutBoost() {
        Permanent fallen = harness.addToBattlefieldAndReturn(player1, new BalduvianFallen());
        fallen.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fallen);
        harness.assertInGraveyard(player1, "Balduvian Fallen");
        assertThat(PermanentGrants.powerBoostOf(gd, fallen)).isZero();
        assertThat(gd.stack).isEmpty();
    }
}
