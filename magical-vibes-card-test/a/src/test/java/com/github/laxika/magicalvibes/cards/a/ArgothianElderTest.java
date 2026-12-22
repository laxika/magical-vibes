package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.SwordOfBodyAndMind;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArgothianElder.class, ArgothianSwine.class, DryadArbor.class, Forest.class, SwordOfBodyAndMind.class})
class ArgothianElderTest extends BaseCardTest {

    @Test
    @DisplayName("Untaps two target lands")
    void untapsTwoTargetLands() {
        Permanent elder = addCreatureReady(player1, new ArgothianElder());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        first.tap();
        second.tap();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(elder.isTapped()).isTrue();
        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can target untapped lands")
    void canTargetUntappedLands() {
        Permanent elder = addCreatureReady(player1, new ArgothianElder());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(elder.isTapped()).isTrue();
        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can target lands controlled by different players")
    void canTargetLandsControlledByDifferentPlayers() {
        addCreatureReady(player1, new ArgothianElder());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opposingLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        ownLand.tap();
        opposingLand.tap();

        harness.activateAbilityWithMultiTargets(player1, 0, 0,
                List.of(ownLand.getId(), opposingLand.getId()));
        harness.passBothPriorities();

        assertThat(ownLand.isTapped()).isFalse();
        assertThat(opposingLand.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Requires exactly two distinct land targets")
    void requiresExactlyTwoDistinctLandTargets() {
        Permanent elder = addCreatureReady(player1, new ArgothianElder());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(elder.isTapped()).isFalse();

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(land.getId(), land.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(elder.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Rejects a non-land target")
    void rejectsNonLandTarget() {
        addCreatureReady(player1, new ArgothianElder());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSwine());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(land.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate while summoning sick")
    void cannotActivateWhileSummoningSick() {
        Permanent elder = harness.addToBattlefieldAndReturn(player1, new ArgothianElder());
        elder.setSummoningSick(true);
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(elder.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Untaps the remaining land when one target leaves the battlefield")
    void untapsRemainingLegalTarget() {
        addCreatureReady(player1, new ArgothianElder());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        first.tap();
        second.tap();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(first);
        gd.playerGraveyards.get(player1.getId()).add(first.getCard());
        harness.passBothPriorities();

        assertThat(second.isTapped()).isFalse();
        assertThat(first.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't target a land with protection from green")
    void cannotTargetLandWithProtectionFromGreen() {
        Permanent elder = addCreatureReady(player1, new ArgothianElder());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        Permanent sword = harness.addToBattlefieldAndReturn(player2, new SwordOfBodyAndMind());
        sword.setAttachedTo(arbor.getId());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(forest.getId(), arbor.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(elder.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't untap a targeted land that gained protection from green, but untaps the other")
    void doesNotUntapTargetThatGainedProtection() {
        addCreatureReady(player1, new ArgothianElder());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        Permanent sword = harness.addToBattlefieldAndReturn(player2, new SwordOfBodyAndMind());
        forest.tap();
        arbor.tap();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(forest.getId(), arbor.getId()));
        sword.setAttachedTo(arbor.getId());
        harness.passBothPriorities();

        assertThat(forest.isTapped()).isFalse();
        assertThat(arbor.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ability resolves after Argothian Elder leaves the battlefield")
    void abilityResolvesWithoutSource() {
        Permanent elder = addCreatureReady(player1, new ArgothianElder());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        first.tap();
        second.tap();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(elder);
        gd.playerGraveyards.get(player1.getId()).add(elder.getCard());
        harness.passBothPriorities();

        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
}
