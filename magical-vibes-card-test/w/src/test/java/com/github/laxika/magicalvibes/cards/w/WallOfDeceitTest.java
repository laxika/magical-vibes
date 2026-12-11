package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.c.CacklingCounterpart;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WallOfDeceit.class, Clone.class, CacklingCounterpart.class, DoubleMajor.class})
class WallOfDeceitTest extends BaseCardTest {

    @Test
    void morphsFaceDownAndCanBeTurnedFaceUp() {
        harness.setHand(player1, List.of(new WallOfDeceit()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        Permanent wall = findPermanent(player1, "Wall of Deceit");
        assertThat(wall.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, wall)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, wall)).isEqualTo(2);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(wall));
        harness.passBothPriorities();

        assertThat(wall.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, wall)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, wall)).isEqualTo(5);
    }

    @Test
    void canTurnItselfFaceDownForThreeMana() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new WallOfDeceit());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(wall.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, wall)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, wall)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void canTurnItselfFaceDownAndBackUpForItsMorphCost() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new WallOfDeceit());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, 0);

        assertThat(wall.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, wall)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, wall)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void faceDownAbilityUsesTheStackAndDoesNotRequireTapping() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new WallOfDeceit());
        wall.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(wall.isFaceDown()).isFalse();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.passBothPriorities();

        assertThat(wall.isFaceDown()).isTrue();
        assertThat(wall.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(wall);
    }

    @Test
    void faceDownWallCannotActivateItsPrintedAbility() {
        harness.addToBattlefield(player1, new WallOfDeceit());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void morphIsImmediateAndRequiresBlueMana() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new WallOfDeceit());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(wall.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, 0);

        assertThat(wall.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    void faceUpWallCannotAttack() {
        addCreatureReady(player1, new WallOfDeceit());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void turningFaceDownAllowsAttackingAndMorphDoesNotRemoveItFromCombat() {
        Permanent wall = addCreatureReady(player1, new WallOfDeceit());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(List.of(0)));

        assertThat(wall.isAttacking()).isTrue();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> harness.turnFaceUp(player1, 0));

        assertThat(wall.isFaceDown()).isFalse();
        assertThat(wall.isAttacking()).isTrue();
        assertThat(wall.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A Clone copying Wall of Deceit stays a copy under its face-down status when it turns itself face down")
    void cloneKeepsItsCopyWhenTurnedFaceDown() {
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfDeceit());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, wall.getId());
        Permanent clone = findPermanent(player1, "Wall of Deceit");
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(clone), 0, null, null);
        harness.passBothPriorities();

        assertThat(clone.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, clone)).isEqualTo(2);
        assertThat(clone.getCard().getName()).isEqualTo("Wall of Deceit");
    }

    @Test
    @DisplayName("A Clone copying Wall of Deceit has its morph, so it can be turned face up again for {U}")
    void cloneTurnedFaceDownCanBeTurnedFaceUpForTheCopiedMorphCost() {
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfDeceit());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, wall.getId());
        Permanent clone = findPermanent(player1, "Wall of Deceit");

        turnFaceDownAndBackUp(clone);

        assertThat(clone.isFaceDown()).isFalse();
        assertThat(clone.getCard().getName()).isEqualTo("Wall of Deceit");
        assertThat(gqs.getEffectivePower(gd, clone)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, clone)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A token copy of Wall of Deceit has its morph, so it can be turned face up again for {U}")
    void tokenCopyTurnedFaceDownCanBeTurnedFaceUpForTheCopiedMorphCost() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new WallOfDeceit());
        harness.setHand(player1, List.of(new CacklingCounterpart()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castAndResolveInstant(player1, 0, wall.getId());
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();

        turnFaceDownAndBackUp(token);

        assertThat(token.isFaceDown()).isFalse();
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A token copy of a Wall of Deceit spell has its morph, so it can be turned face up again for {U}")
    void spellTokenCopyTurnedFaceDownCanBeTurnedFaceUpForTheCopiedMorphCost() {
        WallOfDeceit spell = new WallOfDeceit();
        harness.setHand(player1, List.of(spell, new DoubleMajor()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, spell.getId());
        harness.passBothPriorities();
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();

        turnFaceDownAndBackUp(token);

        assertThat(token.isFaceDown()).isFalse();
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private void turnFaceDownAndBackUp(Permanent permanent) {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(permanent), 0, null, null);
        harness.passBothPriorities();
        assertThat(permanent.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(permanent));
    }
}
