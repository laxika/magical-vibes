package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrystalBarricade;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IntoTheRoil;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelOfFinality.class, CrystalBarricade.class, GrizzlyBears.class, IntoTheRoil.class, Shock.class})
class AngelOfFinalityTest extends BaseCardTest {

    @Test
    @DisplayName("ETB exiles target player's entire graveyard")
    void etbExilesTargetPlayersGraveyard() {
        Card bears = new GrizzlyBears();
        Card shock = new Shock();
        harness.setGraveyard(player2, List.of(bears, shock));

        castAngelOfFinality();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(bears.getId(), shock.getId());
    }

    @Test
    @DisplayName("ETB can target and exile its controller's graveyard")
    void etbCanTargetOwnGraveyard() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));

        castAngelOfFinality();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId)
                .contains(bears.getId());
    }

    @Test
    @DisplayName("ETB can target an empty graveyard and leaves the other graveyard alone")
    void etbCanTargetEmptyGraveyard() {
        Card ownCard = new AngelOfFinality();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of());

        castAngelOfFinality();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ownCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Angel of Finality");
    }

    @Test
    @DisplayName("ETB exiles cards added to the targeted graveyard before resolution")
    void etbUsesGraveyardContentsAtResolution() {
        Card ownCard = new AngelOfFinality();
        Card originalCard = new AngelOfFinality();
        Card laterCard = new AngelOfFinality();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(originalCard));

        castAngelOfFinality();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(originalCard);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        harness.setGraveyard(player2, List.of(originalCard, laterCard));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(originalCard.getId(), laterCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ownCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("ETB still exiles the graveyard if the Angel leaves the battlefield in response")
    void etbResolvesAfterSourceLeavesBattlefield() {
        Card targetedCard = new AngelOfFinality();
        harness.setGraveyard(player2, List.of(targetedCard));

        castAngelOfFinality();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());

        harness.setHand(player1, List.of(new IntoTheRoil()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Angel of Finality"));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Angel of Finality");
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(targetedCard);

        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(targetedCard);
    }

    @Test
    @DisplayName("ETB can't target an opponent with hexproof")
    void etbCannotTargetHexproofOpponent() {
        Card protectedCard = new AngelOfFinality();
        harness.addToBattlefield(player2, new CrystalBarricade());
        harness.setGraveyard(player2, List.of(protectedCard));

        castAngelOfFinality();
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(protectedCard);
    }

    private void castAngelOfFinality() {
        harness.forceActivePlayer(player1);
        harness.castFromHand(player1, new AngelOfFinality(), "{3}{W}");
    }
}
