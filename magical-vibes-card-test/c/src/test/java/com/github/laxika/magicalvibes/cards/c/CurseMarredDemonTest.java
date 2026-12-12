package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WindsOfChange;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CurseMarredDemon.class, GrizzlyBears.class, WindsOfChange.class})
class CurseMarredDemonTest extends BaseCardTest {

    @Test
    @DisplayName("Enters, tutors any card to hand, then discards the only card in hand at random")
    void tutorsThenDiscardsAtRandom() {
        Card chosen = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new WindsOfChange(), chosen));
        harness.castFromHand(player1, new CurseMarredDemon(), "{2}{R}{R}");
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB -> library search

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).hasSize(2);
        harness.handleCardChosen(player1, search.params().cards().indexOf(chosen));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Curse-Marred Demon");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Discards exactly one card at random without a choice when the hand has several cards")
    void discardsExactlyOneFromLargerHand() {
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.castFromHand(player1, new CurseMarredDemon(), "{2}{R}{R}");
        harness.setHand(player1, List.of(new WindsOfChange()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }
}
