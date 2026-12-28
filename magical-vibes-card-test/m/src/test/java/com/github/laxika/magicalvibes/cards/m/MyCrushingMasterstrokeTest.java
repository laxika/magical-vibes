package com.github.laxika.magicalvibes.cards.m;


import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.cards.c.ChimericMass;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({MyCrushingMasterstroke.class, DarksteelIngot.class, GrizzlyBears.class, Forest.class, ChimericMass.class})
class MyCrushingMasterstrokeTest extends BaseCardTest {

    @Test
    void stealsUntapsHastesAndForcesOpponentCreaturesToAttackTheirOwners() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        opponentCreature.tap();
        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(player2, new DarksteelIngot());
        opponentArtifact.tap();
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());

        resolveScheme();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(opponentCreature, opponentArtifact, ownCreature)
                .doesNotContain(opponentLand);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentLand);
        assertThat(opponentCreature.isTapped()).isFalse();
        assertThat(opponentArtifact.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentArtifact, Keyword.HASTE)).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(opponentCreature.getId(), MustAttackEffect.class)).isTrue();
        assertThat(FloatingCombatRules.mustAttackDefender(gd, opponentCreature.getId())).isEqualTo(player2.getId());
        assertThat(gd.hasFloatingEffectOnPermanent(ownCreature.getId(), MustAttackEffect.class)).isFalse();
    }

    @Test
    void returnsPermanentsAndClearsTemporaryEffectsAtEndOfTurn() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        resolveScheme();

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentCreature);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(opponentCreature);
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(opponentCreature.getId(), MustAttackEffect.class)).isFalse();
        assertThat(FloatingCombatRules.mustAttackDefender(gd, opponentCreature.getId())).isNull();
    }

    @Test
    void stolenArtifactAnimatedAfterResolutionMustAttackItsOwner() {
        Permanent mass = harness.addToBattlefieldAndReturn(player2, new ChimericMass());
        mass.setCounterCount(CounterType.CHARGE, 3);
        resolveScheme();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, mass)).isTrue();
        assertThat(gqs.hasKeyword(gd, mass, Keyword.HASTE)).isTrue();
        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void stolenCreatureOwnedBySchemeControllerDoesNotHaveToAttack() {
        GrizzlyBears bears = new GrizzlyBears();
        bears.setOwnerId(player1.getId());
        Permanent creature = addCreatureReady(player2, bears);
        resolveScheme();

        declareAttackers(List.of());

        assertThat(creature.isAttacking()).isFalse();
    }

    @Test
    void tappedStolenCreatureDoesNotHaveToAttack() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        resolveScheme();
        creature.tap();

        declareAttackers(List.of());

        assertThat(creature.isAttacking()).isFalse();
    }
    @Test
    @DisplayName("Each seized creature attacks its owner as it is now, after an ownership change")
    void seizedCreatureAttacksItsCurrentOwner() {
        GrizzlyBears bears = new GrizzlyBears();
        Permanent creature = addCreatureReady(player2, bears);
        gd.cardOwnerOverrides.put(bears.getId(), player1.getId());
        resolveScheme();

        assertThat(FloatingCombatRules.mustAttackDefender(gd, creature.getId())).isEqualTo(player1.getId());
        declareAttackers(List.of());

        assertThat(creature.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("Each of several seized creatures must attack its own owner")
    void eachSeizedCreatureAttacksItsOwnOwner() {
        GrizzlyBears yours = new GrizzlyBears();
        yours.setOwnerId(player1.getId());
        Permanent ownedByYou = addCreatureReady(player2, yours);
        Permanent ownedByOpponent = addCreatureReady(player2, new GrizzlyBears());

        resolveScheme();

        assertThat(FloatingCombatRules.mustAttackDefender(gd, ownedByYou.getId())).isEqualTo(player1.getId());
        assertThat(FloatingCombatRules.mustAttackDefender(gd, ownedByOpponent.getId())).isEqualTo(player2.getId());
    }

    private void resolveScheme() {
        MyCrushingMasterstroke scheme = new MyCrushingMasterstroke();
        gd.stack.add(TestStackDoor.triggered(scheme,
                player1.getId(),
                scheme.getName(),
                scheme.getCastingCostsAndSpellEffects()));
        harness.passBothPriorities();
    }
}
