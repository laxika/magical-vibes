package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Bamboozle.class, Forest.class, Island.class, Mountain.class, Plains.class})
class BamboozleTest extends BaseCardTest {

    @Test
    @DisplayName("Puts two chosen revealed cards into the target player's graveyard and reorders the rest on top")
    void putsTwoChosenCardsIntoGraveyardAndReordersTheRest() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        Card first = new Island();
        Card second = new Forest();
        Card third = new Mountain();
        Card fourth = new Plains();
        harness.setLibrary(player2, List.of(first, second, third, fourth));

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        PendingInteraction.LibrarySearch firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.params().playerId()).isEqualTo(player1.getId());
        assertThat(firstChoice.params().targetPlayerId()).isEqualTo(player2.getId());
        assertThat(firstChoice.params().cards()).containsExactly(first, second, third, fourth);
        assertThat(firstChoice.params().reveals()).isTrue();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(log -> log.contains("reveals") && log.contains(first.getName())
                        && log.contains(second.getName()) && log.contains(third.getName())
                        && log.contains(fourth.getName()));
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(fourth, third);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can target any player")
    void canTargetController() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.setLibrary(player1, List.of(new Island(), new Forest(), new Mountain(), new Plains()));

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
    }

    @Test
    @DisplayName("Targeting yourself mills two of your top four cards and leaves deeper cards in place")
    void targetingYourselfAffectsOnlyYourTopFourCards() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        Card first = new Island();
        Card second = new Forest();
        Card third = new Mountain();
        Card fourth = new Plains();
        Card fifth = new Island();
        Card sixth = new Forest();
        Card opponentCard = new Mountain();
        harness.setLibrary(player1, List.of(first, second, third, fourth, fifth, sixth));
        harness.setLibrary(player2, List.of(opponentCard));

        harness.castAndResolveSorcery(player1, 0, player1.getId());
        harness.handleCardChosen(player1, 3);
        harness.handleCardChosen(player1, 1);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(second, fourth)
                .doesNotContain(first, third, fifth, sixth);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third, first, fifth, sixth);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Only the caster chooses, and neither of the two choices can be declined")
    void casterMustChooseBothCards() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        Card first = new Island();
        Card second = new Forest();
        harness.setLibrary(player2, List.of(first, second, new Mountain(), new Plains()));

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThatThrownBy(() -> harness.handleCardChosen(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class);
        harness.handleCardChosen(player1, 0);
        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Handles a target library with fewer than four cards")
    void handlesShortTargetLibrary() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        Card first = new Island();
        Card second = new Forest();
        Card third = new Mountain();
        harness.setLibrary(player2, List.of(first, second, third));

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        PendingInteraction.LibrarySearch firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.params().cards()).containsExactly(first, second, third);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, third);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Puts the only revealed card into the graveyard when the library has one card")
    void handlesSingleCardLibrary() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        Card onlyCard = new Island();
        harness.setLibrary(player2, List.of(onlyCard));

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.LibrarySearch) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(onlyCard);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does nothing when the target library is empty")
    void emptyTargetLibraryDoesNothing() {
        harness.setHand(player1, List.of(new Bamboozle()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.setLibrary(player2, List.of());

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
