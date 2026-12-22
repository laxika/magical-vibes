package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApexHawks.class, Clone.class, DoubleMajor.class})
class ApexHawksTest extends BaseCardTest {

    @Test
    @DisplayName("A copy of a twice-kicked Apex Hawks spell is also kicked twice, so its token enters with two +1/+1 counters")
    void copyOfMultikickedSpellEntersWithCounters() {
        ApexHawks hawks = new ApexHawks();
        harness.setHand(player1, List.of(hawks, new DoubleMajor()));
        harness.addMana(player1, ManaColor.WHITE, 7);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}{W}", "{1}{W}"));
        harness.castAndResolveInstant(player1, 0, hawks.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> allHawks = findPermanents(player1, "Apex Hawks");
        assertThat(allHawks).hasSize(2);
        assertThat(allHawks).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(allHawks).allSatisfy(permanent ->
                assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2));
    }

    @Test
    @DisplayName("Clone entering as a copy of a kicked Apex Hawks isn't kicked and enters with no counters")
    void cloneOfMultikickedHawksHasNoCounters() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 7);
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}{W}", "{1}{W}"));
        harness.passBothPriorities();
        Permanent hawks = findPermanent(player1, "Apex Hawks");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, hawks.getId());

        assertThat(findPermanents(player1, "Apex Hawks"))
                .filteredOn(permanent -> permanent.getOriginalCard() instanceof Clone)
                .singleElement()
                .satisfies(clone ->
                        assertThat(clone.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
        assertThat(hawks.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Enters without +1/+1 counters when not multikicked")
    void entersWithoutCountersWhenNotKicked() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent hawks = findPermanent(player1, "Apex Hawks");
        assertThat(hawks).isNotNull();
        assertThat(hawks.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters with one +1/+1 counter per multikicker payment")
    void entersWithCountersForEachMultikickerPayment() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}{W}", "{1}{W}"));
        harness.passBothPriorities();

        Permanent hawks = findPermanent(player1, "Apex Hawks");
        assertThat(hawks).isNotNull();
        assertThat(hawks.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A single multikicker payment adds one counter on entry")
    void entersWithOneCounterWhenKickedOnce() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}{W}"));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Apex Hawks").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Multikicker cannot be paid without enough additional mana")
    void cannotKickWithOnlyBaseCostMana() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castCreatureWithRepeatedCosts(
                player1, 0, List.of("{1}{W}")))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Apex Hawks");
        harness.assertNotOnBattlefield(player1, "Apex Hawks");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Entering without being cast gives no multikicker counters")
    void entersWithoutCountersWhenNotCast() {
        Permanent hawks = harness.enterBattlefieldAndReturn(player1, new ApexHawks());

        assertThat(hawks.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Each multikicker payment requires an additional white mana")
    void cannotKickWithoutAdditionalWhiteMana() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castCreatureWithRepeatedCosts(
                player1, 0, List.of("{1}{W}")))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Apex Hawks");
        harness.assertNotOnBattlefield(player1, "Apex Hawks");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Multiple kicks can be paid with exactly the required white and generic mana")
    void multipleKicksWithMixedMana() {
        harness.setHand(player1, List.of(new ApexHawks()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}{W}", "{1}{W}", "{1}{W}"));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Apex Hawks").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }
}
