package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.Concentrate;
import com.github.laxika.magicalvibes.cards.r.RottingGiant;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SkeletalScrying.class, RottingGiant.class, Concentrate.class})
class SkeletalScryingTest extends BaseCardTest {

    private void cast(int xValue, List<Integer> exileIndices) {
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(xValue)
                .pay(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, exileIndices)).build());
    }

    @Test
    @DisplayName("Exiling two cards draws two cards and causes two life loss")
    void exilesTwoDrawsTwoAndLosesTwoLife() {
        harness.setGraveyard(player1, List.of(new RottingGiant(), new Concentrate()));
        harness.setHand(player1, List.of(new SkeletalScrying()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.setLife(player1, 20);
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        cast(2, List.of(0, 1));

        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getXValue()).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);

        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 2);
    }

    @Test
    @DisplayName("X=0 exiles no cards, draws no cards, and causes no life loss")
    void zeroDoesNothing() {
        harness.setHand(player1, List.of(new SkeletalScrying()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.setLife(player1, 20);
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        cast(0, List.of());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The number of cards exiled must match the announced X")
    void exileCountMustMatchAnnouncedX() {
        harness.setGraveyard(player1, List.of(new RottingGiant()));
        harness.setHand(player1, List.of(new SkeletalScrying()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> cast(2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The same graveyard card cannot be exiled twice to pay the cost")
    void duplicateGraveyardCardSelectionIsRejected() {
        harness.setGraveyard(player1, List.of(new Concentrate()));
        harness.setHand(player1, List.of(new SkeletalScrying()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> cast(2, List.of(0, 0)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
    }
    @Test
    @DisplayName("Only selected cards are exiled, and neither player loses life before resolution")
    void exilesOnlySelectedCardsAsCastingCost() {
        RottingGiant first = new RottingGiant();
        Concentrate retained = new Concentrate();
        RottingGiant last = new RottingGiant();
        Concentrate opponentCard = new Concentrate();
        harness.setGraveyard(player1, List.of(first, retained, last));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new SkeletalScrying()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        cast(2, List.of(0, 2));

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(retained);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, last);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCard);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Skeletal Scrying");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, last);
    }

    @Test
    @DisplayName("X can exceed current life because losing life is not a casting cost")
    void canCastWithLessLifeThanX() {
        harness.setGraveyard(player1, List.of(new RottingGiant(), new Concentrate()));
        harness.setHand(player1, List.of(new SkeletalScrying()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.setLife(player1, 1);

        cast(2, List.of(0, 1));

        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player1, 1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertLife(player1, -1);
        assertThat(gd.status).isEqualTo(com.github.laxika.magicalvibes.model.GameStatus.FINISHED);
    }
}
