package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BoomScholar;
import com.github.laxika.magicalvibes.cards.c.CameraLauncher;
import com.github.laxika.magicalvibes.cards.c.CandyTrail;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.j.JoustingDummy;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({AgathaOfTheVileCauldron.class, BoomScholar.class, CameraLauncher.class, CandyTrail.class, GiantGrowth.class,
        JoustingDummy.class})
class AgathaOfTheVileCauldronTest extends BaseCardTest {

    @Test
    @DisplayName("Reduces a creature's activated ability by Agatha's power")
    void reducesCreatureAbilityByPower() {
        harness.addToBattlefield(player1, new AgathaOfTheVileCauldron());
        harness.addToBattlefield(player1, new JoustingDummy());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Uses Agatha's current power for the reduction")
    void usesCurrentPowerForReduction() {
        Permanent agatha = harness.addToBattlefieldAndReturn(player1, new AgathaOfTheVileCauldron());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, agatha.getId());

        harness.addToBattlefield(player1, new JoustingDummy());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Boosts other creatures with trample and haste until end of turn")
    void boostsOtherCreaturesUntilEndOfTurn() {
        Permanent agatha = harness.addToBattlefieldAndReturn(player1, new AgathaOfTheVileCauldron());
        Permanent ownDummy = harness.addToBattlefieldAndReturn(player1, new JoustingDummy());
        Permanent opponentDummy = harness.addToBattlefieldAndReturn(player2, new JoustingDummy());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, agatha)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, ownDummy)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownDummy)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, ownDummy, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownDummy, Keyword.HASTE)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, opponentDummy)).isZero();
        assertThat(gqs.hasKeyword(gd, opponentDummy, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentDummy, Keyword.HASTE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, ownDummy)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownDummy)).isZero();
        assertThat(gqs.hasKeyword(gd, ownDummy, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownDummy, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Does not reduce an opponent's creature ability")
    void doesNotReduceOpponentCreatureAbility() {
        harness.addToBattlefield(player1, new AgathaOfTheVileCauldron());
        harness.addToBattlefield(player2, new JoustingDummy());
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Does not reduce the ability of a noncreature artifact")
    void doesNotReduceNoncreatureAbility() {
        harness.addToBattlefield(player1, new AgathaOfTheVileCauldron());
        harness.addToBattlefield(player1, new CandyTrail());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Power beyond the generic mana in a cost does not reduce its colored mana")
    void excessPowerDoesNotReduceColoredMana() {
        Permanent agatha = harness.addToBattlefieldAndReturn(player1, new AgathaOfTheVileCauldron());
        harness.setHand(player1, List.of(new GiantGrowth(), new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, agatha.getId());
        harness.castAndResolveInstant(player1, 0, agatha.getId());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Agatha's reduction can be applied before Boom Scholar's to make an exhaust ability free")
    void reductionCanBeAppliedBeforeUnrestrictedReduction() {
        harness.addToBattlefield(player1, new AgathaOfTheVileCauldron());
        harness.addToBattlefield(player1, new BoomScholar());
        Permanent launcher = harness.addToBattlefieldAndReturn(player1, new CameraLauncher());

        // {3} less Agatha's {1} leaves {2}, and Boom Scholar's {2} then leaves {0}.
        harness.activateAbility(player1, 2, null, null);
        harness.passBothPriorities();

        assertThat(launcher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't reduce an all-generic ability cost below one mana")
    void cannotMakeGenericManaAbilityFree() {
        Permanent agatha = harness.addToBattlefieldAndReturn(player1, new AgathaOfTheVileCauldron());
        harness.addToBattlefield(player1, new JoustingDummy());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, agatha.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.stack).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, gd.playerBattlefields.get(player1.getId()).get(1))).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Reduces Agatha's own ability to its colored mana and leaves Agatha out of the boost")
    void reducesOwnAbilityToItsColoredManaCost() {
        Permanent agatha = harness.addToBattlefieldAndReturn(player1, new AgathaOfTheVileCauldron());
        Permanent dummy = harness.addToBattlefieldAndReturn(player1, new JoustingDummy());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, agatha.getId());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, agatha)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, agatha, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, agatha, Keyword.HASTE)).isFalse();
        assertThat(PermanentGrants.powerBoostOf(gd, dummy)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, dummy, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, dummy, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Boosts creatures present as the ability resolves but not later arrivals")
    void affectsCreaturesPresentAtResolutionButNotLaterArrivals() {
        harness.addToBattlefield(player1, new AgathaOfTheVileCauldron());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        Permanent beforeResolution = harness.addToBattlefieldAndReturn(player1, new JoustingDummy());

        harness.passBothPriorities();
        Permanent afterResolution = harness.addToBattlefieldAndReturn(player1, new JoustingDummy());

        assertThat(PermanentGrants.powerBoostOf(gd, beforeResolution)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, beforeResolution)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.HASTE)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, afterResolution)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, afterResolution)).isZero();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.HASTE)).isFalse();
    }
}
