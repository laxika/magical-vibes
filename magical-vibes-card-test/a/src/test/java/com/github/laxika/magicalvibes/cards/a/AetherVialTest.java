package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DroolingOgre;
import com.github.laxika.magicalvibes.cards.i.IvyElemental;
import com.github.laxika.magicalvibes.cards.l.LeoninBola;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherVial.class, CrazedGoblin.class, DroolingOgre.class, IvyElemental.class, LeoninBola.class,
        Ornithopter.class})
class AetherVialTest extends BaseCardTest {

    @Test
    @DisplayName("Accepting the upkeep trigger puts a charge counter on Aether Vial")
    void upkeepAcceptedAddsChargeCounter() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(vial.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining the upkeep trigger leaves Aether Vial unchanged")
    void upkeepDeclinedDoesNotAddChargeCounter() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(vial.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Triggers only during its controller's upkeep")
    void doesNotTriggerOnOpponentUpkeep() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(vial.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Puts a creature with matching mana value onto the battlefield")
    void putsCreatureWithMatchingManaValue() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 2);
        harness.setHand(player1, List.of(new DroolingOgre(), new CrazedGoblin()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Drooling Ogre");
        harness.assertInHand(player1, "Crazed Goblin");
        assertThat(vial.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Does not offer a creature with a different mana value")
    void requiresMatchingManaValue() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 2);
        harness.setHand(player1, List.of(new CrazedGoblin()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Crazed Goblin");
        harness.assertInHand(player1, "Crazed Goblin");
    }

    @Test
    @DisplayName("May decline to put a matching creature onto the battlefield")
    void mayDeclineMatchingCreature() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 2);
        harness.setHand(player1, List.of(new DroolingOgre()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        harness.assertNotOnBattlefield(player1, "Drooling Ogre");
        harness.assertInHand(player1, "Drooling Ogre");
        assertThat(vial.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Does not offer a noncreature card with matching mana value")
    void requiresCreatureCard() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of(new LeoninBola()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Leonin Bola");
        harness.assertInHand(player1, "Leonin Bola");
    }

    @Test
    @DisplayName("With no charge counters, puts a creature with mana value 0 onto the battlefield")
    @CardUsed({AetherVial.class, Ornithopter.class})
    void putsZeroManaValueCreatureWithoutCounters() {
        harness.addToBattlefield(player1, new AetherVial());
        harness.setHand(player1, List.of(new Ornithopter()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Ornithopter");
        harness.assertNotInHand(player1, "Ornithopter");
    }

    @Test
    @DisplayName("Treats X as 0 in the mana cost of a creature card in hand")
    @CardUsed({AetherVial.class, IvyElemental.class})
    void treatsXAsZeroInHand() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of(new IvyElemental()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        // It enters with X = 0, so it is a 0/0 without counters and dies at once.
        harness.assertNotInHand(player1, "Ivy Elemental");
        harness.assertInGraveyard(player1, "Ivy Elemental");
    }

    @Test
    @DisplayName("Uses the number of charge counters at resolution rather than activation")
    void usesCounterCountAtResolution() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of(new DroolingOgre(), new CrazedGoblin()));

        harness.activateAbility(player1, 0, 0, null, null);
        vial.setCounterCount(CounterType.CHARGE, 2);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Drooling Ogre");
        harness.assertNotInHand(player1, "Drooling Ogre");
        harness.assertInHand(player1, "Crazed Goblin");
    }

    @Test
    @DisplayName("Uses the last counter count when Aether Vial leaves before resolution")
    void usesLastKnownCounterCountAfterSourceLeaves() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of(new DroolingOgre(), new CrazedGoblin()));

        harness.activateAbility(player1, 0, 0, null, null);
        vial.setCounterCount(CounterType.CHARGE, 2);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, vial);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Aether Vial");
        harness.assertOnBattlefield(player1, "Drooling Ogre");
        harness.assertInHand(player1, "Crazed Goblin");
    }

    @Test
    @DisplayName("A replacement Aether Vial does not supply the departed source's counter count")
    void usesDepartedSourceRatherThanAnotherVial() {
        Permanent vial = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        vial.setCounterCount(CounterType.CHARGE, 2);
        harness.setHand(player1, List.of(new DroolingOgre(), new CrazedGoblin()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, vial);
        Permanent replacement = harness.addToBattlefieldAndReturn(player1, new AetherVial());
        replacement.setCounterCount(CounterType.CHARGE, 1);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Drooling Ogre");
        harness.assertInHand(player1, "Crazed Goblin");
        assertThat(replacement.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
        assertThat(replacement.isTapped()).isFalse();
    }
}
