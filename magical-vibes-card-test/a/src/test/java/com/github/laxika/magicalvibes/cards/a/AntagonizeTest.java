package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Antagonize.class, GrizzlyBears.class, FountainOfYouth.class})
class AntagonizeTest extends BaseCardTest {

    @Test
    @DisplayName("Target creature gets +4/+3")
    void givesTargetCreaturePlusFourPlusThree() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAntagonize(bear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(3);
    }

    @Test
    @DisplayName("The boost ends at cleanup")
    void boostWearsOffAtCleanup() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAntagonize(bear.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
    }

    @Test
    @DisplayName("Doesn't resolve if its target left the battlefield")
    void fizzlesIfTargetIsRemovedBeforeResolution() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Antagonize()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, bear.getId());
        gd.playerBattlefields.get(player1.getId()).clear();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent fountain = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new Antagonize()));
        harness.addMana(player1, ManaColor.RED, 2);

        UUID fountainId = fountain.getId();
        assertThatThrownBy(() -> harness.castInstant(player1, 0, fountainId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Can target an opponent's creature and boosts only that creature")
    void canBoostOpponentsCreatureWithoutBoostingOtherCreatures() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castAntagonize(target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(3);
        assertThat(PermanentGrants.powerBoostOf(gd, ownCreature)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownCreature)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, otherCreature)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, otherCreature)).isZero();
    }

    @Test
    @DisplayName("Two casts on one creature add up and both end at cleanup")
    void multipleCastsStackAndBothExpireAtCleanup() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAntagonize(bear.getId());
        castAntagonize(bear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(8);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(6);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
    }

    @Test
    @DisplayName("A creature damaged beyond its base toughness survives the boost ending at cleanup")
    void damagedCreatureSurvivesBoostEndingAtCleanup() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAntagonize(bear.getId());
        // CR 514.2: marked damage is removed at the same time as the boost ends.
        bear.setMarkedDamage(4);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bear.getMarkedDamage()).isZero();
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);
    }

    private void castAntagonize(UUID targetId) {
        harness.setHand(player1, List.of(new Antagonize()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, targetId);
    }
}
