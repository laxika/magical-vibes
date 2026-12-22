package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BeaconOfUnrest;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.s.SculptingSteel;
import com.github.laxika.magicalvibes.cards.s.SolarArray;
import com.github.laxika.magicalvibes.cards.s.SylvokExplorer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundWanderer.class, Arachnoid.class, BeaconOfUnrest.class, Cancel.class, SculptingSteel.class,
        SolarArray.class, SylvokExplorer.class})
class ArcboundWandererTest extends BaseCardTest {

    @Test
    @DisplayName("Cast with only colorless mana, it enters without counters and dies")
    void colorlessOnlyCastingMakesItDieWithoutCounters() {
        harness.setHand(player1, List.of(new ArcboundWanderer()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Arcbound Wanderer");
        harness.assertInGraveyard(player1, "Arcbound Wanderer");
    }

    @Test
    @DisplayName("Modular adds every +1/+1 counter it had as it died to the target's own counters")
    void modularAddsAllCountersPresentAtDeathToExistingCounters() {
        Permanent wanderer = addCreatureReady(player1, new ArcboundWanderer());
        wanderer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 7);
        wanderer.setMarkedDamage(7);
        Permanent arachnoid = addCreatureReady(player1, new Arachnoid());
        arachnoid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, arachnoid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Arcbound Wanderer");
        assertThat(arachnoid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(9);
    }

    @Test
    @DisplayName("Enters with one +1/+1 counter for each of the five colors of mana spent")
    void sunburstPutsOneCounterForEachColorSpent() {
        harness.setHand(player1, List.of(new ArcboundWanderer()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent wanderer = findPermanent(player1, "Arcbound Wanderer");
        assertThat(wanderer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
    }

    @Test
    @DisplayName("Several mana of the same color count as one color")
    void sunburstCountsEachColorOnlyOnce() {
        harness.setHand(player1, List.of(new ArcboundWanderer()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent wanderer = findPermanent(player1, "Arcbound Wanderer");
        assertThat(wanderer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular can target an artifact creature but not a nonartifact creature")
    void modularMayPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent wanderer = addCreatureReady(player1, new ArcboundWanderer());
        wanderer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        wanderer.setMarkedDamage(4);
        Permanent arachnoid = addCreatureReady(player1, new Arachnoid());
        Permanent explorer = addCreatureReady(player1, new SylvokExplorer());

        harness.runStateBasedActions();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(arachnoid.getId()).doesNotContain(explorer.getId());

        harness.handlePermanentChosen(player1, arachnoid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(arachnoid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Declining modular puts no counters on the target")
    void modularMayBeDeclined() {
        Permanent wanderer = addCreatureReady(player1, new ArcboundWanderer());
        wanderer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        wanderer.setMarkedDamage(4);
        Permanent arachnoid = addCreatureReady(player1, new Arachnoid());

        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, arachnoid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(arachnoid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular can put its counters on an opponent's artifact creature")
    void modularMayPutItsCountersOnOpponentsArtifactCreature() {
        Permanent wanderer = addCreatureReady(player1, new ArcboundWanderer());
        wanderer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        wanderer.setMarkedDamage(4);
        Permanent arachnoid = addCreatureReady(player2, new Arachnoid());

        harness.runStateBasedActions();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(arachnoid.getId());

        harness.handlePermanentChosen(player1, arachnoid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(arachnoid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Modular still triggers when it dies without counters and then adds none")
    void modularStillTriggersWhenItHasNoCounters() {
        addCreatureReady(player1, new ArcboundWanderer());
        Permanent arachnoid = addCreatureReady(player1, new Arachnoid());

        harness.runStateBasedActions();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(arachnoid.getId());

        harness.handlePermanentChosen(player1, arachnoid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(arachnoid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had when -1/-1 counters reduce its toughness to 0")
    void modularCountsPlusCountersWhenMinusCountersKillIt() {
        Permanent wanderer = addCreatureReady(player1, new ArcboundWanderer());
        wanderer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        wanderer.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 3);
        Permanent arachnoid = addCreatureReady(player1, new Arachnoid());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Wanderer");
        harness.handlePermanentChosen(player1, arachnoid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(arachnoid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Returned from the graveyard after its spell was countered, it enters without counters and dies")
    void reanimatedAfterBeingCounteredGetsNoCounters() {
        ArcboundWanderer wanderer = new ArcboundWanderer();
        harness.setHand(player1, List.of(wanderer));
        addTwoColorPayment();
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, wanderer.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Wanderer");

        harness.setHand(player1, List.of(new BeaconOfUnrest()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castAndResolveSorcery(player1, 0, 0, wanderer.getId());

        harness.assertNotOnBattlefield(player1, "Arcbound Wanderer");
        harness.assertInGraveyard(player1, "Arcbound Wanderer");
    }

    @Test
    @DisplayName("Sunburst gained from Solar Array adds its own counters to those of modular—sunburst")
    void gainedSunburstWorksSeparately() {
        harness.addToBattlefield(player1, new SolarArray());
        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, ManaColor.WHITE.name());
        harness.setHand(player1, List.of(new ArcboundWanderer()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent wanderer = findPermanent(player1, "Arcbound Wanderer");
        assertThat(wanderer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Sculpting Steel copying it enters with a counter for each color of mana spent on Sculpting Steel")
    void copyCountsColorsSpentOnTheCopyingSpell() {
        Permanent original = addCreatureReady(player2, new ArcboundWanderer());
        original.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        harness.setHand(player1, List.of(new SculptingSteel()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());

        Permanent copy = findPermanent(player1, "Arcbound Wanderer");
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private void addTwoColorPayment() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
