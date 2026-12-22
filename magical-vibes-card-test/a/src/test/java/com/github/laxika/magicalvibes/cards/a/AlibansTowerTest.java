package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.DeathSpeakers;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlibansTower.class, DeathSpeakers.class})
class AlibansTowerTest extends BaseCardTest {

    @Test
    @DisplayName("Gives a blocking creature +3/+1 until end of turn")
    void boostsBlockingCreature() {
        Permanent blocker = addBlockingCreature(player1);
        setupTower();

        harness.castAndResolveInstant(player1, 0, blocker.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Aliban's Tower");
    }

    @Test
    @DisplayName("Boost wears off at cleanup")
    void boostWearsOff() {
        Permanent blocker = addBlockingCreature(player1);
        setupTower();

        harness.castAndResolveInstant(player1, 0, blocker.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cannot target a creature that is not blocking")
    void cannotTargetNonBlockingCreature() {
        addBlockingCreature(player1);
        Permanent bystander = addCreatureReady(player1, new DeathSpeakers());
        setupTower();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bystander.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("blocking");
    }

    @Test
    @DisplayName("Can target a blocking creature controlled by an opponent")
    void boostsOpponentsBlockingCreature() {
        Permanent blocker = addBlockingCreature(player2);
        setupTower();

        harness.castAndResolveInstant(player1, 0, blocker.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(1);
    }

    @Test
    @DisplayName("Fizzles if the target stops blocking before resolution")
    void fizzlesIfTargetStopsBlockingBeforeResolution() {
        Permanent blocker = addBlockingCreature(player1);
        setupTower();

        harness.castInstant(player1, 0, blocker.getId());
        blocker.setBlocking(false);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isZero();
    }

    @Test
    @DisplayName("Cannot target an attacking creature that is not blocking")
    void cannotTargetAttackingCreature() {
        Permanent attacker = addCreatureReady(player1, new DeathSpeakers());
        attacker.setAttacking(true);
        setupTower();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, attacker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("blocking");
    }

    @Test
    @DisplayName("A resolved boost remains when the creature stops blocking")
    void resolvedBoostDoesNotRequireContinuedBlocking() {
        Permanent blocker = addBlockingCreature(player2);
        setupTower();

        harness.castAndResolveInstant(player1, 0, blocker.getId());
        blocker.setBlocking(false);

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Two copies give the same blocker a cumulative +6/+2")
    void multipleBoostsAccumulate() {
        Permanent blocker = addBlockingCreature(player2);
        setupTower();
        harness.setHand(player1, List.of(new AlibansTower(), new AlibansTower()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, blocker.getId());
        harness.castAndResolveInstant(player1, 0, blocker.getId());

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(3);
    }

    @Test
    @DisplayName("A declared blocker boosted by its controller survives and kills an equal attacker")
    void boostedBlockerWinsCombat() {
        Permanent attacker = addCreatureReady(player1, new DeathSpeakers());
        Permanent blocker = addCreatureReady(player2, new DeathSpeakers());
        harness.setHand(player2, List.of(new AlibansTower()));
        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, blocker.getId());
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
        harness.assertInGraveyard(player1, "Death Speakers");
        harness.assertInGraveyard(player2, "Aliban's Tower");
    }

    private void setupTower() {
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.forceActivePlayer(player1);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new AlibansTower()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private Permanent addBlockingCreature(Player player) {
        Permanent creature = addCreatureReady(player, new DeathSpeakers());
        creature.setBlocking(true);
        return creature;
    }
}
