package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.d.DeathWind;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchwingDragon.class, Cloudshift.class, DeathWind.class})
class ArchwingDragonTest extends BaseCardTest {

    private void advanceToEndStepWithEmptyLibraries(Player activePlayer) {
        harness.setLibrary(player1, new ArrayList<>());
        harness.setLibrary(player2, new ArrayList<>());
        advanceToEndStep(activePlayer);
    }

    @Test
    @DisplayName("Returns itself to its owner's hand at the end step")
    void returnsSelfToHandAtEndStep() {
        harness.addToBattlefield(player1, new ArchwingDragon());

        advanceToEndStepWithEmptyLibraries(player1);

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities(); // resolve trigger

        harness.assertNotOnBattlefield(player1, "Archwing Dragon");
        harness.assertInHand(player1, "Archwing Dragon");
    }

    @Test
    @DisplayName("Triggers at every end step, including an opponent's")
    void triggersOnOpponentEndStep() {
        harness.addToBattlefield(player1, new ArchwingDragon());

        advanceToEndStepWithEmptyLibraries(player2);

        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities(); // resolve trigger

        harness.assertNotOnBattlefield(player1, "Archwing Dragon");
        harness.assertInHand(player1, "Archwing Dragon");
    }

    @Test
    @DisplayName("Each Dragon returns only itself when its trigger resolves")
    void multipleDragonsReturnIndependently() {
        ArchwingDragon first = new ArchwingDragon();
        ArchwingDragon second = new ArchwingDragon();
        harness.addToBattlefield(player1, first);
        harness.addToBattlefield(player1, second);
        harness.setHand(player1, java.util.List.of());

        advanceToEndStepWithEmptyLibraries(player1);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Archwing Dragon");
        assertThat(gd.playerHands.get(player1.getId())).contains(first, second);
    }

    @Test
    @DisplayName("A stolen Dragon returns to its owner rather than its controller")
    void stolenDragonReturnsToOwner() {
        Permanent dragon = harness.addToBattlefieldAndReturn(player2, new ArchwingDragon());
        setOwnerAndController(dragon, player1, player2);

        advanceToEndStepWithEmptyLibraries(player2);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Archwing Dragon");
        harness.assertInHand(player1, "Archwing Dragon");
        harness.assertNotInHand(player2, "Archwing Dragon");
    }

    @Test
    @DisplayName("A Dragon entering after the end step begins waits until the next end step")
    void enteringDuringEndStepDoesNotTriggerImmediately() {
        advanceToEndStepWithEmptyLibraries(player1);
        harness.enterBattlefieldAndReturn(player1, new ArchwingDragon());

        assertThat(gd.stack).isEmpty();
        harness.passUntil(TurnStep.CLEANUP);

        harness.assertOnBattlefield(player1, "Archwing Dragon");
        harness.assertNotInHand(player1, "Archwing Dragon");

        advanceToEndStepWithEmptyLibraries(player2);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Archwing Dragon");
        harness.assertInHand(player1, "Archwing Dragon");
    }

    @Test
    @CardUsed({ArchwingDragon.class, DeathWind.class})
    @DisplayName("A Dragon that dies in response to its trigger stays in the graveyard")
    void dragonKilledInResponseStaysInGraveyard() {
        Permanent dragon = harness.addToBattlefieldAndReturn(player1, new ArchwingDragon());
        advanceToEndStepWithEmptyLibraries(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new DeathWind()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castInstant(player1, 0, 4, dragon.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Archwing Dragon");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Archwing Dragon");
        harness.assertNotInHand(player1, "Archwing Dragon");
    }

    @Test
    @CardUsed({ArchwingDragon.class, Cloudshift.class})
    @DisplayName("A Dragon blinked in response to its trigger is a new object and stays on the battlefield")
    void dragonBlinkedInResponseIsNotReturned() {
        Permanent dragon = harness.addToBattlefieldAndReturn(player1, new ArchwingDragon());
        advanceToEndStepWithEmptyLibraries(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, dragon.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Archwing Dragon");
        harness.assertNotInHand(player1, "Archwing Dragon");
    }
}
