package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.cards.b.BeholdTheMultiverse;
import com.github.laxika.magicalvibes.cards.d.DjinnOfFoolsFall;
import com.github.laxika.magicalvibes.cards.f.FblthpLostOnTheRange;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.verify;

/**
 * Foretelling and plotting a card are special actions with messages of their own (CR 116.2h, 116.2k): the server takes
 * one exactly when the state it published offers it.
 */
@CardUsed({BeholdTheMultiverse.class, DjinnOfFoolsFall.class, FblthpLostOnTheRange.class, Forest.class,
        GrizzlyBears.class, Island.class})
@DisplayName("Foretelling and plotting a card with their messages")
class ForetellAndPlotMessageTest extends BeginCastMessageTestBase {

    /** A time player one has priority, or doesn't. */
    enum Moment { MAIN_PHASE, SPELL_ON_THE_STACK, UPKEEP, OPPONENTS_MAIN_PHASE, OPPONENTS_PRIORITY }

    @Test
    @DisplayName("A foretell card is exiled face down for {2}, and the message carries only its place in the hand")
    void foretells() throws Exception {
        BeholdTheMultiverse behold = new BeholdTheMultiverse();
        harness.setHand(player1, List.of(new GrizzlyBears(), behold));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        assertThat(state(player1).playableForetellIndices()).containsExactly(1);

        foretell(player1, 1);

        assertNoError();
        assertThat(gd.findExiledCard(behold.getId())).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A card that can be cast and foretold is offered for both, and foretelling it doesn't cast it")
    void foretellsACastableCard() throws Exception {
        BeholdTheMultiverse behold = new BeholdTheMultiverse();
        harness.setHand(player1, List.of(behold));
        harness.addMana(player1, ManaColor.BLUE, 4);
        assertThat(state(player1).playableCardIndices()).containsExactly(0);
        assertThat(state(player1).playableForetellIndices()).containsExactly(0);

        foretell(player1, 0);

        assertNoError();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("A card without foretell is refused")
    void onlyForetellCardsAreForetold() throws Exception {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        assertThat(state(player1).playableForetellIndices()).isEmpty();

        foretell(player1, 0);

        assertRefused();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Moment.class)
    @DisplayName("Foretelling is accepted exactly when it is offered: with priority in one's own turn")
    void foretellTiming(Moment moment) throws Exception {
        moveTo(moment);
        BeholdTheMultiverse behold = new BeholdTheMultiverse();
        harness.setHand(player1, List.of(behold));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        boolean allowed = switch (moment) {
            case MAIN_PHASE, SPELL_ON_THE_STACK, UPKEEP -> true;
            case OPPONENTS_MAIN_PHASE, OPPONENTS_PRIORITY -> false;
        };
        assertThat(state(player1).playableForetellIndices().contains(0)).isEqualTo(allowed);

        foretell(player1, 0);

        assertTaken(behold, allowed);
    }

    @Test
    @DisplayName("Foretelling is neither offered nor accepted while the mana for it is still in untapped lands")
    void foretellingNeedsManaInThePool() throws Exception {
        islands(player1, 2);
        harness.setHand(player1, List.of(new BeholdTheMultiverse()));
        assertThat(state(player1).playableForetellIndices()).isEmpty();

        foretell(player1, 0);

        assertRefused();
    }

    @Test
    @DisplayName("A plot card is exiled for its plot cost, and nothing is cast")
    void plots() throws Exception {
        DjinnOfFoolsFall djinn = new DjinnOfFoolsFall();
        harness.setHand(player1, List.of(new GrizzlyBears(), djinn));
        harness.addMana(player1, ManaColor.BLUE, 5);
        assertThat(state(player1).plottableCardIndices()).containsExactly(1);
        assertThat(state(player1).playableCardIndices()).containsExactly(1);

        plot(player1, 1);

        assertNoError();
        assertThat(gd.plottedCardIds).containsExactly(djinn.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A plot card its player has only the plot cost for is offered for plotting, not for casting")
    void plotCostDoesNotCastTheCard() throws Exception {
        harness.setHand(player1, List.of(new DjinnOfFoolsFall()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThat(state(player1).plottableCardIndices()).containsExactly(0);
        assertThat(state(player1).playableCardIndices()).isEmpty();
        assertThat(state(player1).potentialPlayableCardIndices()).isEmpty();
        assertThat(state(player1).hand().getFirst().alternativeCosts()).isEmpty();
        begin(player1, forCost(0, "printed"));

        assertRefused();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
        assertThat(gd.plottedCardIds).isEmpty();
    }

    @Test
    @DisplayName("Asking for a plot card's alternative cost without naming it neither plots nor casts the card")
    void unnamedAlternativeCostDoesNotPlotTheCard() throws Exception {
        harness.setHand(player1, List.of(new DjinnOfFoolsFall()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        begin(player1, new BeginCastRequest(0, null, null, null, null, null, null, null, null, null, null, null, true,
                null, null));

        assertRefused();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
        assertThat(gd.plottedCardIds).isEmpty();
    }

    @Test
    @DisplayName("A plot card castable with the mana of untapped lands isn't offered for plotting until it is in the pool")
    void plottingNeedsManaInThePool() throws Exception {
        islands(player1, 5);
        DjinnOfFoolsFall djinn = new DjinnOfFoolsFall();
        harness.setHand(player1, List.of(djinn));
        assertThat(state(player1).potentialPlayableCardIndices()).containsExactly(0);
        assertThat(state(player1).plottableCardIndices()).isEmpty();

        plot(player1, 0);

        assertRefused();
        for (int i = 0; i < 4; i++) {
            harness.tapPermanent(player1, i);
        }
        assertThat(state(player1).plottableCardIndices()).containsExactly(0);
        plot(player1, 0);
        assertThat(gd.plottedCardIds).containsExactly(djinn.getId());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Moment.class)
    @DisplayName("Plotting is accepted exactly when it is offered: in one's own main phase while the stack is empty")
    void plotTiming(Moment moment) throws Exception {
        moveTo(moment);
        DjinnOfFoolsFall djinn = new DjinnOfFoolsFall();
        harness.setHand(player1, List.of(djinn));
        harness.addMana(player1, ManaColor.BLUE, 5);
        boolean allowed = moment == Moment.MAIN_PHASE;
        assertThat(state(player1).plottableCardIndices().contains(0)).isEqualTo(allowed);

        plot(player1, 0);

        assertTaken(djinn, allowed);
    }

    @Test
    @DisplayName("A card without plot is refused")
    void onlyPlotCardsArePlotted() throws Exception {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        assertThat(state(player1).plottableCardIndices()).isEmpty();

        plot(player1, 0);

        assertRefused();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Moment.class)
    @DisplayName("The top card of a library is plotted exactly when an entry offers it")
    void libraryPlotTiming(Moment moment) throws Exception {
        harness.addToBattlefield(player1, new FblthpLostOnTheRange());
        moveTo(moment);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears, new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        boolean allowed = moment == Moment.MAIN_PHASE;
        assertThat(libraryPlotOffered(player1)).isEqualTo(allowed);

        plotLibraryTop(player1);

        assertTaken(bears, allowed);
    }

    @Test
    @DisplayName("Without a permission to plot from there, the top card of a library is neither offered nor plotted")
    void libraryPlotNeedsPermission() throws Exception {
        harness.setLibrary(player1, List.of(new DjinnOfFoolsFall()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        assertThat(libraryPlotOffered(player1)).isFalse();

        plotLibraryTop(player1);

        assertRefused();
    }

    @Test
    @DisplayName("Whoever controls another player's turn foretells that player's card, which the player can't")
    void foretellsForTheControlledPlayer() throws Exception {
        controlPlayerTwo();
        BeholdTheMultiverse behold = new BeholdTheMultiverse();
        harness.setHand(player2, List.of(new GrizzlyBears(), behold));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        assertThat(state(player1).playableForetellIndices()).containsExactly(1);
        assertThat(state(player2).playableForetellIndices()).isEmpty();

        foretell(player2, 1);
        assertRefused();
        foretell(player1, 1);

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(behold);
    }

    @Test
    @DisplayName("Whoever controls another player's turn plots that player's card, which the player can't")
    void plotsForTheControlledPlayer() throws Exception {
        controlPlayerTwo();
        DjinnOfFoolsFall djinn = new DjinnOfFoolsFall();
        harness.setHand(player2, List.of(new GrizzlyBears(), djinn));
        harness.addMana(player2, ManaColor.BLUE, 5);
        assertThat(state(player1).plottableCardIndices()).containsExactly(1);
        assertThat(state(player2).plottableCardIndices()).isEmpty();

        plot(player2, 1);
        assertRefused();
        plot(player1, 1);

        assertThat(gd.plottedCardIds).containsExactly(djinn.getId());
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(djinn);
    }

    @Test
    @DisplayName("Whoever controls another player's turn plots the top card of that player's library")
    void plotsTheControlledPlayersLibraryTop() throws Exception {
        harness.addToBattlefield(player2, new FblthpLostOnTheRange());
        controlPlayerTwo();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears, new Forest()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        assertThat(libraryPlotOffered(player1)).isTrue();
        assertThat(libraryPlotOffered(player2)).isFalse();

        plotLibraryTop(player1);

        assertNoError();
        assertThat(gd.plottedCardIds).containsExactly(bears.getId());
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
    }

    private void controlPlayerTwo() {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                player1.getId(), new ControlPlayerEffect(player1.getId(), false), player2.getId(),
                Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN)));
        mainPhaseOf(player2);
    }

    private void moveTo(Moment moment) throws Exception {
        switch (moment) {
            case MAIN_PHASE -> { }
            case SPELL_ON_THE_STACK -> {
                harness.setHand(player1, List.of(new GrizzlyBears()));
                harness.addMana(player1, ManaColor.GREEN, 2);
                begin(player1, BeginCastRequest.fromHand(0));
                assertThat(gd.stack).hasSize(1);
            }
            case UPKEEP -> harness.forceStep(TurnStep.UPKEEP);
            case OPPONENTS_MAIN_PHASE -> {
                mainPhaseOf(player2);
                harness.passPriority(player2);
            }
            case OPPONENTS_PRIORITY -> harness.passPriority(player1);
        }
    }

    private void assertTaken(Card card, boolean allowed) throws Exception {
        if (allowed) {
            assertNoError();
            assertThat(gd.findExiledCard(card.getId())).isNotNull();
        } else {
            assertRefused();
            assertThat(gd.findExiledCard(card.getId())).isNull();
        }
    }

    private void assertRefused() throws Exception {
        verify(connection).sendMessage(isA(ErrorMessage.class));
        assertThat(gd.plottedCardIds).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
    }

    private boolean libraryPlotOffered(Player viewer) {
        return state(viewer).playableLibraryTopCards().stream().anyMatch(CardView::plotFromLibraryTop);
    }

    private GameStateMessage state(Player viewer) {
        return harness.publishedGameState(viewer);
    }

    private void islands(Player player, int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player, new Island());
        }
    }
}
