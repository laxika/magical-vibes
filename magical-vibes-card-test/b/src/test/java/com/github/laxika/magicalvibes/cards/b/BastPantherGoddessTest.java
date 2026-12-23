package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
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

@CardUsed({BastPantherGoddess.class, GrizzlyBears.class, Unsummon.class})
class BastPantherGoddessTest extends BaseCardTest {

    @Test
    @DisplayName("Bast stays in combat and gets the smaller boost when a creature leaves in response to the trigger")
    void bastKeepsAttackingWhenCreatureCountDropsInResponse() {
        Permanent bast = addCreatureReady(player1, new BastPantherGoddess());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent leaving = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, bast.getId());
        harness.castAndResolveInstant(player1, 0, leaving.getId());

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(bast.isAttacking()).isTrue();

        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, bast)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bast)).isEqualTo(6);
    }

    @Test
    @DisplayName("The boost doesn't change with later creatures and ends at end of turn")
    void boostIsLockedInAndExpiresAtEndOfTurn() {
        addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, attacker.getId());
        resolveAllTriggers();
        addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(4);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Bast can't attack or block while you control fewer than three creatures")
    void cannotAttackOrBlockWithFewerThanThreeControlledCreatures() {
        Permanent bast = addCreatureReady(player1, new BastPantherGoddess());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers(player2);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player1.getId()).indexOf(bast),
                gd.playerBattlefields.get(player2.getId()).indexOf(attacker)))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Bast can attack while you control three creatures, counting itself")
    void canAttackWhenControllingThreeCreatures() {
        Permanent bast = addCreatureReady(player1, new BastPantherGoddess());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, bast.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bast can block while you control three creatures, counting itself")
    void canBlockWhenControllingThreeCreatures() {
        Permanent bast = addCreatureReady(player1, new BastPantherGoddess());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player1.getId()).indexOf(bast),
                gd.playerBattlefields.get(player2.getId()).indexOf(attacker))));

        assertThat(bast.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("The target attacking creature gets +X/+X for the creatures you control")
    void attackingCreatureGetsPlusXPlusXEqualToControlledCreatureCount() {
        addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(5);
    }

    @Test
    @DisplayName("Attacking with another creature triggers Bast even while Bast itself can't attack")
    void triggersEvenWhenBastCannotAttack() {
        addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(1));
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(4);
    }

    @Test
    @DisplayName("Attacking with several creatures triggers only once")
    void multipleAttackersProduceOnlyOneBoost() {
        addCreatureReady(player1, new BastPantherGoddess());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1, 2));
        harness.handlePermanentChosen(player1, first.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creatures are counted as the trigger resolves")
    void creatureCountIsDeterminedWhenTriggerResolves() {
        addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        addCreatureReady(player1, new GrizzlyBears());
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(5);
    }

    @Test
    @DisplayName("Can target only an attacking creature")
    void nonattackingCreatureCannotBeChosen() {
        Permanent bast = addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, bast.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bast)).isEqualTo(4);
    }

    @Test
    @DisplayName("Doesn't trigger when an opponent attacks")
    void doesNotTriggerForOpponentsAttack() {
        addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player2, List.of(0));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Opponents' creatures don't count toward letting Bast attack")
    void twoControlledCreaturesAreInsufficientEvenWithOpposingCreatures() {
        addCreatureReady(player1, new BastPantherGoddess());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The trigger still resolves after Bast leaves, counting only the remaining creatures")
    void triggerStillResolvesAfterBastLeavesAndCountsOnlyRemainingCreatures() {
        Permanent bast = addCreatureReady(player1, new BastPantherGoddess());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        gd.playerBattlefields.get(player1.getId()).remove(bast);
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
    }
}
