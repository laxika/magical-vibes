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

@CardUsed({AcademyDrake.class, Clone.class, DoubleMajor.class})
class AcademyDrakeTest extends BaseCardTest {

    @Test
    @DisplayName("Entering without being cast does not grant kicker counters")
    void entersWithoutCastingHasNoCounters() {
        Permanent drake = harness.enterBattlefieldAndReturn(player1, new AcademyDrake());

        harness.assertOnBattlefield(player1, "Academy Drake");
        assertThat(drake.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cast without kicker — enters as 2/2 with no counters")
    void castWithoutKicker() {
        harness.setHand(player1, List.of(new AcademyDrake()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 2); // 2 generic

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Academy Drake");
        Permanent drake = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(drake.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cast with kicker — enters as 4/4 with two +1/+1 counters")
    void castWithKicker() {
        harness.setHand(player1, List.of(new AcademyDrake()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 6); // 2 generic + 4 kicker

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Academy Drake");
        Permanent drake = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(drake.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cast with kicker but not enough mana — throws exception")
    void castWithKickerNotEnoughMana() {
        harness.setHand(player1, List.of(new AcademyDrake()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 3); // only 2 generic + 1 kicker (need 4)

        assertThatThrownBy(() -> harness.castKickedCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A copy of a kicked Academy Drake spell is also kicked, so its token enters with two +1/+1 counters")
    void copyOfKickedSpellEntersWithCounters() {
        AcademyDrake drake = new AcademyDrake();
        harness.setHand(player1, List.of(drake, new DoubleMajor()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castKickedCreature(player1, 0);
        harness.castAndResolveInstant(player1, 0, drake.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> drakes = gd.playerBattlefields.get(player1.getId());
        assertThat(drakes).hasSize(2);
        assertThat(drakes).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(drakes).allSatisfy(permanent ->
                assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2));
    }

    @Test
    @DisplayName("Clone entering as a copy of a kicked Academy Drake isn't kicked and enters with no counters")
    void cloneOfKickedDrakeHasNoCounters() {
        harness.setHand(player1, List.of(new AcademyDrake()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        Permanent drake = findPermanent(player1, "Academy Drake");
        assertThat(drake.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, drake.getId());

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() instanceof Clone)
                .findFirst()
                .orElseThrow();
        assertThat(clone.getCard().getName()).isEqualTo("Academy Drake");
        assertThat(clone.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(drake.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Having enough mana for kicker does not kick the spell automatically")
    void castWithoutKickerWithEnoughManaForKicker() {
        harness.setHand(player1, List.of(new AcademyDrake()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Academy Drake");
        Permanent drake = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(drake.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
