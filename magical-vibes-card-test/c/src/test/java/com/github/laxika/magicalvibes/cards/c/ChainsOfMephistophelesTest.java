package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.Abundance;
import com.github.laxika.magicalvibes.cards.w.WallOfHeat;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ChainsOfMephistopheles.class, WallOfHeat.class, Abundance.class})
class ChainsOfMephistophelesTest extends BaseCardTest {

    @Test
    @DisplayName("The first draw of the drawer's draw step isn't replaced")
    void firstDrawOfDrawStepIsNotReplaced() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(fixture.libraryCard));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        drawCard(player1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(fixture.libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A later draw in the drawer's draw step is replaced")
    void secondDrawOfDrawStepIsReplaced() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        WallOfHeat secondLibraryCard = new WallOfHeat();
        harness.setHand(player1, List.of(fixture.handCard));
        harness.setLibrary(player1, List.of(fixture.libraryCard, secondLibraryCard));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        drawCard(player1);
        drawCard(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(fixture.libraryCard, secondLibraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(fixture.handCard);
    }

    @Test
    @DisplayName("A draw outside the draw step is replaced by a discard, then a draw")
    void extraDrawPromptsForDiscardAndThenDraws() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        harness.setHand(player1, List.of(fixture.handCard));
        harness.setLibrary(player1, List.of(fixture.libraryCard));

        drawOutsideDrawStep(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(fixture.libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(fixture.handCard);
    }

    @Test
    @DisplayName("With an empty hand the player mills a card and draws nothing")
    void emptyHandMillsInsteadOfDrawing() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(fixture.libraryCard));

        drawOutsideDrawStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(fixture.libraryCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Each card of a multi-card draw is replaced on its own, in order")
    void everyCardInAMultiCardDrawIsReplaced() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        WallOfHeat secondHandCard = new WallOfHeat();
        WallOfHeat secondLibraryCard = new WallOfHeat();
        harness.setHand(player1, List.of(fixture.handCard, secondHandCard));
        harness.setLibrary(player1, List.of(fixture.libraryCard, secondLibraryCard));

        drawCardsOutsideDrawStep(player1, 2);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(fixture.libraryCard, secondLibraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(fixture.handCard, secondHandCard);
    }

    @Test
    @DisplayName("Replaces an opponent's draws too")
    void replacesDrawsByOpponents() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        harness.setHand(player2, List.of(fixture.handCard));
        harness.setLibrary(player2, List.of(fixture.libraryCard));

        drawOutsideDrawStep(player2);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(fixture.libraryCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(fixture.handCard);
    }

    @Test
    @DisplayName("A second copy replaces the draw the first one makes, so the player discards twice")
    void multipleChainsApplySequentially() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        WallOfHeat secondHandCard = new WallOfHeat();
        harness.setHand(player1, List.of(fixture.handCard, secondHandCard));
        harness.setLibrary(player1, List.of(fixture.libraryCard));

        drawOutsideDrawStep(player1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(fixture.libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactly(fixture.handCard, secondHandCard);
    }

    @Test
    @DisplayName("With one card in hand two copies make the player discard it, then mill instead of drawing")
    void multipleChainsWithOnlyOneCardInHandDiscardThenMillOnce() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        WallOfHeat remainingLibraryCard = new WallOfHeat();
        harness.setHand(player1, List.of(fixture.handCard));
        harness.setLibrary(player1, List.of(fixture.libraryCard, remainingLibraryCard));

        drawOutsideDrawStep(player1);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactly(fixture.handCard, fixture.libraryCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remainingLibraryCard);
    }

    @Test
    @DisplayName("An opponent's draw during another player's draw step is replaced")
    void opponentDrawingDuringAnotherPlayersDrawStepMustDiscard() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        CardFixture fixture = new CardFixture();
        harness.setHand(player2, List.of(fixture.handCard));
        harness.setLibrary(player2, List.of(fixture.libraryCard));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);

        drawCard(player2);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(fixture.libraryCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(fixture.handCard);
    }

    @Test
    @DisplayName("The drawing player can apply Abundance before it with an empty hand")
    void playerCanChooseAbundanceBeforeChainsWithAnEmptyHand() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        harness.addToBattlefield(player1, new Abundance());
        WallOfHeat libraryCard = new WallOfHeat();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(libraryCard));

        drawOutsideDrawStep(player1);

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        harness.passBothPriorities();
        // Both replace the draw, so the drawing player chooses which applies first (CR 616.1).
        harness.handleListChoice(player1, "Abundance");
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A first draw another replacement replaced doesn't use up the draw-step exemption")
    void replacedFirstDrawDoesNotConsumeDrawStepExemption() {
        harness.addToBattlefield(player1, new ChainsOfMephistopheles());
        harness.addToBattlefield(player1, new Abundance());
        CardFixture fixture = new CardFixture();
        WallOfHeat secondLibraryCard = new WallOfHeat();
        harness.setHand(player1, List.of(fixture.handCard));
        harness.setLibrary(player1, List.of(fixture.libraryCard, secondLibraryCard));
        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.withAutoStop(TurnStep.DRAW, () -> harness.handleListChoice(player1, "Nonland"));

        assertThat(gd.currentStep).isEqualTo(TurnStep.DRAW);
        drawCard(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(fixture.handCard, fixture.libraryCard, secondLibraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    private void drawOutsideDrawStep(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        drawCard(player);
    }

    private void drawCardsOutsideDrawStep(Player player, int count) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player.getId(), count));
    }

    private void drawCard(Player player) {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player.getId()));
    }

    private static final class CardFixture {
        private final WallOfHeat handCard = new WallOfHeat();
        private final WallOfHeat libraryCard = new WallOfHeat();
    }
}
