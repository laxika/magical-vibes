package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.c.CloudSprite;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EnslavedHorror.class, CloudSprite.class, Island.class})
class EnslavedHorrorTest extends BaseCardTest {

    @Test
    @DisplayName("Each other player may return a creature card from their graveyard under their own control")
    void eachOtherPlayerMayReturnCreatureFromTheirGraveyard() {
        Card creature = new CloudSprite();
        harness.setGraveyard(player1, List.of(new CloudSprite()));
        harness.setGraveyard(player2, List.of(creature, new Island()));
        castEnslavedHorror();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();
        chooseOfferedCards(player2, 0);

        Permanent returned = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(creature.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(returned.getCard()).isSameAs(creature);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(
                permanent -> permanent.getCard().getId().equals(creature.getId()));
        harness.assertInGraveyard(player1, "Cloud Sprite");
        harness.assertInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("A player returns at most one creature card")
    void returnsAtMostOneCreature() {
        Card first = new CloudSprite();
        Card second = new CloudSprite();
        harness.setGraveyard(player2, List.of(first, second));
        castEnslavedHorror();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();
        chooseOfferedCards(player2, 1);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(Permanent::getCard)
                .containsExactly(second);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first);
    }

    @Test
    @DisplayName("A player who chooses no card leaves their creature cards in the graveyard")
    void decliningLeavesOpponentCreatureInGraveyard() {
        Card creature = new CloudSprite();
        harness.setGraveyard(player2, List.of(creature));
        castEnslavedHorror();

        chooseOfferedCards(player2);

        harness.assertInGraveyard(player2, "Cloud Sprite");
        harness.assertNotOnBattlefield(player2, "Cloud Sprite");
    }

    @Test
    @DisplayName("Neither the controller's cards nor noncreature cards are offered")
    void doesNotOfferControllerOrNoncreatureCards() {
        harness.setGraveyard(player1, List.of(new CloudSprite()));
        harness.setGraveyard(player2, List.of(new Island()));
        castEnslavedHorror();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNull();
        harness.assertInGraveyard(player1, "Cloud Sprite");
        harness.assertInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("Nothing is asked when no other player has a creature card in their graveyard")
    void emptyOpponentGraveyardDoesNotRequireAChoice() {
        harness.setGraveyard(player1, List.of(new CloudSprite()));
        harness.setGraveyard(player2, List.of());

        castEnslavedHorror();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertOnBattlefield(player1, "Enslaved Horror");
        harness.assertInGraveyard(player1, "Cloud Sprite");
    }

    @Test
    @DisplayName("A returned Enslaved Horror triggers for its new controller and offers the other player a return")
    void returnedHorrorTriggersForItsControllerOtherPlayer() {
        harness.setGraveyard(player1, List.of(new CloudSprite()));
        harness.setGraveyard(player2, List.of(new EnslavedHorror()));
        castEnslavedHorror();

        chooseOfferedCards(player2, 0);
        harness.assertOnBattlefield(player2, "Enslaved Horror");
        harness.assertNotInGraveyard(player2, "Enslaved Horror");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();
        chooseOfferedCards(player1, 0);

        harness.assertOnBattlefield(player1, "Cloud Sprite");
        harness.assertNotInGraveyard(player1, "Cloud Sprite");
        harness.assertNotOnBattlefield(player2, "Cloud Sprite");
    }

    private void castEnslavedHorror() {
        harness.setHand(player1, List.of(new EnslavedHorror()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
