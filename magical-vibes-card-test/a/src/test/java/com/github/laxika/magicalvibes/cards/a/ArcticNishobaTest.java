package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChillToTheBone;
import com.github.laxika.magicalvibes.cards.s.Sunscour;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcticNishoba.class, ChillToTheBone.class, Sunscour.class})
class ArcticNishobaTest extends BaseCardTest {

    @BeforeEach
    void giveBothPlayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Cumulative upkeep can be paid with white mana")
    void cumulativeUpkeepCanBePaidWithWhiteMana() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(nishoba.getCounterCount(CounterType.AGE)).isEqualTo(2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(nishoba);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Cumulative upkeep can be paid with green mana")
    void cumulativeUpkeepCanBePaidWithGreenMana() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(nishoba.getCounterCount(CounterType.AGE)).isEqualTo(2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(nishoba);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Declining cumulative upkeep sacrifices it and gains twice its age counters in life")
    void decliningCumulativeUpkeepSacrificesItAndGainsLife() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 2);
        nishoba.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setLife(player1, 20);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(nishoba.getCounterCount(CounterType.AGE)).isEqualTo(3);

        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(nishoba);
        harness.assertLife(player1, 26);
    }

    @Test
    @DisplayName("Cumulative upkeep can mix green and white payments")
    void cumulativeUpkeepCanMixGreenAndWhiteMana() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 1);
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(nishoba.getCounterCount(CounterType.AGE)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(nishoba);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Mana for only one of two age counters can't be paid as a partial payment, so it is sacrificed")
    void partialPaymentSacrificesIt() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 1);
        harness.setLife(player1, 20);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Arctic Nishoba");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Cumulative upkeep can't be paid with mana that is neither green nor white")
    void cumulativeUpkeepCannotBePaidWithOtherColors() {
        harness.addToBattlefield(player1, new ArcticNishoba());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Arctic Nishoba");
    }

    @Test
    @DisplayName("Cumulative upkeep doesn't trigger during an opponent's upkeep")
    void cumulativeUpkeepDoesNotTriggerDuringOpponentsUpkeep() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(nishoba.getCounterCount(CounterType.AGE)).isZero();
    }

    @Test
    @DisplayName("Dying in response to cumulative upkeep counts only the age counters it already had")
    void dyingInResponseToCumulativeUpkeepCountsExistingAgeCounters() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 2);
        harness.setLife(player1, 20);

        advanceToUpkeep(player1);
        harness.setHand(player1, List.of(new ChillToTheBone()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castInstant(player1, 0, nishoba.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arctic Nishoba");
        harness.passBothPriorities();
        harness.assertLife(player1, 24);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Death without age counters gains no life")
    void deathWithoutAgeCountersGainsNoLife() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setLife(player1, 20);
        harness.castFromHand(player1, new Sunscour(), "{5}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arctic Nishoba");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Death trigger gains twice the age counters")
    void deathTriggerGainsTwiceTheAgeCounters() {
        Permanent nishoba = harness.addToBattlefieldAndReturn(player1, new ArcticNishoba());
        nishoba.setCounterCount(CounterType.AGE, 3);
        nishoba.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setLife(player1, 20);

        harness.castFromHand(player1, new Sunscour(), "{5}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(nishoba);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nishoba.getCard());
        harness.assertLife(player1, 26);
    }
}
