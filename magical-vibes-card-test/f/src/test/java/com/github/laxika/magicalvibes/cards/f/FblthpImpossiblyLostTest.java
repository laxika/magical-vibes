package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MirrorStrike;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FblthpImpossiblyLost.class, GrizzlyBears.class, Forest.class, MirrorStrike.class})
class FblthpImpossiblyLostTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage to an opponent draws two and shuffles Fblthp into its owner's library")
    void drawsTwoAndShufflesSelf() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        Permanent fblthp = addCreatureReady(player1, new FblthpImpossiblyLost());
        addCreatureReady(player1, new GrizzlyBears()).setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fblthp);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2)
                .anyMatch(card -> card instanceof FblthpImpossiblyLost);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Several attackers dealing combat damage trigger it only once")
    void triggersOncePerCombatDamageStep() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        addCreatureReady(player1, new FblthpImpossiblyLost()).setAttacking(true);
        addCreatureReady(player1, new GrizzlyBears()).setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Wins the game when the draw leaves the library empty")
    void winsWhenLibraryEmptied() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        addCreatureReady(player1, new FblthpImpossiblyLost());
        addCreatureReady(player1, new GrizzlyBears()).setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Wins the game even when drawing from an empty library")
    void winsWhenDrawingFromEmptyLibrary() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        addCreatureReady(player1, new FblthpImpossiblyLost());
        addCreatureReady(player1, new GrizzlyBears()).setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Combat damage to an opponent during an opponent's turn does not trigger it")
    void doesNotTriggerDuringOpponentsTurn() {
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        addCreatureReady(player1, new FblthpImpossiblyLost());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.setAttacking(true);
        bears.setAttackTarget(player1.getId());

        harness.setHand(player1, List.of(new MirrorStrike()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();
        resolveCombat(player2);

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Combat damage dealt to you does not trigger it")
    void doesNotTriggerOnDamageToYou() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        addCreatureReady(player1, new FblthpImpossiblyLost());
        addCreatureReady(player2, new GrizzlyBears()).setAttacking(true);

        resolveCombat(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
