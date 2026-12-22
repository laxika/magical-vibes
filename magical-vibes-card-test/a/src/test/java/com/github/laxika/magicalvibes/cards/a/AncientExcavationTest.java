package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.n.Necroplasm;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AncientExcavation.class, Forest.class, GrizzlyBears.class, Island.class, Necroplasm.class})
class AncientExcavationTest extends BaseCardTest {

    @Test
    @DisplayName("Draws based on the starting hand size, then discards that many cards")
    void drawsAndDiscardsBasedOnStartingHandSize() {
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.setHand(player1, List.of(
                new AncientExcavation(), new GrizzlyBears(), new GrizzlyBears()));
        addSpellMana();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);

        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Ancient Excavation");
    }

    @Test
    @DisplayName("Basic landcycling searches for a basic land and discards Ancient Excavation")
    void basicLandcyclingSearchesForBasicLand() {
        harness.setHand(player1, List.of(new AncientExcavation()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ancient Excavation");
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");

        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Counts the cards in hand as it resolves, not as it is cast")
    void countsHandAsItResolves() {
        GrizzlyBears held = new GrizzlyBears();
        Island drawn = new Island();
        harness.setLibrary(player1, List.of(drawn, new Forest(), new Forest()));
        harness.setHand(player1, List.of(new AncientExcavation(), new GrizzlyBears(), new GrizzlyBears()));
        addSpellMana();

        harness.castInstant(player1, 0);
        harness.setHand(player1, List.of(held));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(held, drawn);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(held);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("With no other cards in hand, draws and discards nothing")
    void emptyHandDrawsAndDiscardsNothing() {
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.setHand(player1, List.of(new AncientExcavation()));
        addSpellMana();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Ancient Excavation");
    }

    @Test
    @DisplayName("A draw replaced by dredge doesn't count toward the number of cards discarded")
    void dredgedCardIsNotCountedAsDrawn() {
        GrizzlyBears firstHeld = new GrizzlyBears();
        GrizzlyBears secondHeld = new GrizzlyBears();
        Necroplasm necroplasm = new Necroplasm();
        Island drawn = new Island();
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), drawn));
        harness.setGraveyard(player1, List.of(necroplasm));
        harness.setHand(player1, List.of(new AncientExcavation(), firstHeld, secondHeld));
        addSpellMana();

        harness.castAndResolveInstant(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyInAnyOrder(firstHeld, secondHeld, necroplasm, drawn);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Basic landcycling discards the card as a cost, before the search resolves")
    void basicLandcyclingDiscardsAsCost() {
        harness.setHand(player1, List.of(new AncientExcavation()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);

        harness.assertInGraveyard(player1, "Ancient Excavation");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Basic landcycling may find nothing even with a basic land in the library")
    void basicLandcyclingCanFailToFind() {
        harness.setHand(player1, List.of(new AncientExcavation()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void addSpellMana() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
