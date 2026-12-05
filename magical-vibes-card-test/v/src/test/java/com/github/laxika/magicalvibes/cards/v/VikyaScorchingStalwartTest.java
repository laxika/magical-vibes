package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FyndhornElves;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.p.PalisadeGiant;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VikyaScorchingStalwart.class, Forest.class, JaceBeleren.class, SerraAngel.class, AirElemental.class, FyndhornElves.class,
        PalisadeGiant.class})
class VikyaScorchingStalwartTest extends BaseCardTest {

    @Test
    @DisplayName("Training puts a +1/+1 counter on Vikya when it attacks with a greater-power creature")
    void trainingPutsACounterOnVikya() {
        Permanent vikya = addReadyVikya();
        Permanent airElemental = addCreatureReady(player1, new AirElemental());

        declareAttackers(List.of(
                gd.playerBattlefields.get(player1.getId()).indexOf(vikya),
                gd.playerBattlefields.get(player1.getId()).indexOf(airElemental)));
        harness.passBothPriorities();

        assertThat(vikya.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The untap and discard costs pay for damage equal to Vikya's power to any target")
    void untapSymbolAndDiscardCostDealPowerDamageToAnyTarget() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        harness.setHand(player1, List.of(new Forest()));
        harness.setLife(player2, 20);
        addActivationMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(vikya.isTapped()).isFalse();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Excess damage dealt to the target creature draws a card")
    void excessDamageToCreatureDrawsACard() {
        Permanent vikya = addReadyVikya();
        Permanent target = addCreatureReady(player2, new FyndhornElves());
        vikya.tap();
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        addActivationMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fyndhorn Elves");
        assertThat(gd.playerHands.get(player1.getId())).singleElement().isInstanceOf(Forest.class);
        assertThat(vikya.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can't be activated without a card to discard")
    void cannotActivateWithoutACardToDiscard() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        harness.setHand(player1, List.of());
        addActivationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Excess damage dealt to a noncreature planeswalker draws no card")
    void excessDamageToNoncreaturePlaneswalkerDoesNotDraw() {
        Permanent vikya = addReadyVikya();
        vikya.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        vikya.tap();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        target.setCounterCount(CounterType.LOYALTY, 3);
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        addActivationMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Jace Beleren");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Exactly lethal damage to a creature draws no card")
    void exactlyLethalDamageToCreatureDoesNotDraw() {
        Permanent vikya = addReadyVikya();
        vikya.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        vikya.tap();
        Permanent target = addCreatureReady(player2, new SerraAngel());
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        addActivationMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Serra Angel");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Damage dealt to a player draws no card")
    void damageToPlayerDoesNotDraw() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        addActivationMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Can't pay the untap cost while Vikya is untapped")
    void cannotPayUntapCostWhileUntapped() {
        addReadyVikya();
        harness.setHand(player1, List.of(new Forest()));
        addActivationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("A summoning-sick Vikya can't pay the untap cost")
    void summoningSickCreatureCannotPayUntapCost() {
        Permanent vikya = addReadyVikya();
        vikya.setSummoningSick(true);
        vikya.tap();
        harness.setHand(player1, List.of(new Forest()));
        addActivationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(vikya.isTapped()).isTrue();
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Training doesn't trigger when Vikya attacks alone")
    void trainingDoesNotTriggerWhenAttackingAlone() {
        Permanent vikya = addReadyVikya();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(vikya.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Training doesn't trigger beside an attacker of equal power")
    void trainingDoesNotTriggerWithEqualPowerAttacker() {
        Permanent vikya = addReadyVikya();
        vikya.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        addCreatureReady(player1, new AirElemental());

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();

        assertThat(vikya.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The damage is Vikya's power as the ability resolves")
    void damageUsesPowerAtResolution() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        harness.setHand(player1, List.of(new Forest()));
        addActivationMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        vikya.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Damage already marked on the creature counts toward its excess")
    void excessDamageAccountsForPreviouslyMarkedDamage() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        Permanent target = addCreatureReady(player2, new SerraAngel());
        target.setMarkedDamage(3);
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        addActivationMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Serra Angel");
        assertThat(gd.playerHands.get(player1.getId())).singleElement().isInstanceOf(Forest.class);
    }

    @Test
    @DisplayName("Damage to a player redirected to a creature counts that creature's excess")
    void excessDamageToACreatureTheDamageWasRedirectedToDraws() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        Permanent giant = addCreatureReady(player2, new PalisadeGiant());
        giant.setMarkedDamage(6);
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player2, 20);
        addActivationMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player2, "Palisade Giant");
        assertThat(gd.playerHands.get(player1.getId())).singleElement().isInstanceOf(Forest.class);
    }

    @Test
    @DisplayName("Redirected damage that isn't lethal to the creature draws no card")
    void redirectedDamageWithoutExcessDoesNotDraw() {
        Permanent vikya = addReadyVikya();
        vikya.tap();
        Permanent giant = addCreatureReady(player2, new PalisadeGiant());
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player2, 20);
        addActivationMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private Permanent addReadyVikya() {
        return addCreatureReady(player1, new VikyaScorchingStalwart());
    }

    private void addActivationMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
