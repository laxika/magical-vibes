package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.t.TombOfUrami;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AkkiDrillmaster.class, TombOfUrami.class})
class AkkiDrillmasterTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving ability grants haste to target creature")
    void resolvingGrantsHaste() {
        addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = addCreatureReady(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Can target opponent's creature")
    void canTargetOpponentCreature() {
        addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = addCreatureReady(player2, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Haste is removed at end of turn")
    void hasteRemovedAtEndOfTurn() {
        addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = addCreatureReady(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Cannot target a non-creature permanent")
    void cannotTargetNonCreature() {
        addCreatureReady(player1, new AkkiDrillmaster());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new TombOfUrami());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Activating the ability taps Akki Drillmaster")
    void activationTapsSource() {
        Permanent source = addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = addCreatureReady(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(source.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can target itself")
    void canTargetItself() {
        Permanent source = addCreatureReady(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, source.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
        assertThat(source.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Summoning-sick Drillmaster cannot activate its tap ability")
    void summoningSicknessPreventsActivation() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AkkiDrillmaster());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, source.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(source.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tap cost is paid before resolution and prevents a second activation")
    void tapCostPaidBeforeResolution() {
        Permanent source = addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = addCreatureReady(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());

        assertThat(source.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");

        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Granted haste lets a newly entered creature activate its tap ability")
    void grantedHasteEnablesTapAbility() {
        Permanent source = addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, null, source.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Granted haste lets a newly entered creature attack")
    void grantedHasteEnablesAttack() {
        addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        declareAttackers(List.of(1));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Ability still grants haste when Akki Drillmaster leaves the battlefield in response")
    void grantsHasteAfterSourceLeaves() {
        Permanent source = addCreatureReady(player1, new AkkiDrillmaster());
        Permanent target = addCreatureReady(player1, new AkkiDrillmaster());

        harness.activateAbility(player1, 0, null, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(source);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }
}
