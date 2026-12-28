package com.github.laxika.magicalvibes.cards.c;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.a.Aethersnatch;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.e.Expansion;
import com.github.laxika.magicalvibes.cards.s.SauroformHybrid;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CodeOfConstraint.class, SauroformHybrid.class, Forest.class, Expansion.class, Aethersnatch.class})
class CodeOfConstraintTest extends BaseCardTest {

    @Test
    void debuffsDrawsTapsAndLocksDuringMainPhase() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new SauroformHybrid());
        harness.setHand(player1, List.of(new CodeOfConstraint()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.castAndResolveInstant(player1, 0, bear.getId());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(-2);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);
        assertThat(bear.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bear.getId())).isEqualTo(1);
    }

    @Test
    void onlyDebuffsAndDrawsOutsideMainPhase() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new SauroformHybrid());
        harness.setHand(player1, List.of(new CodeOfConstraint()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.castAndResolveInstant(player1, 0, bear.getId());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(-2);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);
        assertThat(bear.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, bear.getId())).isZero();
    }

    @Test
    void cannotTargetNonCreaturePermanent() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new CodeOfConstraint()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    void addendumAppliesDuringPostcombatMainAndLocksExactlyOneUntap() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SauroformHybrid());
        creature.tap();
        harness.setHand(player1, List.of(new CodeOfConstraint()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(-2);
        harness.assertInHand(player1, "Forest");
        harness.performUntapStep(player1);
        assertThat(creature.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(creature.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    void opponentsMainPhaseDoesNotGrantAddendum() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SauroformHybrid());
        harness.setHand(player1, List.of(new CodeOfConstraint()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(-2);
        harness.assertInHand(player1, "Forest");
        assertThat(creature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isZero();
    }

    @Test
    void illegalTargetPreventsDrawing() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SauroformHybrid());
        harness.setHand(player1, List.of(new CodeOfConstraint()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, creature.getId());
        gd.playerBattlefields.get(player2.getId()).remove(creature);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({CodeOfConstraint.class, SauroformHybrid.class, Forest.class, Expansion.class})
    void spellCopyDoesNotReceiveAddendumBonus() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SauroformHybrid());
        CodeOfConstraint original = new CodeOfConstraint();
        harness.setHand(player1, List.of(original, new Expansion()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castInstant(player1, 0, creature.getId());
        harness.castInstant(player1, 0, 0, original.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(-2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(creature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isZero();
    }

    @Test
    @DisplayName("Addendum doesn't apply for a player who gained control of the spell cast during its caster's main phase")
    void addendumNeedsTheControllerToHaveCastTheSpell() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SauroformHybrid());
        CodeOfConstraint code = new CodeOfConstraint();
        harness.setHand(player2, List.of(code));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.setHand(player1, List.of(new Aethersnatch()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castInstant(player2, 0, creature.getId());
        harness.passPriority(player2);
        harness.castAndResolveInstant(player1, 0, code.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(-2);
        assertThat(creature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, creature.getId())).isZero();
    }
}
