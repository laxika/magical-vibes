package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.t.TangledFlorahedron;
import com.github.laxika.magicalvibes.cards.t.TangledVale;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AbundantHarvest.class, Forest.class, GrizzlyBears.class, Mountain.class})
class AbundantHarvestTest extends BaseCardTest {

    @Test
    @DisplayName("Choosing land puts the first land into hand and the nonland above it on the bottom")
    void choosesLandAndPutsFirstLandIntoHand() {
        Card nonland = new GrizzlyBears();
        Card land = new Forest();
        Card untouched = new Mountain();
        castWithLibrary(nonland, land, untouched);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).contains(land);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(nonland, untouched);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(nonland, untouched);
    }

    @Test
    @DisplayName("Choosing nonland puts the first nonland card into hand and the land above it on the bottom")
    void choosesNonlandAndPutsFirstNonlandIntoHand() {
        Card land = new Forest();
        Card nonland = new GrizzlyBears();
        Card untouched = new Mountain();
        castWithLibrary(land, nonland, untouched);

        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).contains(nonland);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(land, untouched);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched, land);
    }

    @Test
    @DisplayName("Choosing nonland with only lands in the library puts every card back and none into hand")
    void putsEntireLibraryOnBottomWhenChosenKindIsMissing() {
        Card firstLand = new Forest();
        Card secondLand = new Mountain();
        castWithLibrary(firstLand, secondLand);

        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(firstLand, secondLand);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(firstLand, secondLand);
    }

    @Test
    @DisplayName("With an empty library the choice is still made and nothing is put into hand")
    void emptyLibraryStillAllowsChoiceAndAddsNothingToHand() {
        castWithLibrary();

        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("When the top card is of the chosen kind the rest of the library keeps its order")
    void matchingTopCardLeavesRemainingLibraryInOrder() {
        Card land = new Forest();
        Card next = new GrizzlyBears();
        Card last = new Mountain();
        castWithLibrary(land, next, last);

        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(next, last);
    }

    @Test
    @DisplayName("Several revealed cards go below the unrevealed cards, which keep their order")
    void multipleRevealedCardsGoBelowUnrevealedCards() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card land = new Forest();
        Card next = new Mountain();
        Card last = new Forest();
        castWithLibrary(first, second, land, next, last);

        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerDecks.get(player1.getId()).subList(0, 2)).containsExactly(next, last);
        assertThat(gd.playerDecks.get(player1.getId()).subList(2, 4))
                .containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Choosing land with no land in the library puts every card back and none into hand")
    void putsEntireNonlandLibraryBackWhenLandIsMissing() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        castWithLibrary(first, second);

        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Land or nonland is chosen as the spell resolves, before any card is revealed")
    void choiceIsMadeOnResolutionBeforeRevealing() {
        Card nonland = new GrizzlyBears();
        Card land = new Forest();
        harness.setHand(player1, List.of(new AbundantHarvest()));
        harness.setLibrary(player1, List.of(nonland, land));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonland, land);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Abundant Harvest");
    }

    @Test
    @CardUsed({TangledFlorahedron.class, TangledVale.class})
    @DisplayName("A modal double-faced card with a land back face is not a land card when revealed")
    void modalDoubleFacedCardWithLandBackIsNonland() {
        Card creatureWithLandBack = new TangledFlorahedron();
        Card land = new Forest();
        castWithLibrary(creatureWithLandBack, land);

        harness.handleListChoice(player1, "Land");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creatureWithLandBack);
    }

    @Test
    @CardUsed(DryadArbor.class)
    @DisplayName("A land creature card is passed over when nonland is chosen")
    void landCreatureIsNotNonland() {
        Card landCreature = new DryadArbor();
        Card nonland = new GrizzlyBears();
        castWithLibrary(landCreature, nonland);

        harness.handleListChoice(player1, "Nonland");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(nonland);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(landCreature);
    }

    private void castWithLibrary(Card... library) {
        harness.setHand(player1, List.of(new AbundantHarvest()));
        harness.setLibrary(player1, List.of(library));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
    }
}
