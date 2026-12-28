package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.e.EfficientConstruction;
import com.github.laxika.magicalvibes.cards.m.ManaBloom;
import com.github.laxika.magicalvibes.cards.r.ReadTheBones;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DemonOfFatesDesign.class, EfficientConstruction.class, ReadTheBones.class, ManaBloom.class})
class DemonOfFatesDesignTest extends BaseCardTest {

    @Test
    @DisplayName("Once each turn, the controller may cast an enchantment by paying its mana value in life")
    void castsEnchantmentByPayingManaValueInLife() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new DemonOfFatesDesign());
        harness.setHand(player1, List.of(new EfficientConstruction()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        castForDemonsLife(() -> harness.castEnchantment(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(16);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The life alternative is limited to enchantment spells and once each turn")
    void lifeAlternativeIsRestricted() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new DemonOfFatesDesign());
        harness.setHand(player1, List.of(new EfficientConstruction()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        castForDemonsLife(() -> harness.castEnchantment(player1, 0));
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new EfficientConstruction()));
        assertThatThrownBy(() -> castForDemonsLife(() -> harness.castEnchantment(player1, 0)))
                .isInstanceOf(IllegalStateException.class);

        harness.setHand(player1, List.of(new ReadTheBones()));
        assertThatThrownBy(() -> castForDemonsLife(() -> harness.castSorcery(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Sacrificing another enchantment boosts power by its mana value until end of turn")
    void sacrificesEnchantmentForManaValueBoost() {
        Permanent demon = harness.addToBattlefieldAndReturn(player1, new DemonOfFatesDesign());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new EfficientConstruction());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, demon)).isEqualTo(4);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(enchantment);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, demon)).isZero();
    }

    @Test
    @DisplayName("The life alternative can't cast a spell with X above zero")
    void lifeAlternativeCannotCastWithNonzeroX() {
        harness.addToBattlefield(player1, new DemonOfFatesDesign());
        harness.setHand(player1, List.of(new ManaBloom()));
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> castForDemonsLife(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The life alternative casts a spell with X equal to zero")
    void lifeAlternativeCanCastWithZeroX() {
        harness.addToBattlefield(player1, new DemonOfFatesDesign());
        harness.setHand(player1, List.of(new ManaBloom()));
        harness.setLife(player1, 20);

        castForDemonsLife(() -> harness.castEnchantment(player1, 0));
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(findPermanent(player1, "Mana Bloom")
                .getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("An opponent's Demon offers no life payment")
    void opponentsDemonDoesNotOfferLifePayment() {
        harness.addToBattlefield(player2, new DemonOfFatesDesign());
        harness.setHand(player1, List.of(new EfficientConstruction()));
        harness.setLife(player1, 20);

        assertThatThrownBy(() -> harness.castNaming(
                harness.permanentAlternativeCostId(player2, "Demon of Fate's Design"),
                () -> harness.castEnchantment(player1, 0)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Casting an enchantment for its mana cost leaves the life alternative unused")
    void normalManaPaymentDoesNotConsumeLifeAlternative() {
        harness.addToBattlefield(player1, new DemonOfFatesDesign());
        harness.setLife(player1, 20);

        harness.castFromHand(player1, new EfficientConstruction(), "{3}{U}");
        harness.passBothPriorities();
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);

        harness.setHand(player1, List.of(new EfficientConstruction()));
        castForDemonsLife(() -> harness.castEnchantment(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(16);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Life its caster doesn't have can't be paid")
    void cannotPayMoreLifeThanAvailable() {
        harness.addToBattlefield(player1, new DemonOfFatesDesign());
        harness.setHand(player1, List.of(new EfficientConstruction()));
        harness.setLife(player1, 3);

        assertThatThrownBy(() -> castForDemonsLife(() -> harness.castEnchantment(player1, 0)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Two Demons each offer their own life payment once each turn")
    void separateDemonsEachOfferOneLifePayment() {
        String first = HandAlternativeCost.permanentCostId(
                harness.addToBattlefieldAndReturn(player1, new DemonOfFatesDesign()).getId());
        String second = HandAlternativeCost.permanentCostId(
                harness.addToBattlefieldAndReturn(player1, new DemonOfFatesDesign()).getId());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new EfficientConstruction(), new EfficientConstruction(),
                new EfficientConstruction()));

        harness.castNaming(first, () -> harness.castEnchantment(player1, 0));
        harness.passBothPriorities();
        harness.castNaming(second, () -> harness.castEnchantment(player1, 0));
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(12);
        assertThatThrownBy(() -> harness.castNaming(first, () -> harness.castEnchantment(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castNaming(second, () -> harness.castEnchantment(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its ability can't sacrifice itself or an opponent's enchantment")
    void cannotSacrificeSelfOrOpponentsEnchantment() {
        Permanent demon = harness.addToBattlefieldAndReturn(player1, new DemonOfFatesDesign());
        Permanent opposingEnchantment = harness.addToBattlefieldAndReturn(player2, new EfficientConstruction());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(demon);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingEnchantment);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The enchantment is sacrificed as a cost, before the boost resolves")
    void sacrificeIsPaidBeforeBoostResolves() {
        Permanent demon = harness.addToBattlefieldAndReturn(player1, new DemonOfFatesDesign());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new EfficientConstruction());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(enchantment);
        assertThat(PermanentGrants.powerBoostOf(gd, demon)).isZero();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, demon)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, demon)).isZero();
    }

    private void castForDemonsLife(Runnable cast) {
        harness.castNaming(harness.permanentAlternativeCostId(player1, "Demon of Fate's Design"), cast);
    }
}
