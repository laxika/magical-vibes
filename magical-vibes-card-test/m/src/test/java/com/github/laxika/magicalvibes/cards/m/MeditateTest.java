package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Meditate.class, Forest.class})
class MeditateTest extends BaseCardTest {

    private List<Card> castMeditate() {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            library.add(new Forest());
        }
        harness.setLibrary(player1, library);

        harness.castFromHand(player1, new Meditate(), "{2}{U}");
        harness.passBothPriorities();
        return library;
    }

    @Test
    @DisplayName("Draws four cards")
    void drawsFourCards() {
        List<Card> library = castMeditate();

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(library.get(0), library.get(1), library.get(2), library.get(3));
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(library.get(4), library.get(5));
    }

    @Test
    @DisplayName("Queues a skip of the caster's next turn only")
    void queuesSkipNextTurn() {
        castMeditate();

        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isEqualTo(0);
    }

    @Test
    @DisplayName("Skipping a turn leaves the untap, draw and combat-phase queues alone")
    void queuesNothingButTheTurnSkip() {
        castMeditate();

        assertThat(FloatingCombatRules.skipNextCount(gd, null, SkipKind.UNTAP_STEP)).isZero();
        assertThat(FloatingCombatRules.skipNextCount(gd, null, SkipKind.DRAW_STEP)).isZero();
        assertThat(FloatingCombatRules.skipNextCount(gd, null, SkipKind.COMBAT_PHASE)).isZero();
    }

    @Test
    @DisplayName("The caster's next turn is skipped")
    void skipsNextTurn() {
        castMeditate();

        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);

        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(0);
    }

    @Test
    @DisplayName("Casting during the opponent's turn skips the caster's upcoming turn")
    void skipsUpcomingTurnWhenCastDuringOpponentsTurn() {
        advanceTurn();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        castMeditate();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();

        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Two resolved Meditates skip two successive turns")
    void multipleMeditatesSkipSuccessiveTurns() {
        castMeditate();
        castMeditate();

        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(2);
        advanceTurn();
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(2);
        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        advanceTurn();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();

        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);
        assertThat(gd.activePlayerId).isEqualTo(player1.getId());
    }

    private void advanceTurn() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
    }
}
