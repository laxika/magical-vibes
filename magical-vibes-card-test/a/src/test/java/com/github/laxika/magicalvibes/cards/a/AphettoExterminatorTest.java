package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BranchsnapLorian;
import com.github.laxika.magicalvibes.cards.m.MacetailHystrodon;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SkirkAlarmist;
import com.github.laxika.magicalvibes.cards.w.WhiteKnight;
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

@CardUsed({AphettoExterminator.class, MacetailHystrodon.class, BranchsnapLorian.class, WhiteKnight.class,
        SkirkAlarmist.class, Shock.class})
class AphettoExterminatorTest extends BaseCardTest {

    @Test
    @DisplayName("Turning it face up gives only the target creature -3/-3, until end of turn")
    void turningFaceUpGivesTargetCreatureMinusThreeMinusThreeUntilEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new MacetailHystrodon());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new MacetailHystrodon());
        Permanent exterminator = castFaceDown();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(exterminator));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(target.getId(), other.getId(), exterminator.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, exterminator)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, exterminator)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(4);
    }

    @Test
    @DisplayName("A target whose toughness drops to 0 or less is put into its owner's graveyard")
    void turningFaceUpPutsTargetWithLethalToughnessReductionIntoGraveyard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BranchsnapLorian());
        Permanent exterminator = castFaceDown();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(exterminator));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Branchsnap Lorian");
        harness.assertInGraveyard(player2, "Branchsnap Lorian");
    }

    @Test
    @DisplayName("With no other creature the mandatory trigger targets Aphetto Exterminator itself")
    void mandatoryTriggerCanTargetExterminatorItself() {
        Permanent exterminator = castFaceDown();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(exterminator));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(exterminator.getId());
        harness.handlePermanentChosen(player1, exterminator.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aphetto Exterminator");
        harness.assertInGraveyard(player1, "Aphetto Exterminator");
    }

    @Test
    @DisplayName("Casting it face up doesn't trigger the ability")
    void castingFaceUpDoesNotTriggerToughnessReduction() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BranchsnapLorian());
        harness.setHand(player1, List.of(new AphettoExterminator()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Aphetto Exterminator");
        harness.assertOnBattlefield(player2, "Branchsnap Lorian");
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("It can't be turned face up without paying the full morph cost")
    void turningFaceUpRequiresFullMorphCost() {
        Permanent exterminator = castFaceDown();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.turnFaceUp(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(exterminator)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(exterminator.isFaceDown()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A creature with protection from black can't be chosen as the target")
    void protectionFromBlackPreventsChoosingCreatureAsTriggerTarget() {
        Permanent protectedCreature = harness.addToBattlefieldAndReturn(player2, new WhiteKnight());
        Permanent exterminator = castFaceDown();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(exterminator));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .doesNotContain(protectedCreature.getId())
                .containsExactly(exterminator.getId());
        harness.handlePermanentChosen(player1, exterminator.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "White Knight");
        harness.assertInGraveyard(player1, "Aphetto Exterminator");
    }

    @Test
    @DisplayName("Being turned face up by another card's effect triggers the ability without paying the morph cost")
    void turnedFaceUpByAnEffectTriggers() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new MacetailHystrodon());
        Permanent exterminator = castFaceDown();
        Permanent alarmist = addCreatureReady(player1, new SkirkAlarmist());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(alarmist), null,
                exterminator.getId());
        harness.passBothPriorities();

        assertThat(exterminator.isFaceDown()).isFalse();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("The trigger still resolves if Aphetto Exterminator dies in response")
    void triggerResolvesAfterExterminatorDies() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new MacetailHystrodon());
        Permanent exterminator = castFaceDown();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(exterminator));
        harness.handlePermanentChosen(player1, target.getId());

        harness.castInstant(player2, 0, exterminator.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aphetto Exterminator");
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Being revealed as it dies face down doesn't trigger the ability")
    void dyingFaceDownDoesNotTrigger() {
        harness.addToBattlefield(player2, new BranchsnapLorian());
        Permanent exterminator = castFaceDown();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, exterminator.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aphetto Exterminator");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Branchsnap Lorian");
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AphettoExterminator()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        return findPermanent(player1, "Aphetto Exterminator");
    }
}
