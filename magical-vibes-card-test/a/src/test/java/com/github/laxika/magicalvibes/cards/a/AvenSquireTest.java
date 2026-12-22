package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenSquire.class, GrizzlyBears.class})
class AvenSquireTest extends BaseCardTest {

    @Test
    @DisplayName("Exalted — another creature attacking alone gets +1/+1")
    void allyAttackingAloneBoosted() {
        addCreatureReady(player1, new AvenSquire());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1)); // Grizzly Bears attacks alone
        harness.passBothPriorities(); // resolve exalted trigger

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Exalted — the Squire attacking alone boosts itself")
    void selfAttackingAloneBoosted() {
        Permanent squire = addCreatureReady(player1, new AvenSquire());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities(); // resolve exalted trigger

        assertThat(gqs.getEffectivePower(gd, squire)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, squire)).isEqualTo(2);
    }

    @Test
    @DisplayName("Exalted boost wears off at end of turn")
    void boostWearsOff() {
        addCreatureReady(player1, new AvenSquire());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Exalted does not trigger when attacking with more than one creature")
    void noTriggerWhenNotAlone() {
        addCreatureReady(player1, new AvenSquire());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1)); // both attack — not alone

        assertThat(gd.stack).noneMatch(e -> e.getCard().getName().equals("Aven Squire"));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Each Squire contributes an exalted boost to the lone attacker")
    void multipleSquiresBoostTheSameAttacker() {
        Permanent attacker = addCreatureReady(player1, new AvenSquire());
        Permanent otherSquire = addCreatureReady(player1, new AvenSquire());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, otherSquire)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, otherSquire)).isEqualTo(1);
    }

    @Test
    @DisplayName("Exalted does not boost an opponent's lone attacker")
    void opponentsSquireDoesNotContributeABoost() {
        addCreatureReady(player1, new AvenSquire());
        Permanent attacker = addCreatureReady(player2, new AvenSquire());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Exalted still resolves after the Squire leaves the battlefield")
    void sourceLeavingDoesNotStopTheBoost() {
        Permanent squire = addCreatureReady(player1, new AvenSquire());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, squire));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Aven Squire");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Exalted does not trigger when one of two declared attackers leaves combat")
    void remainingAttackerDoesNotReceiveABoost() {
        Permanent squire = addCreatureReady(player1, new AvenSquire());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, squire)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, squire)).isEqualTo(1);
    }

    @Test
    @DisplayName("Exalted still boosts a creature removed from combat before resolution")
    void boostDoesNotRequireCreatureToRemainAttacking() {
        Permanent attacker = addCreatureReady(player1, new AvenSquire());

        declareAttackers(player1, List.of(0));
        assertThat(gd.stack).hasSize(1);
        attacker.setAttacking(false);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }
}
