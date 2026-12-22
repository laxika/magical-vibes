package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.StinkweedImp;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Attunement.class, Plains.class, Forest.class, Island.class, Mountain.class, Swamp.class,
        StinkweedImp.class})
class AttunementTest extends BaseCardTest {

    @Test
    @DisplayName("Can discard cards already in hand and keep the cards drawn")
    void canKeepDrawnCardsAndDiscardOriginalHand() {
        harness.addToBattlefield(player1, new Attunement());
        harness.setHand(player1, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Mountain(), new Swamp()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        for (int i = 0; i < 4; i++) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Attunement", "Forest", "Island", "Mountain");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Plains", "Plains", "Plains", "Plains");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Swamp");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Dredging the first draw finishes the other two draws before discarding four cards")
    void dredgedDrawFinishesBeforeDiscard() {
        harness.addToBattlefield(player1, new Attunement());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new StinkweedImp()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(),
                new Island(), new Mountain()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Attunement", "Stinkweed Imp", "Island", "Mountain");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        for (int i = 0; i < 4; i++) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Forest", "Forest", "Forest", "Forest",
                        "Attunement", "Stinkweed Imp", "Island", "Mountain");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Returns to hand as a cost, then draws three cards and discards four")
    void returnsToHandThenDrawsThreeAndDiscardsFour() {
        harness.addToBattlefield(player1, new Attunement());
        harness.setHand(player1, List.of(new Plains()));
        harness.setLibrary(player1, List.of(
                new Forest(),
                new Island(),
                new Mountain()
        ));

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Attunement");
        harness.assertInHand(player1, "Attunement");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        for (int i = 0; i < 4; i++) {
            harness.handleCardChosen(player1, firstNonAttunementCardIndex());
        }

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Attunement");
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Plains", "Forest", "Island", "Mountain");
    }

    @Test
    @DisplayName("The returned Attunement can be discarded to its own ability")
    void canDiscardReturnedSourceWhenNoOtherCardsAreInHand() {
        harness.addToBattlefield(player1, new Attunement());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new Forest(),
                new Island(),
                new Mountain()
        ));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        for (int i = 0; i < 3; i++) {
            harness.handleCardChosen(player1, firstNonAttunementCardIndex());
        }
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Attunement", "Forest", "Island", "Mountain");
    }

    @Test
    @DisplayName("Returns to its owner's hand while its controller draws three and discards all they have if fewer than four")
    void returnsToOwnerButControllerDrawsAndDiscardsAsManyAsPossible() {
        Attunement attunement = new Attunement();
        attunement.setOwnerId(player2.getId());
        harness.addToBattlefield(player1, attunement);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Plains()));
        harness.setLibrary(player1, List.of(new Forest(), new Island(), new Mountain()));

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Attunement");
        harness.assertInHand(player2, "Attunement");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Island", "Mountain");
        for (int i = 0; i < 3; i++) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Island", "Mountain");
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Plains", "Attunement");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    private int firstNonAttunementCardIndex() {
        List<Card> hand = gd.playerHands.get(player1.getId());
        for (int i = 0; i < hand.size(); i++) {
            if (!hand.get(i).getName().equals("Attunement")) {
                return i;
            }
        }
        throw new AssertionError("Attunement should remain in hand");
    }
}
