package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlaniasPathmaker.class, Shock.class, Mountain.class})
class AlaniasPathmakerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering exiles the top card and lets its controller play it until the end of their next turn")
    void entersAndGrantsPlayPermissionUntilEndOfNextTurn() {
        Card topCard = new Shock();
        castPathmaker(topCard);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());
        assertThat(ExilePlayPermissions.durationPlayers(gd, Duration.UNTIL_END_OF_YOUR_NEXT_TURN))
                .containsEntry(topCard.getId(), player1.getId());
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(topCard);
    }

    @Test
    @DisplayName("The exiled card can be cast for its normal cost")
    void mayPlayTheExiledCardForItsNormalCost() {
        Card topCard = new Shock();
        castPathmaker(topCard);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, topCard.getId(), player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Only the top card of the library is exiled")
    void exilesOnlyTheTopCard() {
        Card topCard = new Mountain();
        Card secondCard = new Mountain();
        castPathmaker(topCard, secondCard);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondCard);
    }

    @Test
    @DisplayName("With an empty library the creature enters and nothing is exiled")
    void emptyLibraryDoesNotPreventEntering() {
        castPathmaker();

        harness.assertOnBattlefield(player1, "Alania's Pathmaker");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An exiled land can be played as the turn's land play")
    void mayPlayAnExiledLand() {
        Card topCard = new Mountain();
        castPathmaker(topCard);

        harness.castFromExile(player1, topCard.getId());

        harness.assertOnBattlefield(player1, "Mountain");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(topCard);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("An exiled land can't be played after the turn's land play was used")
    void exiledLandStillUsesTheNormalLandPlayLimit() {
        Card topCard = new Mountain();
        castPathmaker(topCard);
        harness.setHand(player1, List.of(new Mountain()));
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("An exiled land can't be played during an opponent's turn")
    void cannotPlayExiledLandDuringOpponentsTurn() {
        Card topCard = new Mountain();
        castPathmaker(topCard, new Mountain());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Mountain(), new Mountain()));
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
    }

    @Test
    @DisplayName("An exiled land can't be played during the end step")
    void cannotPlayExiledLandDuringEndStep() {
        Card topCard = new Mountain();
        castPathmaker(topCard);
        harness.passUntil(player1, TurnStep.END_STEP);

        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
    }

    @Test
    @DisplayName("The exiled card can't be cast without paying its mana cost")
    void cannotCastWithoutPayingMana() {
        Card topCard = new Shock();
        castPathmaker(topCard);

        assertThatThrownBy(() -> harness.castFromExile(player1, topCard.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The exiled card can still be cast during the end step of its controller's next turn")
    void canCastTheExiledCardDuringNextTurnsEndStep() {
        Card topCard = new Shock();
        castPathmaker(topCard, new Mountain(), new Mountain());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Mountain(), new Mountain()));
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        passToEndStepOfPlayer1sNextTurn();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, topCard.getId(), player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(topCard);
    }

    @Test
    @DisplayName("The permission ends after its controller's next turn and the card stays exiled")
    void permissionLastsThroughNextTurnAndThenExpiresLeavingCardExiled() {
        Card topCard = new Shock();
        castPathmaker(topCard, new Mountain(), new Mountain(), new Mountain());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Mountain(), new Mountain(), new Mountain()));

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());
        passToEndStepOfPlayer1sNextTurn();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertPermissionExpired(topCard);
    }

    @Test
    @DisplayName("Entering during an opponent's turn, the permission lasts only through its controller's following turn")
    void enteringOnOpponentsTurnLastsThroughControllersFollowingTurn() {
        Card topCard = new Shock();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(topCard, new Mountain(), new Mountain(), new Mountain()));
        harness.setLibrary(player2, List.of(new Mountain(), new Mountain(), new Mountain()));
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        harness.enterBattlefieldAndReturn(player1, new AlaniasPathmaker());
        resolveAllTriggers();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(topCard);

        passToEndStepOfPlayer1sNextTurn();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertPermissionExpired(topCard);
    }

    @Test
    @DisplayName("The top card is still exiled and playable when the creature dies in response to its ability")
    void stillExilesAndGrantsPermissionWhenPathmakerDiesInResponse() {
        Card topCard = new Mountain();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new AlaniasPathmaker()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Alania's Pathmaker"));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Alania's Pathmaker");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(topCard);
        harness.castFromExile(player1, topCard.getId());
        harness.assertOnBattlefield(player1, "Mountain");
    }

    private void passToEndStepOfPlayer1sNextTurn() {
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gd.interaction.clearAwaitingInput();
        harness.passUntil(player1, TurnStep.END_STEP);
    }

    private void assertPermissionExpired(Card exiledCard) {
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(exiledCard.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(exiledCard);
        harness.addMana(player1, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, exiledCard.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castPathmaker(Card... topCards) {
        harness.setLibrary(player1, List.of(topCards));
        harness.setHand(player1, List.of(new AlaniasPathmaker()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }
}
