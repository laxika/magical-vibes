package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.a.AkkiUnderling;
import com.github.laxika.magicalvibes.cards.a.ArabaMothrider;
import com.github.laxika.magicalvibes.cards.c.CloudhoofKirin;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ExtrapolateTheImpossible.class, ArabaMothrider.class, AkkiUnderling.class, CloudhoofKirin.class})
class ExtrapolateTheImpossibleTest extends BaseCardTest {

    @Test
    @DisplayName("Reveals two cards from outside the game; the opponent's choice goes to hand, the other stays out")
    void opponentChoosesOneOfTwoRevealedCards() {
        Card first = new ArabaMothrider();
        Card second = new AkkiUnderling();
        Card third = new CloudhoofKirin();
        sideboard(first, second, third);
        castAndAccept();

        PendingInteraction.MultiGraveyardChoice reveal = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(reveal.playerId()).isEqualTo(player1.getId());
        assertThat(reveal.minCount()).isEqualTo(2);
        assertThat(reveal.maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), third.getId()));

        PendingInteraction.MultiGraveyardChoice pick = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(pick.playerId()).isEqualTo(player2.getId());
        assertThat(pick.validCardIds()).containsExactlyInAnyOrder(first.getId(), third.getId());
        harness.handleMultipleCardsChosen(player2, List.of(third.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(third);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Two cards with the same name can't be revealed together: the answer is asked again")
    void sameNamedPairIsAskedAgain() {
        Card mothrider = new ArabaMothrider();
        Card otherMothrider = new ArabaMothrider();
        Card underling = new AkkiUnderling();
        sideboard(mothrider, otherMothrider, underling);
        castAndAccept();

        harness.handleMultipleCardsChosen(player1, List.of(mothrider.getId(), otherMothrider.getId()));

        PendingInteraction.MultiGraveyardChoice again = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(again.playerId()).isEqualTo(player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(mothrider.getId(), underling.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(mothrider.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mothrider);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(otherMothrider, underling);
    }

    @Test
    @DisplayName("With exactly two differently named cards outside the game, both are revealed unasked")
    void exactlyTwoNamesAreRevealedUnasked() {
        Card first = new ArabaMothrider();
        Card second = new AkkiUnderling();
        sideboard(first, second);
        castAndAccept();

        PendingInteraction.MultiGraveyardChoice pick = gd.interaction
                .activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(pick.playerId()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(first.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(second);
    }

    @Test
    @DisplayName("Fewer than two different names outside the game reveals nothing and puts nothing into hand")
    void fewerThanTwoNamesDoesNothing() {
        Card mothrider = new ArabaMothrider();
        Card otherMothrider = new ArabaMothrider();
        sideboard(mothrider, otherMothrider);
        castAndAccept();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(mothrider, otherMothrider);
    }

    @Test
    @DisplayName("Declining to reveal leaves every card outside the game")
    void decliningRevealsNothing() {
        Card first = new ArabaMothrider();
        Card second = new AkkiUnderling();
        sideboard(first, second);
        harness.castFromHand(player1, new ExtrapolateTheImpossible(), "{1}{B}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(first, second);
    }

    private void sideboard(Card... cards) {
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(cards)));
    }

    private void castAndAccept() {
        harness.castFromHand(player1, new ExtrapolateTheImpossible(), "{1}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
    }
}
