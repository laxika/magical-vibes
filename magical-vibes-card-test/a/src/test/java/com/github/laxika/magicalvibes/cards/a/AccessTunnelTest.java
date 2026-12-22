package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AccessTunnel.class, CrawWurm.class, GrizzlyBears.class, HillGiant.class})
class AccessTunnelTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping Access Tunnel adds one colorless mana")
    void tapsForColorlessMana() {
        addCreatureReady(player1, new AccessTunnel());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Target creature with power 3 or less can't be blocked this turn")
    void makesPowerThreeCreatureUnblockable() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent attacker = addCreatureReady(player1, new HillGiant());
        addCreatureReady(player2, new GrizzlyBears());

        addAbilityMana();
        harness.activateAbility(player1, 0, 1, null, attacker.getId());
        harness.passBothPriorities();

        attacker.setAttacking(true);
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("The unblockable effect wears off at end of turn")
    void unblockableWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        addAbilityMana();
        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.hasCantBeBlocked(gd, target)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, target)).isFalse();
    }

    @Test
    @DisplayName("Cannot target a creature with power greater than 3")
    void cannotTargetLargeCreature() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player2, new CrawWurm());

        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("power 3 or less");
    }

    private void addAbilityMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    @Test
    @DisplayName("A creature that has already been blocked stays blocked")
    void alreadyBlockedCreatureStaysBlocked() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent attacker = addCreatureReady(player1, new HillGiant());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers();
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))));
        addAbilityMana();

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.activateAbility(player1, 0, 1, null, attacker.getId());
            harness.passBothPriorities();
        });

        assertThat(gqs.hasCantBeBlocked(gd, attacker)).isTrue();
        assertThat(blocker.isBlocking()).isTrue();

        resolveCombat();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Can target an opponent's creature, and the mana and tap costs are paid on activation")
    void canTargetOpponentsCreatureAndPaysCostsImmediately() {
        Permanent tunnel = addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        addAbilityMana();

        harness.activateAbility(player1, 0, 1, null, target.getId());

        assertThat(tunnel.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gqs.hasCantBeBlocked(gd, target)).isFalse();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, target)).isTrue();
    }

    @Test
    @DisplayName("Cannot activate the unblockable ability with only two mana")
    void cannotActivateWithOnlyTwoMana() {
        Permanent tunnel = addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(tunnel.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a noncreature land")
    void cannotTargetNoncreatureLand() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player2, new AccessTunnel());
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does nothing if the target's power exceeds 3 as the ability tries to resolve")
    void targetBecomesIllegalWhenPowerExceedsThreeBeforeResolution() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player1, new HillGiant());
        addAbilityMana();

        harness.activateAbility(player1, 0, 1, null, target.getId());
        PermanentGrants.setPowerBoost(gd, target, 1);
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, target)).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Raising the target's power above 3 after resolution leaves it unblockable")
    void powerIncreaseAfterResolutionDoesNotRemoveUnblockability() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player1, new HillGiant());
        addCreatureReady(player2, new CrawWurm());
        addAbilityMana();

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        PermanentGrants.setPowerBoost(gd, target, 1);
        target.setAttacking(true);
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Cannot target a creature whose power has been boosted above 3")
    void cannotTargetCreatureWhoseEffectivePowerAlreadyExceedsThree() {
        addCreatureReady(player1, new AccessTunnel());
        Permanent target = addCreatureReady(player1, new HillGiant());
        PermanentGrants.setPowerBoost(gd, target, 1);
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("power 3 or less");
    }
}
