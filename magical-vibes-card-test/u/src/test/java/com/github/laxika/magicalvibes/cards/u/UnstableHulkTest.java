package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(UnstableHulk.class)
class UnstableHulkTest extends BaseCardTest {

    @Test
    void turningFaceUpBoostsItGrantsTrampleAndSkipsNextTurn() {
        Permanent hulk = castFaceDown();

        turnFaceUp(hulk);
        harness.passBothPriorities();

        assertThat(hulk.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, hulk)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, hulk, Keyword.TRAMPLE)).isTrue();
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
    }

    @Test
    void faceUpBoostAndTrampleWearOffAtEndOfTurn() {
        Permanent hulk = castFaceDown();

        turnFaceUp(hulk);
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hulk)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, hulk, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    void skipsItsControllerNextTurn() {
        Permanent hulk = castFaceDown();

        turnFaceUp(hulk);
        harness.passBothPriorities();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);

        advanceTurn(player2);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();
    }

    @Test
    void castingFaceUpDoesNotGrantTheTurnedFaceUpAbility() {
        harness.setHand(player1, List.of(new UnstableHulk()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent hulk = findPermanent(player1, "Unstable Hulk");
        assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hulk)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, hulk, Keyword.TRAMPLE)).isFalse();
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void turningFaceUpOnOpponentsTurnSkipsControllersNextTurn() {
        Permanent hulk = castFaceDown();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        advanceTurn(player2);
        harness.ensurePriority(player1);

        turnFaceUp(hulk);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, hulk)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, hulk, Keyword.TRAMPLE)).isTrue();
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isZero();

        advanceTurn(player2);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();
        assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hulk)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, hulk, Keyword.TRAMPLE)).isFalse();
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new UnstableHulk()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent hulk = findPermanent(player1, "Unstable Hulk");
        assertThat(hulk.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hulk)).isEqualTo(2);
        return hulk;
    }

    private void turnFaceUp(Permanent hulk) {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(hulk));
    }

    private void advanceTurn(Player expectedActivePlayer) {
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(expectedActivePlayer, TurnStep.PRECOMBAT_MAIN);
    }
}
