package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.m.Manalith;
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

@CardUsed({BanewhipPunisher.class, Manalith.class})
class BanewhipPunisherTest extends BaseCardTest {

    @Test
    @DisplayName("Entering can put a -1/-1 counter on an opponent's creature")
    void enteringCanPutCounterOnOpponentCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        harness.setHand(player1, List.of(new BanewhipPunisher()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining as the enters ability resolves puts no counter on the target")
    void enteringCanDeclineCounterOnOwnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        harness.enterBattlefieldAndReturn(player1, new BanewhipPunisher());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The enters ability can target the creature that entered")
    void enteringCanPutCounterOnItself() {
        Permanent punisher = harness.enterBattlefieldAndReturn(player1, new BanewhipPunisher());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, punisher.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(punisher.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(punisher);
    }

    @Test
    @DisplayName("A tapped source is sacrificed as a cost and the target is destroyed on resolution")
    void activationSacrificesImmediatelyAndDestroysCounterBearingCreatureOnResolution() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        source.tap();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(source);
        harness.assertInGraveyard(player1, "Banewhip Punisher");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        harness.assertInGraveyard(player2, "Banewhip Punisher");
    }

    @Test
    @DisplayName("The activated ability can destroy another creature you control")
    void activationCanDestroyAnotherCreatureYouControl() {
        harness.addToBattlefield(player1, new BanewhipPunisher());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Can't target a creature that has only a +1/+1 counter, and nothing is sacrificed")
    void activationRejectsCreatureWithoutMinusCounterBeforeSacrificing() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(source);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be activated without black mana, and nothing is sacrificed")
    void activationRequiresBlackManaBeforeSacrificing() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(source);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't target a noncreature permanent that has a -1/-1 counter on it")
    void activationRejectsNoncreatureEvenWithMinusCounter() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Manalith());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(source);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can target itself, and the ability then does nothing because the target was sacrificed")
    void activationCanTargetItselfAndIsAlreadySacrificedWhenAbilityResolves() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new BanewhipPunisher());
        source.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, source.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Banewhip Punisher");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A second -1/-1 counter from the enters ability kills a 2/2 that already has one")
    void enteringCounterKillsCreatureReducedToZeroToughness() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.enterBattlefieldAndReturn(player1, new BanewhipPunisher());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        harness.assertInGraveyard(player2, "Banewhip Punisher");
        harness.assertOnBattlefield(player1, "Banewhip Punisher");
    }

    @Test
    @DisplayName("The enters ability still puts its counter after its source is sacrificed in response")
    void entersAbilityResolvesAfterSourceIsSacrificedInResponse() {
        Permanent counterTarget = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        Permanent destroyTarget = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        destroyTarget.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        Permanent source = harness.enterBattlefieldAndReturn(player1, new BanewhipPunisher());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, counterTarget.getId());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, destroyTarget.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(source);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(counterTarget);
        assertThat(counterTarget.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(counterTarget.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A target that loses its last -1/-1 counter before resolution is not destroyed")
    void targetLosingLastMinusCounterMakesAbilityFailToResolve() {
        harness.addToBattlefield(player1, new BanewhipPunisher());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BanewhipPunisher());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        harness.assertNotInGraveyard(player2, "Banewhip Punisher");
        harness.assertInGraveyard(player1, "Banewhip Punisher");
        assertThat(gd.stack).isEmpty();
    }
}
