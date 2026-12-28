package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ClockworkDroid;
import com.github.laxika.magicalvibes.cards.f.FourKnocks;
import com.github.laxika.magicalvibes.cards.r.ReverseThePolarity;
import com.github.laxika.magicalvibes.cards.r.RoryWilliams;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({AllOfHistoryAllAtOnce.class, ClockworkDroid.class, FourKnocks.class, ReverseThePolarity.class,
        RoryWilliams.class})
class AllOfHistoryAllAtOnceTest extends BaseCardTest {

    @Test
    @DisplayName("Time travels once, adding a time counter to a permanent you control")
    void timeTravelsOnce() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        target.setCounterCount(CounterType.TIME, 1);
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ADD");

        assertThat(target.getCounterCount(CounterType.TIME)).isEqualTo(2);
    }

    @Test
    @DisplayName("Storm makes one copy when one spell was cast before it this turn")
    void stormCopiesForEachSpellCastBeforeItThisTurn() {
        castEarlierThisTurn(gd, player1.getId(), new ClockworkDroid());
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();

        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).hasSize(1);
    }

    @Test
    @DisplayName("Can remove, skip and add independently, ignoring opposing permanents and those without time counters")
    void canRemoveSkipAndAddIndependentlyWithoutAffectingIneligiblePermanents() {
        Permanent removed = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        Permanent skipped = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        Permanent added = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        Permanent withoutTime = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new ClockworkDroid());
        removed.setCounterCount(CounterType.TIME, 1);
        skipped.setCounterCount(CounterType.TIME, 2);
        added.setCounterCount(CounterType.TIME, 1);
        opponent.setCounterCount(CounterType.TIME, 1);
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        harness.handleListChoice(player1, "SKIP");
        harness.handleListChoice(player1, "ADD");

        assertThat(removed.getCounterCount(CounterType.TIME)).isZero();
        assertThat(skipped.getCounterCount(CounterType.TIME)).isEqualTo(2);
        assertThat(added.getCounterCount(CounterType.TIME)).isEqualTo(2);
        assertThat(withoutTime.getCounterCount(CounterType.TIME)).isZero();
        assertThat(opponent.getCounterCount(CounterType.TIME)).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Storm counts both players' spells, and each uncast copy time travels separately")
    void stormCountsBothPlayersSpellsAndEachCopyTimeTravelsSeparately() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        target.setCounterCount(CounterType.TIME, 2);
        castEarlierThisTurn(gd, player1.getId(), new ClockworkDroid());
        castEarlierThisTurn(gd, player2.getId(), new ClockworkDroid());
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).hasSize(2);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        assertThat(target.getCounterCount(CounterType.TIME)).isEqualTo(1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ADD");
        assertThat(target.getCounterCount(CounterType.TIME)).isEqualTo(2);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "SKIP");

        assertThat(target.getCounterCount(CounterType.TIME)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
        assertThat(CastHistory.countCast(gd.turnHistory())).isEqualTo(3);
    }

    @Test
    @DisplayName("Resolves without choices or copies when nothing is eligible and no spell was cast before it")
    void resolvesWithoutChoicesOrCopiesWhenNoObjectsAreEligibleAndNoPriorSpellsWereCast() {
        castAllOfHistoryAllAtOnce();
        harness.passBothPriorities();
        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).isEmpty();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "All of History, All at Once");
    }

    @Test
    @DisplayName("Time travels a card that gained suspend from its own cast trigger")
    void timeTravelsRorySuspendedByItsCastTrigger() {
        RoryWilliams rory = new RoryWilliams();
        harness.setHand(player1, List.of(rory));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).contains(
                Map.entry(rory.getId(), 3));
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ADD");
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).contains(
                Map.entry(rory.getId(), 4));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).contains(
                Map.entry(rory.getId(), 3));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't time travel an exiled card that has time counters but no suspend")
    void doesNotTimeTravelExiledCardsWithTimeCountersThatDoNotHaveSuspend() {
        ClockworkDroid exiled = new ClockworkDroid();
        harness.setExile(player1, List.of(exiled));
        gd.setExiledCardCounters(exiled.getId(), CounterType.TIME, 2);
        gd.exiledCardsWithNonSuspendTimeCounters.add(exiled.getId());
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME).get(exiled.getId())).isEqualTo(2);
        assertThat(gd.exiledCardsWithNonSuspendTimeCounters).contains(exiled.getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Time travels suspended cards you own but not an opponent's")
    void timeTravelsOwnedSuspendedCardsButNotOpponentsSuspendedCards() {
        ClockworkDroid owned = new ClockworkDroid();
        ClockworkDroid opponent = new ClockworkDroid();
        harness.setExile(player1, List.of(owned));
        harness.setExile(player2, List.of(opponent));
        gd.setExiledCardCounters(owned.getId(), CounterType.TIME, 2);
        gd.setExiledCardCounters(opponent.getId(), CounterType.TIME, 2);
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME).get(owned.getId())).isEqualTo(1);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME).get(opponent.getId())).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The original can't choose a permanent whose last time counter a copy removed")
    void originalCannotAddCountersToPermanentWhoseLastCounterWasRemovedByCopy() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        target.setCounterCount(CounterType.TIME, 1);
        castEarlierThisTurn(gd, player1.getId(), new ClockworkDroid());
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.TIME)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Storm still makes copies after the original spell is countered")
    void stormCopiesTheSpellAfterItIsCountered() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        target.setCounterCount(CounterType.TIME, 1);
        castEarlierThisTurn(gd, player1.getId(), new ClockworkDroid());
        harness.setHand(player2, List.of(new ReverseThePolarity()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        castAllOfHistoryAllAtOnce();

        harness.passPriority(player1);
        harness.castInstant(player2, 0, 0, null);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "All of History, All at Once");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1).allMatch(StackEntry::isCopy);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ADD");

        assertThat(target.getCounterCount(CounterType.TIME)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counter changes wait for every choice, then removing the last one triggers vanishing's sacrifice")
    void removingLastCounterTriggersVanishingAfterAllChoices() {
        Permanent fourKnocks = harness.addToBattlefieldAndReturn(player1, new FourKnocks());
        Permanent droid = harness.addToBattlefieldAndReturn(player1, new ClockworkDroid());
        fourKnocks.setCounterCount(CounterType.TIME, 1);
        droid.setCounterCount(CounterType.TIME, 1);
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        assertThat(fourKnocks.getCounterCount(CounterType.TIME)).isEqualTo(1);
        harness.handleListChoice(player1, "ADD");

        assertThat(fourKnocks.getCounterCount(CounterType.TIME)).isZero();
        assertThat(droid.getCounterCount(CounterType.TIME)).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Four Knocks");
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Four Knocks");
    }

    @Test
    @DisplayName("Removing the last time counter from a suspended card lets its owner cast it for free")
    void removingLastCounterFromSuspendedCardLetsOwnerCastIt() {
        ClockworkDroid suspended = new ClockworkDroid();
        harness.setExile(player1, List.of(suspended));
        gd.setExiledCardCounters(suspended.getId(), CounterType.TIME, 1);
        castAllOfHistoryAllAtOnce();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Clockwork Droid");
        assertThat(gd.findExiledCard(suspended.getId())).isNull();
    }

    private void castAllOfHistoryAllAtOnce() {
        harness.castFromHand(player1, new AllOfHistoryAllAtOnce(), "{2}{U}{U}");
    }
}
