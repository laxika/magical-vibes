package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RoyalAssassin.class, GrizzlyBears.class, Swamp.class})
class RoyalAssassinTest extends BaseCardTest {

    @Test
    @DisplayName("Activating ability targeting a tapped creature puts it on the stack")
    void activatingTargetingTappedCreaturePutsOnStack() {
        Permanent assassin = addReadyAssassin(player1);
        Permanent target = addTappedBears(player2);

        harness.activateAbility(player1, 0, null, target.getId());

        assertThat(assassin.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        assertThat(entry.getTargetId()).isEqualTo(target.getId());
    }

    @Test
    @DisplayName("Cannot target an untapped creature")
    void cannotTargetUntappedCreature() {
        addReadyAssassin(player1);
        Permanent target = addUntappedBears(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped creature");
    }

    @Test
    @DisplayName("Cannot target a tapped noncreature permanent")
    void cannotTargetTappedNoncreaturePermanent() {
        addReadyAssassin(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Swamp());
        target.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped creature");
    }

    @Test
    @DisplayName("Resolving destroys target tapped creature")
    void resolvingDestroysTargetTappedCreature() {
        addReadyAssassin(player1);
        addTappedBears(player2);

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Can destroy a tapped creature controlled by the Assassin's controller")
    void canDestroyOwnTappedCreature() {
        addReadyAssassin(player1);
        Permanent target = addTappedBears(player1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Regeneration saves a tapped target from destruction")
    void regenerationSavesTarget() {
        addReadyAssassin(player1);
        Permanent target = addTappedBears(player2);
        WaitingEffects.addRegenerationShields(gd, target.getId(), 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gd.regenerationShieldCount(target.getId())).isZero();
    }

    @Test
    @DisplayName("Ability fizzles if target becomes untapped before resolution")
    void fizzlesIfTargetBecomesUntapped() {
        addReadyAssassin(player1);
        Permanent target = addTappedBears(player2);

        harness.activateAbility(player1, 0, null, target.getId());
        target.untap();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Cannot activate ability with summoning sickness")
    void cannotActivateWithSummoningSickness() {
        harness.addToBattlefield(player1, new RoyalAssassin());
        Permanent target = addTappedBears(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sick");
    }

    @Test
    @DisplayName("Cannot activate ability when already tapped")
    void cannotActivateWhenTapped() {
        Permanent assassin = addReadyAssassin(player1);
        assassin.tap();
        Permanent target = addTappedBears(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("An untapped Assassin cannot target itself before paying its tap cost")
    void cannotTargetItselfWhileUntapped() {
        Permanent assassin = addReadyAssassin(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, assassin.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped creature");

        assertThat(assassin.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ability resolves even if the Assassin leaves the battlefield")
    void resolvesAfterAssassinLeavesBattlefield() {
        Permanent assassin = addReadyAssassin(player1);
        Permanent target = addTappedBears(player2);

        harness.activateAbility(player1, 0, null, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(assassin);
        gd.playerGraveyards.get(player1.getId()).add(assassin.getCard());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Royal Assassin");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addReadyAssassin(Player player) {
        return addCreatureReady(player, new RoyalAssassin());
    }

    private Permanent addTappedBears(Player player) {
        Permanent perm = addCreatureReady(player, new GrizzlyBears());
        perm.tap();
        return perm;
    }

    private Permanent addUntappedBears(Player player) {
        return addCreatureReady(player, new GrizzlyBears());
    }
}
