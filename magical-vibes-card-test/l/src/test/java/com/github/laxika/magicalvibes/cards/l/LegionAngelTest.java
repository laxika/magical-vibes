package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.c.CliffhavenSellSword;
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

@CardUsed({LegionAngel.class, CliffhavenSellSword.class})
class LegionAngelTest extends BaseCardTest {

    @Test
    @DisplayName("Offers a Legion Angel from outside the game and puts it into hand")
    void offersLegionAngelFromOutsideTheGame() {
        Card chosen = new LegionAngel();
        Card nonmatching = new CliffhavenSellSword();
        setSideboard(chosen, nonmatching);

        castLegionAngel();

        PendingInteraction.MultiGraveyardChoice choice = pendingChoice();
        assertThat(choice.cards()).containsExactly(chosen);

        choose(chosen);
        assertThat(gameLogContains("reveals ")).isTrue();

        assertThat(gd.playerHands.get(player1.getId())).contains(chosen);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(nonmatching);
    }

    @Test
    @DisplayName("May decline to take a Legion Angel")
    void mayDeclineToTakeLegionAngel() {
        Card available = new LegionAngel();
        setSideboard(available);

        castLegionAngel();
        choose(null);

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(available);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(available);
    }

    @Test
    @DisplayName("Does not prompt when no Legion Angel is outside the game")
    void noMatchingCardNoPrompt() {
        Card nonmatching = new CliffhavenSellSword();
        setSideboard(nonmatching);

        castLegionAngel();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(nonmatching);
    }

    @Test
    @DisplayName("Takes only the selected Legion Angel when several are available")
    void takesOnlyOneOfMultipleMatchingCards() {
        Card first = new LegionAngel();
        Card second = new LegionAngel();
        setSideboard(first, second);

        castLegionAngel();

        assertThat(pendingChoice().cards()).containsExactly(first, second);
        choose(second);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(second);
        assertThat(gd.playerSideboards.get(player1.getId())).containsExactly(first);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Cannot take a Legion Angel from an opponent's sideboard")
    void cannotTakeOpponentsCard() {
        Card opponentsCard = new LegionAngel();
        setSideboard();
        gd.playerSideboards.put(player2.getId(), new ArrayList<>(List.of(opponentsCard)));

        castLegionAngel();

        assertThat(pendingChoice()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerSideboards.get(player2.getId())).containsExactly(opponentsCard);
    }

    @Test
    @DisplayName("An exiled Legion Angel is not outside the game")
    void cannotTakeExiledCard() {
        Card exiled = new LegionAngel();
        harness.setExile(player1, List.of(exiled));
        setSideboard();

        castLegionAngel();

        assertThat(pendingChoice()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(exiled);
    }
    private void castLegionAngel() {
        harness.setHand(player1, List.of(new LegionAngel()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    private void setSideboard(Card... cards) {
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(cards)));
    }

    private PendingInteraction.MultiGraveyardChoice pendingChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    private void choose(Card card) {
        harness.handleMultipleCardsChosen(player1, card == null ? List.of() : List.of(card.getId()));
    }
}
