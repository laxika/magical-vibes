package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.ArmadaWurm;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BaruWurmspeaker.class, ArmadaWurm.class, GrizzlyBears.class})
class BaruWurmspeakerTest extends BaseCardTest {

    @Test
    @DisplayName("Wurms you control get +2/+2 and trample")
    void boostsOwnWurms() {
        Permanent baru = addCreatureReady(player1, new BaruWurmspeaker());
        Permanent wurm = addCreatureReady(player1, new ArmadaWurm());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentWurm = addCreatureReady(player2, new ArmadaWurm());

        assertThat(gqs.getEffectivePower(gd, baru)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, baru)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, baru, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, wurm)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, wurm)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, wurm, Keyword.TRAMPLE)).isTrue();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, opponentWurm)).isEqualTo(5);
    }

    @Test
    @DisplayName("Activates for only the colored mana when a Wurm has power seven")
    void createsWurmWithGreatestPowerCostReduction() {
        Permanent baru = addCreatureReady(player1, new BaruWurmspeaker());
        addCreatureReady(player1, new ArmadaWurm());
        harness.addMana(player1, ManaColor.GREEN, 1);

        int baruIndex = gd.playerBattlefields.get(player1.getId()).indexOf(baru);
        harness.activateAbility(player1, baruIndex, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.GREEN);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, token, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Costs its full mana without a Wurm, and the token loses the boost when Baru leaves")
    void paysFullCostWithoutOwnWurmsAndTokenLosesBoostWhenBaruLeaves() {
        Permanent baru = addCreatureReady(player1, new BaruWurmspeaker());
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.activateAbility(player1, 0, null, null);

        assertThat(baru.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Wurm");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, token, Keyword.TRAMPLE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(baru);

        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, token, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("A boosted Wurm token reduces the next activation to one generic and one green mana")
    void ownTokenReducesNextActivationToOneGenericAndOneGreen() {
        Permanent baru = addCreatureReady(player1, new BaruWurmspeaker());
        harness.addMana(player1, ManaColor.GREEN, 8);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        baru.untap();
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Wurm")).isEqualTo(2);
    }

    @Test
    @DisplayName("A Wurm an opponent controls does not reduce the activation cost")
    void opposingWurmDoesNotReduceActivationCost() {
        addCreatureReady(player1, new BaruWurmspeaker());
        addCreatureReady(player2, new ArmadaWurm());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(countPermanents(player1, "Wurm")).isZero();
    }

    @Test
    @DisplayName("Colorless mana cannot pay the green mana left after the reduction")
    void reductionCannotPayColoredMana() {
        addCreatureReady(player1, new BaruWurmspeaker());
        addCreatureReady(player1, new ArmadaWurm());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot be activated while Baru is summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new BaruWurmspeaker());
        harness.addMana(player1, ManaColor.GREEN, 8);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot be activated again while Baru is tapped")
    void cannotActivateTwiceWithoutUntapping() {
        addCreatureReady(player1, new BaruWurmspeaker());
        harness.addMana(player1, ManaColor.GREEN, 10);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(countPermanents(player1, "Wurm")).isEqualTo(1);
    }

    @Test
    @DisplayName("A Wurm with power greater than seven still leaves one green mana to pay")
    void excessReductionStillRequiresGreenMana() {
        addCreatureReady(player1, new BaruWurmspeaker());
        Permanent wurm = addCreatureReady(player1, new ArmadaWurm());
        wurm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Wurm")).isEqualTo(1);
    }

    @Test
    @DisplayName("The reduction uses the greatest power among Wurms, not their total power")
    void reductionUsesGreatestPowerNotTotal() {
        addCreatureReady(player1, new BaruWurmspeaker());
        Permanent first = addCreatureReady(player1, new ArmadaWurm());
        Permanent second = addCreatureReady(player1, new ArmadaWurm());
        first.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 3);
        second.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A non-Wurm creature's power does not reduce the activation cost")
    void nonWurmDoesNotReduceActivationCost() {
        addCreatureReady(player1, new BaruWurmspeaker());
        addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 7);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The ability still creates an unboosted Wurm if Baru leaves before it resolves")
    void createsTokenAfterBaruLeaves() {
        Permanent baru = addCreatureReady(player1, new BaruWurmspeaker());
        harness.addMana(player1, ManaColor.GREEN, 8);
        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(baru);

        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Wurm");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, token, Keyword.TRAMPLE)).isFalse();
    }
}
