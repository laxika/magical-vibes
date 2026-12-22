package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GravitySphere;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.Jump;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AppaAangsCompanion.class, AirElemental.class, GravitySphere.class, GrizzlyBears.class, Jump.class,
        Unsummon.class})
class AppaAangsCompanionTest extends BaseCardTest {

    @Test
    @DisplayName("Attack trigger targets another attacking creature without flying")
    void attackTriggerRestrictsTargets() {
        Permanent appa = addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(bears.getId())
                .doesNotContain(appa.getId());
    }

    @Test
    @DisplayName("Attack trigger grants flying until end of turn")
    void attackTriggerGrantsFlying() {
        addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A creature with flying cannot be targeted")
    void cannotTargetCreatureWithFlying() {
        addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent flyingCreature = addCreatureReady(player1, new AirElemental());

        declareAttackers(List.of(0, 1, 2));

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, flyingCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Nonattacking creatures are excluded from the attack trigger")
    void excludesNonattackingCreatures() {
        addCreatureReady(player1, new AppaAangsCompanion());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonattacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0, 1));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(attacker.getId())
                .doesNotContain(nonattacker.getId(), opponentCreature.getId());
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, nonattacker, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Attacking alone leaves no legal target and does not prompt")
    void attackingAloneHasNoLegalTarget() {
        addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A target removed from combat before resolution does not gain flying")
    void targetMustStillBeAttackingAtResolution() {
        addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        harness.handlePermanentChosen(player1, bears.getId());
        bears.setAttacking(false);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @CardUsed({AppaAangsCompanion.class, GrizzlyBears.class, GravitySphere.class})
    @DisplayName("Appa can't target itself even when it has lost flying")
    void cannotTargetItselfWithoutFlying() {
        harness.addToBattlefield(player2, new GravitySphere());
        Permanent appa = addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, appa, Keyword.FLYING)).isFalse();

        declareAttackers(List.of(0, 1));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(bears.getId());
    }

    @Test
    @CardUsed({AppaAangsCompanion.class, GrizzlyBears.class, Jump.class})
    @DisplayName("The trigger does not resolve if its target gained flying in response")
    void targetGainingFlyingInResponseBecomesIllegal() {
        addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Jump()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0, 1));
        harness.handlePermanentChosen(player1, bears.getId());
        harness.castAndResolveInstant(player1, 0, bears.getId());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
        assertThat(gameLogContains("fizzles")).isFalse();

        harness.passBothPriorities();

        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @CardUsed({AppaAangsCompanion.class, GrizzlyBears.class, Unsummon.class})
    @DisplayName("The target still gains flying after Appa leaves the battlefield in response")
    void triggerResolvesAfterAppaLeaves() {
        Permanent appa = addCreatureReady(player1, new AppaAangsCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0, 1));
        harness.handlePermanentChosen(player1, bears.getId());
        harness.castAndResolveInstant(player1, 0, appa.getId());
        harness.assertInHand(player1, "Appa, Aang's Companion");
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();

        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
    }
}
