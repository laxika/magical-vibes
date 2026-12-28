package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.SilverKnight;
import com.github.laxika.magicalvibes.cards.s.Stabilizer;
import com.github.laxika.magicalvibes.cards.s.Stifle;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({AstralSteel.class, SilverKnight.class, Stabilizer.class, Stifle.class})
class AstralSteelTest extends BaseCardTest {

    @Test
    @DisplayName("Gives target creature +1/+2 until end of turn")
    void boostsTargetCreature() {
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        castAstralSteel(knight);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(4);
    }

    @Test
    @DisplayName("Storm creates one copy for each spell cast before Astral Steel")
    void stormCopiesForEachPriorSpell() {
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        castEarlierThisTurn(gd, player1.getId(), new SilverKnight());
        castEarlierThisTurn(gd, player2.getId(), new SilverKnight());

        castAstralSteel(knight);
        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(2);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(8);
    }

    @Test
    @DisplayName("Storm copies may choose new targets")
    void stormCopyMayChooseNewTarget() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        Permanent newTarget = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        castEarlierThisTurn(gd, player1.getId(), new SilverKnight());

        castAstralSteel(originalTarget);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, newTarget.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, originalTarget)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, originalTarget)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, newTarget)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, newTarget)).isEqualTo(4);
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        castAstralSteel(knight);
        resolveAllTriggers();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(2);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        Permanent stabilizer = harness.addToBattlefieldAndReturn(player1, new Stabilizer());
        harness.setHand(player1, List.of(new AstralSteel()));
        addMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, stabilizer.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Can boost an opponent's creature")
    void boostsOpponentsCreature() {
        Permanent knight = harness.addToBattlefieldAndReturn(player2, new SilverKnight());
        castAstralSteel(knight);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(4);
    }

    @Test
    @DisplayName("Spells cast after Astral Steel do not increase its storm count")
    void laterSpellsDoNotIncreaseStormCount() {
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        castEarlierThisTurn(gd, player1.getId(), new SilverKnight());
        castAstralSteel(knight);
        castEarlierThisTurn(gd, player2.getId(), new SilverKnight());

        harness.passBothPriorities();
        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(1);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(6);
    }

    @Test
    @DisplayName("Storm can retarget a copy after the original target leaves the battlefield")
    void retargetsCopyAfterOriginalTargetLeaves() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        Permanent newTarget = harness.addToBattlefieldAndReturn(player2, new SilverKnight());
        castEarlierThisTurn(gd, player1.getId(), new SilverKnight());
        castAstralSteel(originalTarget);
        gd.playerBattlefields.get(player1.getId()).remove(originalTarget);
        gd.playerGraveyards.get(player1.getId()).add(originalTarget.getCard());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, newTarget.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, newTarget)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, newTarget)).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Each storm copy may choose a different new target")
    void eachCopyMayChooseADifferentTarget() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        Permanent firstNewTarget = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        Permanent secondNewTarget = harness.addToBattlefieldAndReturn(player2, new SilverKnight());
        castEarlierThisTurn(gd, player1.getId(), new SilverKnight());
        castEarlierThisTurn(gd, player2.getId(), new SilverKnight());

        castAstralSteel(originalTarget);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, firstNewTarget.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, secondNewTarget.getId());
        resolveAllTriggers();

        assertThat(List.of(originalTarget, firstNewTarget, secondNewTarget)).allSatisfy(knight -> {
            assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(4);
        });
        // The copies aren't cast, so only the two earlier spells and Astral Steel count.
        assertThat(CastHistory.countCast(gd.turnHistory())).isEqualTo(3);
    }

    @Test
    @CardUsed({AstralSteel.class, SilverKnight.class, Stifle.class})
    @DisplayName("Countering the storm ability stops the copies but not the original spell")
    void counteringStormAbilityStopsOnlyTheCopies() {
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new SilverKnight());
        castEarlierThisTurn(gd, player1.getId(), new SilverKnight());
        harness.setHand(player2, List.of(new Stifle()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        castAstralSteel(knight);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, gd.stack.getLast().getTargetableId());

        assertThat(gd.stagedCopies).isEmpty();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(4);
    }

    private void castAstralSteel(Permanent target) {
        harness.setHand(player1, List.of(new AstralSteel()));
        addMana();
        harness.castInstant(player1, 0, target.getId());
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
