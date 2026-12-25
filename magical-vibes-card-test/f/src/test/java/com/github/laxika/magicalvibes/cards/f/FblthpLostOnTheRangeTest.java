package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.a.AncestralVision;
import com.github.laxika.magicalvibes.cards.p.PlanTheHeist;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FblthpLostOnTheRange.class, FutureSight.class, GrizzlyBears.class, Plains.class,
        PlanTheHeist.class, FinalShowdown.class, FailedFording.class, AncestralVision.class})
class FblthpLostOnTheRangeTest extends BaseCardTest {

    @Test
    @DisplayName("Plots a nonland card from the top of the library for its mana cost")
    void plotsNonlandCardFromLibraryTopForItsManaCost() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.plotFromLibraryTop(player1);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(card -> card.getId())
                .contains(bears.getId());
        assertThat(gd.plottedCardIds).contains(bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A land on top of the library can't be plotted")
    void cannotPlotLandFromLibraryTop() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        Plains plains = new Plains();
        harness.setLibrary(player1, List.of(plains));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.plotFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(plains);
        assertThat(gd.plottedCardIds).doesNotContain(plains.getId());
    }

    @Test
    @DisplayName("The top card can be plotted for its own printed plot cost")
    void canUsePrintedPlotCostFromLibraryTop() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        PlanTheHeist heist = new PlanTheHeist();
        harness.setLibrary(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.plotFromLibraryTop(player1);

        assertThat(gd.plottedCardIds).contains(heist.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The top card can't be plotted once Fblthp has lost its abilities")
    void cannotPlotAfterFblthpLosesItsAbilities() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        PlanTheHeist heist = new PlanTheHeist();
        harness.setLibrary(player1, List.of(heist));
        harness.setHand(player1, List.of(new FinalShowdown()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castModalInstantWithModes(player1, 0, 1, 3, new int[]{0}, List.of());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.plotFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(heist);
        assertThat(gd.plottedCardIds).doesNotContain(heist.getId());
    }

    @Test
    @DisplayName("A top card with no mana cost can't be plotted")
    void cannotPlotCardWithNoManaCost() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        AncestralVision vision = new AncestralVision();
        harness.setLibrary(player1, List.of(vision));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.plotFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(vision);
        assertThat(gd.plottedCardIds).doesNotContain(vision.getId());
    }

    @Test
    @DisplayName("Fblthp in a library shows nobody the top card")
    void fblthpDoesNotRevealItselfWhileInLibrary() {
        harness.setLibrary(player1, List.of(new FblthpLostOnTheRange()));
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[],[]]"));
        assertThat(harness.getConn1().getSentMessages())
                .noneMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{"));
    }

    @Test
    @DisplayName("Only Fblthp's controller sees the top card, with or without priority")
    void topCardIsVisibleOnlyToControllerWithoutPriority() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        harness.setLibrary(player1, List.of(new PlanTheHeist()));
        harness.forceActivePlayer(player2);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{"));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{"));
    }

    @Test
    @DisplayName("The top card can't be plotted during an opponent's turn")
    void cannotPlotDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        PlanTheHeist heist = new PlanTheHeist();
        harness.setLibrary(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.plotFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(heist);
    }

    @Test
    @DisplayName("A plotted card can be cast without paying its mana cost only on a later turn")
    void plottedCardCannotBeCastUntilLaterTurn() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        FblthpLostOnTheRange plotted = new FblthpLostOnTheRange();
        harness.setLibrary(player1, List.of(plotted));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.plotFromLibraryTop(player1);

        assertThatThrownBy(() -> harness.castFromExile(player1, plotted.getId()))
                .isInstanceOf(IllegalStateException.class);
        gd.turnNumber++;
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.castFromExile(player1, plotted.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Fblthp, Lost on the Range");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when they can't pay")
    void wardCountersOpponentsSpellWhenTheyCannotPay() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        harness.setHand(player2, List.of(new FailedFording()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Fblthp, Lost on the Range"));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Fblthp, Lost on the Range");
        harness.assertInGraveyard(player2, "Failed Fording");
    }

    @Test
    @DisplayName("Paying for ward lets an opponent's spell resolve")
    void payingWardAllowsOpponentsSpellToResolve() {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        harness.setHand(player2, List.of(new FailedFording()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Fblthp, Lost on the Range"));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Fblthp, Lost on the Range");
        harness.assertInHand(player1, "Fblthp, Lost on the Range");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    private void topCardWithTwoGreen(GrizzlyBears bears) {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("With another permission to cast it, the top card is cast when its player casts it")
    void castsTheTopCardWhenAnotherPermissionAllowsIt() {
        harness.addToBattlefield(player1, new FutureSight());
        GrizzlyBears bears = new GrizzlyBears();
        topCardWithTwoGreen(bears);

        harness.castFromLibraryTop(player1);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(bears.getId()));
        assertThat(gd.plottedCardIds).isEmpty();
    }

    @Test
    @DisplayName("With another permission to cast it, the top card is plotted when its player plots it")
    void plotsTheTopCardWhenAnotherPermissionAllowsCastingIt() {
        harness.addToBattlefield(player1, new FutureSight());
        GrizzlyBears bears = new GrizzlyBears();
        topCardWithTwoGreen(bears);

        harness.plotFromLibraryTop(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.plottedCardIds).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Fblthp alone lets the top card be plotted but not cast")
    void doesNotLetTheTopCardBeCast() {
        GrizzlyBears bears = new GrizzlyBears();
        topCardWithTwoGreen(bears);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
        assertThat(gd.plottedCardIds).isEmpty();
    }

    @Test
    @DisplayName("The client is offered plotting the top card apart from casting it, and only while it can be paid")
    void offersPlottingApartFromCasting() {
        GrizzlyBears bears = new GrizzlyBears();
        topCardWithTwoGreen(bears);
        assertThat(harness.publishedGameState(player1).playableLibraryTopCards())
                .extracting(CardView::plotFromLibraryTop).containsExactly(true);

        harness.addToBattlefield(player1, new FutureSight());
        assertThat(harness.publishedGameState(player1).playableLibraryTopCards())
                .extracting(CardView::plotFromLibraryTop).containsExactly(false, true);

        gd.playerManaPools.get(player1.getId()).clear();
        assertThat(harness.publishedGameState(player1).playableLibraryTopCards()).isEmpty();
    }
}
