package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.b.BatteringCraghorn;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.FblthpLostOnTheRange;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TeferiMageOfZhalfir;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The top of the stack resolves, or the step ends, only once all players pass without anyone acting in between (CR
 * 117.4): a special action taken after an opponent passed gives that opponent priority again.
 */
@CardUsed({BatteringCraghorn.class, DryadArbor.class, FblthpLostOnTheRange.class, Forest.class, GrizzlyBears.class,
        LeoninArbiter.class, Shock.class, TeferiMageOfZhalfir.class})
class SpecialActionPassesTest extends BaseCardTest {

    private void main(Player active) {
        harness.forceActivePlayer(active);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /** {@code player2} casts Shock at {@code player1} in {@code active}'s main phase and passes. */
    private void opponentCastsShockAndPasses(Player active) {
        main(active);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.ensurePriority(player1);
    }

    /** {@code player1} passes once: Shock is still on the stack, as {@code player2} has priority. */
    private void assertOpponentHasPriorityAfterAPass() {
        harness.passPriority(player1);
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Shock");
        harness.assertLife(player1, 20);
        harness.passPriority(player2);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Turning a permanent face up")
    void turningAPermanentFaceUp() {
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        main(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent craghorn = findPermanent(player1, "Battering Craghorn");
        opponentCastsShockAndPasses(player2);
        harness.addMana(player1, ManaColor.RED, 3);

        gs.turnFaceUp(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(craghorn), null, List.of());

        assertThat(craghorn.isFaceDown()).isFalse();
        assertOpponentHasPriorityAfterAPass();
    }

    @Test
    @DisplayName("Playing a land with flash")
    void playingALandWithFlash() {
        harness.addToBattlefield(player1, new TeferiMageOfZhalfir());
        main(player1);
        harness.setHand(player1, List.of(new Shock(), new DryadArbor()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player1.getId());
        // The opponent acted after the active player passed, then passed themselves.
        gd.priorityPassedBy.add(player2.getId());

        harness.playLand(player1, 0);

        harness.assertOnBattlefield(player1, "Dryad Arbor");
        assertOpponentHasPriorityAfterAPass();
    }

    @Test
    @DisplayName("Paying to ignore Leonin Arbiter")
    void payingTheSearchTax() {
        harness.addToBattlefield(player2, new LeoninArbiter());
        opponentCastsShockAndPasses(player2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.paySearchTax(player1);

        assertOpponentHasPriorityAfterAPass();
    }

    @Test
    @DisplayName("Plotting a card")
    void plottingACard() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Forest()));
        main(player1);
        harness.addMana(player1, ManaColor.GREEN, 2);
        // The opponent acted after the active player passed, then passed themselves.
        gd.priorityPassedBy.add(player2.getId());

        harness.plotFromLibraryTop(player1);

        assertThat(gd.plottedCardIds).hasSize(1);
        assertThat(gd.priorityPassedBy).isEmpty();
    }
}
