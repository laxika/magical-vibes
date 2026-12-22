package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.s.SharedFate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Abundance.class, CounselOfTheSoratami.class, Forest.class, GrizzlyBears.class, Island.class})
class AbundanceTest extends BaseCardTest {

    private void advanceToDraw(Player activePlayer) {
        gd.turnNumber = 2;
        advanceToUpkeep(activePlayer);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Can replace draw step draw with nonland card")
    void replacesDrawStepDrawWithNonland() {
        harness.addToBattlefield(player1, new Abundance());
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card island = new Island();
        harness.setLibrary(player1, List.of(forest, bears, island));

        advanceToDraw(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(bears.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(island.getId(), forest.getId());
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Declining Abundance uses a normal draw")
    void decliningAbundanceDrawsNormally() {
        harness.addToBattlefield(player1, new Abundance());
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(forest, bears));

        advanceToDraw(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(forest.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Choosing land can require bottom reorder for revealed nonlands")
    void choosingLandCanRequireBottomReorder() {
        harness.addToBattlefield(player1, new Abundance());
        Card bears = new GrizzlyBears();
        Card counsel = new CounselOfTheSoratami();
        Card forest = new Forest();
        Card island = new Island();
        harness.setLibrary(player1, List.of(bears, counsel, forest, island));

        advanceToDraw(player1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Land");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(island.getId(), counsel.getId(), bears.getId());
    }

    @Test
    @DisplayName("If no card of the chosen kind is revealed, all revealed cards go to the bottom")
    void putsAllRevealedCardsOnBottomWhenChosenKindIsMissing() {
        harness.addToBattlefield(player1, new Abundance());
        Card bears = new GrizzlyBears();
        Card counsel = new CounselOfTheSoratami();
        harness.setLibrary(player1, List.of(bears, counsel));
        harness.setHand(player1, List.of());

        advanceToDraw(player1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Land");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(counsel.getId(), bears.getId());
    }

    @Test
    @DisplayName("An empty library does not cause a loss when Abundance replaces the draw")
    void emptyLibraryDoesNotLoseAfterReplacement() {
        harness.addToBattlefield(player1, new Abundance());
        harness.setLibrary(player1, List.of());

        advanceToDraw(player1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Land");

        assertThat(gd.status).isNotEqualTo(com.github.laxika.magicalvibes.model.GameStatus.FINISHED);
        assertThat(gd.playersAttemptedDrawFromEmptyLibrary).doesNotContain(player1.getId());
    }

    @Test
    @DisplayName("Each draw from draw-two effect gets its own Abundance choice")
    void drawTwoPromptsPerDraw() {
        harness.addToBattlefield(player1, new Abundance());
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card island = new Island();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setLibrary(player1, List.of(forest, bears, island));
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(bears.getId(), island.getId());
    }

    @Test
    @DisplayName("The second draw waits until the first replacement's revealed cards are ordered on the bottom")
    void secondDrawWaitsForBottomOrderOfFirstReplacement() {
        harness.addToBattlefield(player1, new Abundance());
        Card bears = new GrizzlyBears();
        Card libraryCounsel = new CounselOfTheSoratami();
        Card forest = new Forest();
        Card island = new Island();
        harness.setLibrary(player1, List.of(bears, libraryCounsel, forest, island));
        harness.setHand(player1, List.of(new CounselOfTheSoratami()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Land");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest, libraryCounsel);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears, island);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Declining Abundance with an empty library loses the game for the failed draw")
    void decliningWithEmptyLibraryLosesTheGame() {
        harness.addToBattlefield(player1, new Abundance());
        harness.setLibrary(player1, List.of());

        advanceToDraw(player1);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.status).isEqualTo(com.github.laxika.magicalvibes.model.GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Abundance does not replace an opponent's draw")
    void doesNotReplaceOpponentsDraw() {
        harness.addToBattlefield(player1, new Abundance());
        Card forest = new Forest();
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(forest));

        advanceToDraw(player2);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(forest);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Replacing a draw stops at the first matching card")
    void stopsAtFirstMatchingCard() {
        harness.addToBattlefield(player1, new Abundance());
        Card forest = new Forest();
        Card island = new Island();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(forest, island));

        advanceToDraw(player1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(island);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Declining one Abundance still allows a second copy to replace the draw")
    void canUseSecondCopyAfterDecliningFirst() {
        harness.addToBattlefield(player1, new Abundance());
        harness.addToBattlefield(player1, new Abundance());
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(forest, bears));

        advanceToDraw(player1);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @CardUsed({SharedFate.class})
    @DisplayName("The drawing player can choose Abundance instead of Shared Fate")
    void offersChoiceBeforeSharedFateReplacesDraw() {
        harness.addToBattlefield(player1, new Abundance());
        harness.addToBattlefield(player2, new SharedFate());
        Card forest = new Forest();
        Card island = new Island();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(forest));
        harness.setLibrary(player2, List.of(island));

        advanceToDraw(player1);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(island);
        assertThat(gd.findExiledCard(island.getId())).isNull();
    }

    @Test
    @DisplayName("A face-down Abundance has no text, so it offers no replacement")
    void faceDownAbundanceOffersNothing() {
        harness.addToBattlefieldAndReturn(player1, new Abundance()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears, new Forest()));

        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCard(gd, player1.getId());
            harness.getPlayerInputService().processNextMayAbility(gd);
        });

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
    }
}
