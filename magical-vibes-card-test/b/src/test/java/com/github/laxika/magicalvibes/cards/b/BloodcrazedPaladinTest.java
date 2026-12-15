package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import com.github.laxika.magicalvibes.model.CounterType;

@CardUsed({BloodcrazedPaladin.class, GrizzlyBears.class, Shock.class})
class BloodcrazedPaladinTest extends BaseCardTest {

    @Test
    @DisplayName("Enters as 1/1 with no counters when no creatures died this turn")
    void entersWithNoCountersWhenNoDeaths() {
        harness.setHand(player1, List.of(new BloodcrazedPaladin()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Bloodcrazed Paladin");
        assertThat(paladin).isNotNull();
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Enters with counters equal to total creature deaths this turn from controller's side")
    void entersWithCountersFromControllerDeaths() {
        // Simulate 2 creature deaths on player1's side
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);

        harness.setHand(player1, List.of(new BloodcrazedPaladin()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Bloodcrazed Paladin");
        assertThat(paladin).isNotNull();
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Enters with counters counting opponent's creature deaths too")
    void entersWithCountersFromOpponentDeaths() {
        // Simulate 1 death on player1's side and 3 on player2's side
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);

        harness.setHand(player1, List.of(new BloodcrazedPaladin()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Bloodcrazed Paladin");
        assertThat(paladin).isNotNull();
        // Counts all deaths across all players: 1 + 3 = 4
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Enters with counters after killing a creature with Shock")
    void entersWithCountersAfterActualCreatureDeath() {
        // Put a Grizzly Bears on the battlefield for player2
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

        // Kill the Bears with Shock (2 damage to 2/2)
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, bearsId);
        harness.passBothPriorities();

        // Bears should be dead
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        // Now cast Bloodcrazed Paladin — should get 1 counter from the Bears death
        harness.setHand(player1, List.of(new BloodcrazedPaladin()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Bloodcrazed Paladin");
        assertThat(paladin).isNotNull();
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counts only deaths from this turn, not from previous turns")
    void doesNotCountDeathsFromPreviousTurns() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, bearsId);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        harness.setHand(player1, List.of(new BloodcrazedPaladin()));
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Bloodcrazed Paladin");
        assertThat(paladin).isNotNull();
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Flash allows casting during the opponent's upkeep")
    void canCastDuringOpponentsUpkeep() {
        harness.setHand(player1, List.of(new BloodcrazedPaladin()));
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Bloodcrazed Paladin")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Counts a creature that dies after casting but before entering")
    void countsDeathsWhilePaladinIsOnStack() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.setHand(player1, List.of(new BloodcrazedPaladin(), new Shock()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.castInstant(player1, 0, bearsId);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Bloodcrazed Paladin");

        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Bloodcrazed Paladin")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }
}
