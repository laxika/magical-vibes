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

@CardUsed({ArdentSoldier.class, Clone.class, DoubleMajor.class})
class ArdentSoldierTest extends BaseCardTest {

    @Test
    @DisplayName("Cast without kicker, it enters with no +1/+1 counter")
    void castWithoutKickerDoesNotPutOnACounter() {
        harness.setHand(player1, List.of(new ArdentSoldier()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent soldier = findPermanent(player1, "Ardent Soldier");
        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Cast with kicker, it enters with one +1/+1 counter")
    void castWithKickerEntersWithOnePlusOneCounter() {
        harness.setHand(player1, List.of(new ArdentSoldier()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        Permanent soldier = findPermanent(player1, "Ardent Soldier");
        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("It can't be kicked without two additional mana")
    void castWithKickerRequiresAdditionalTwoMana() {
        harness.setHand(player1, List.of(new ArdentSoldier()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castKickedCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Colorless mana can pay the kicker and the generic part of the mana cost")
    void genericManaCanPayTheKickerAndTheGenericBaseCost() {
        harness.setHand(player1, List.of(new ArdentSoldier()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        Permanent soldier = findPermanent(player1, "Ardent Soldier");
        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Having enough mana for the kicker doesn't kick the spell automatically")
    void havingEnoughManaForKickerDoesNotAutomaticallyKickTheSpell() {
        harness.setHand(player1, List.of(new ArdentSoldier()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent soldier = findPermanent(player1, "Ardent Soldier");
        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Entering without being cast, it isn't kicked and has no +1/+1 counter")
    void enteringWithoutBeingCastHasNoCounter() {
        Permanent soldier = harness.enterBattlefieldAndReturn(player1, new ArdentSoldier());

        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A copy of the kicked spell is also kicked, so its token enters with a +1/+1 counter")
    void copyOfKickedSpellEntersWithCounter() {
        ArdentSoldier soldier = new ArdentSoldier();
        harness.setHand(player1, List.of(soldier, new DoubleMajor()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castKickedCreature(player1, 0);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, soldier.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> soldiers = gd.playerBattlefields.get(player1.getId());
        assertThat(soldiers).hasSize(2);
        assertThat(soldiers).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(soldiers).allSatisfy(permanent ->
                assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @DisplayName("Clone entering as a copy of a kicked Ardent Soldier isn't kicked and has no +1/+1 counter")
    void cloneOfKickedSoldierHasNoCounter() {
        harness.setHand(player1, List.of(new ArdentSoldier()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        Permanent soldier = findPermanent(player1, "Ardent Soldier");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, soldier.getId());

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() instanceof Clone)
                .findFirst()
                .orElseThrow();
        assertThat(clone.getCard().getName()).isEqualTo("Ardent Soldier");
        assertThat(clone.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Vigilance keeps it untapped when it attacks")
    void vigilanceKeepsSoldierUntappedWhenAttacking() {
        Permanent soldier = addCreatureReady(player1, new ArdentSoldier());

        declareAttackers(List.of(0));

        assertThat(soldier.isTapped()).isFalse();
    }
}
