package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcticWolves.class, Unsummon.class})
class ArcticWolvesTest extends BaseCardTest {

    @BeforeEach
    void giveBothPlayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Entering the battlefield draws a card")
    void enteringDrawsACard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new ArcticWolves()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        // Cast one card out of hand, drew one back.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        harness.assertOnBattlefield(player1, "Arctic Wolves");
    }

    @Test
    @DisplayName("Cumulative upkeep puts an age counter on and can be paid")
    void cumulativeUpkeepPaid() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(wolves.getCounterCount(CounterType.AGE)).isEqualTo(1);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wolves);
    }

    @Test
    @DisplayName("Cumulative upkeep costs two mana for each age counter")
    void cumulativeUpkeepCostScalesWithAgeCounters() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.handleMayAbilityChosen(player1, true);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(wolves.getCounterCount(CounterType.AGE)).isEqualTo(2);
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wolves);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Cumulative upkeep triggers only during its controller's upkeep")
    void triggersOnlyDuringControllersUpkeep() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(wolves.getCounterCount(CounterType.AGE)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wolves);
    }

    @Test
    @DisplayName("Declining the cumulative upkeep sacrifices it")
    void declineSacrifices() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(wolves);
        harness.assertInGraveyard(player1, "Arctic Wolves");
    }

    @Test
    @DisplayName("Entering without being cast draws only for its controller")
    void enteringWithoutBeingCastDrawsForController() {
        ArcticWolves drawnCard = new ArcticWolves();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(drawnCard, new ArcticWolves()));

        harness.enterBattlefieldAndReturn(player2, new ArcticWolves());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(drawnCard);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player2, "Arctic Wolves");
    }

    @Test
    @DisplayName("Insufficient mana cannot pay cumulative upkeep")
    void insufficientManaSacrifices() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(wolves);
        harness.assertInGraveyard(player1, "Arctic Wolves");
    }

    @Test
    @DisplayName("Paying for only some of the age counters does not save it")
    void partialPaymentSacrifices() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());
        wolves.setCounterCount(CounterType.AGE, 1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(wolves.getCounterCount(CounterType.AGE)).isEqualTo(2);
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(wolves);
        harness.assertInGraveyard(player1, "Arctic Wolves");
    }

    @Test
    @CardUsed({ArcticWolves.class, Unsummon.class})
    @DisplayName("Cumulative upkeep asks for no payment if it left the battlefield in response")
    void leavingInResponseToCumulativeUpkeep() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, wolves.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Arctic Wolves");
        harness.assertNotInGraveyard(player1, "Arctic Wolves");
    }

    @Test
    @CardUsed({ArcticWolves.class, Unsummon.class})
    @DisplayName("The enters ability still draws if it left the battlefield in response")
    void leavingInResponseToEntersAbilityStillDraws() {
        ArcticWolves drawnCard = new ArcticWolves();
        ArcticWolves castCard = new ArcticWolves();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(drawnCard, new ArcticWolves()));
        harness.setHand(player1, List.of(castCard, new Unsummon()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Arctic Wolves"));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(castCard, drawnCard);
        harness.assertNotOnBattlefield(player1, "Arctic Wolves");
    }

    @Test
    @DisplayName("Generic cumulative upkeep can be paid with colorless mana")
    void cumulativeUpkeepCanBePaidWithColorlessMana() {
        Permanent wolves = harness.addToBattlefieldAndReturn(player1, new ArcticWolves());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wolves);
        assertThat(wolves.getCounterCount(CounterType.AGE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }
}
