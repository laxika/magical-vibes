package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SphinxsApproach.class, SerraSphinx.class, GrizzlyBears.class})
class SphinxsApproachTest extends BaseCardTest {

    @Test
    @DisplayName("Exiling this spell and four copies from the graveyard finds a Sphinx and puts it onto the battlefield")
    void payingExilesFiveCopiesAndFindsSphinx() {
        Card sphinx = new SerraSphinx();
        Card otherCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), otherCreature, sphinx));
        harness.setGraveyard(player1, approaches(4));
        castApproach();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(sphinx);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Serra Sphinx")).isNotNull();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .containsOnly("Sphinx's Approach")
                .hasSize(5);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining draws two and leaves this spell and the copies in the graveyard")
    void decliningKeepsCardsInGraveyard() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new SerraSphinx()));
        harness.setGraveyard(player1, approaches(4));
        castApproach();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(findPermanents(player1, "Serra Sphinx")).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsOnly("Sphinx's Approach")
                .hasSize(5);
    }

    @Test
    @DisplayName("With fewer than four copies in the graveyard it only draws two cards")
    void fewerThanFourCopiesOnlyDraws() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new SerraSphinx()));
        harness.setGraveyard(player1, approaches(3));
        castApproach();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(findPermanents(player1, "Serra Sphinx")).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
    }

    @Test
    @CardUsed(Twincast.class)
    @DisplayName("A copy can be exiled along with four cards, and then ceases to exist")
    void copyIsExiledWithFourCards() {
        Card approach = new SphinxsApproach();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new SerraSphinx()));
        harness.setGraveyard(player1, approaches(4));
        harness.setHand(player1, List.of(approach, new Twincast()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castInstant(player1, 0);
        harness.castAndResolveInstant(player1, 0, approach.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Serra Sphinx");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(4).doesNotContain(approach);
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).containsExactly(approach.getId());
    }

    private void castApproach() {
        harness.setHand(player1, List.of(new SphinxsApproach()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
    }

    private static List<Card> approaches(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new SphinxsApproach());
        }
        return cards;
    }
}
