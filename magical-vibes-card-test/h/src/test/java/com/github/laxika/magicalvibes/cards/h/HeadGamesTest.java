package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MindlockOrb;
import com.github.laxika.magicalvibes.cards.p.Peek;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HeadGames.class, GrizzlyBears.class, Peek.class, Plains.class, Swamp.class,
        PsychogenicProbe.class, MindlockOrb.class, AvenMindcensor.class})
class HeadGamesTest extends BaseCardTest {

    @Test
    @DisplayName("Casting puts it on the stack targeting a player")
    void castingPutsItOnStack() {
        harness.setHand(player1, List.of(new HeadGames()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.setHand(player1, List.of(new HeadGames()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Cannot target the caster because Head Games targets an opponent")
    void cannotTargetCaster() {
        harness.setHand(player1, List.of(new HeadGames()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Resolving puts opponent's hand on top of library and starts library search")
    void resolvingMovesHandAndStartsSearch() {
        Card handCard1 = new GrizzlyBears();
        Card handCard2 = new Peek();
        harness.setHand(player2, new ArrayList<>(List.of(handCard1, handCard2)));
        setupOpponentLibrary();

        resolveHeadGames();

        // Opponent's hand should be empty (cards moved to library)
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();

        // Library search state should be set up for caster
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().targetPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().remainingCount()).isEqualTo(2);

        // Search cards should contain the full library (including former hand cards)
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(4); // 2 library + 2 from hand
    }

    @Test
    @DisplayName("Caster picks cards from opponent's library into opponent's hand")
    void casterPicksCardsIntoOpponentHand() {
        Card handCard1 = new GrizzlyBears();
        Card handCard2 = new Peek();
        harness.setHand(player2, new ArrayList<>(List.of(handCard1, handCard2)));
        setupOpponentLibrary();

        resolveHeadGames();

        int deckSizeBefore = gd.playerDecks.get(player2.getId()).size();

        // First pick
        harness.handleCardChosen(player1, 0);

        // Should still be in library search mode (1 remaining)
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().remainingCount()).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().targetPlayerId()).isEqualTo(player2.getId());

        harness.handleCardChosen(player1, 0);

        // Both cards go from the library to the opponent's hand once the search is over
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(deckSizeBefore - 2);
    }

    @Test
    @DisplayName("After all picks are done, library is shuffled and state is cleared")
    void allPicksDoneShufflesAndClears() {
        Card handCard1 = new GrizzlyBears();
        Card handCard2 = new Peek();
        harness.setHand(player2, new ArrayList<>(List.of(handCard1, handCard2)));
        setupOpponentLibrary();

        resolveHeadGames();

        // Pick card 1
        harness.handleCardChosen(player1, 0);

        // Pick card 2 (last pick)
        harness.handleCardChosen(player1, 0);

        // State should be fully cleared
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        // Opponent's hand should have exactly 2 cards
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);

        // Opponent's library should have lost 2 cards (4 - 2 = 2)
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Caster can choose specific cards from opponent's library")
    void casterChoosesSpecificCards() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));

        // Set up opponent's library with known cards
        Card swamp = new Swamp();
        Card plains = new Plains();
        harness.setLibrary(player2, List.of(swamp, plains));

        resolveHeadGames();

        // Library now has 3 cards (1 from hand + 2 original)
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().remainingCount()).isEqualTo(1);

        // Find the Swamp in search cards
        int swampIndex = -1;
        for (int i = 0; i < gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().size(); i++) {
            if (gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().get(i) == swamp) {
                swampIndex = i;
                break;
            }
        }
        assertThat(swampIndex).isGreaterThanOrEqualTo(0);

        harness.handleCardChosen(player1, swampIndex);

        // Opponent's hand should have the Swamp
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId).containsExactly(swamp.getId());
    }

    @Test
    @DisplayName("Resolving against empty hand shuffles library and does nothing else")
    void emptyHandShufflesAndDoesNothing() {
        harness.setHand(player2, List.of());
        setupOpponentLibrary();

        resolveHeadGames();

        // No library search should be initiated
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        // Opponent's hand is still empty
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();

        // The search for zero cards still happens, and the library is shuffled
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(log -> log.contains("library for no cards"))
                .anyMatch(log -> log.contains("shuffles their library."));
    }

    @Test
    @CardUsed(PsychogenicProbe.class)
    @DisplayName("Empty-hand shuffle triggers abilities that watch an opponent's library shuffle")
    void emptyHandShuffleTriggersOpponentShuffleAbility() {
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.setHand(player2, List.of());
        setupOpponentLibrary();
        harness.setLife(player2, 20);

        resolveHeadGames();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @CardUsed({PsychogenicProbe.class, MindlockOrb.class})
    @DisplayName("Search prevention still triggers abilities that watch the opponent's library shuffle")
    void preventedSearchShuffleTriggersOpponentShuffleAbility() {
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.addToBattlefield(player2, new MindlockOrb());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        setupOpponentLibrary();
        harness.setLife(player2, 20);

        resolveHeadGames();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Resolving with a single card in hand requires one pick and finishes")
    void singleCardHandSinglePick() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        // Should be in library search with 1 remaining
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().remainingCount()).isEqualTo(1);

        // Pick a card — this is the only pick, so state should be cleared
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Wrong player cannot choose from library")
    void wrongPlayerCannotChoose() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        assertThatThrownBy(() -> harness.handleCardChosen(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not your turn to choose");
    }

    @Test
    @DisplayName("Invalid card index is rejected")
    void invalidCardIndexRejected() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        assertThatThrownBy(() -> harness.handleCardChosen(player1, 999))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid card index");
    }

    @Test
    @DisplayName("Cannot fail to find (unrestricted search)")
    void cannotFailToFind() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind()).isFalse();

        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot fail to find");
    }

    @Test
    @DisplayName("Head Games goes to caster's graveyard after fully resolving")
    void goesToGraveyardAfterResolving() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Head Games");
    }

    @Test
    @DisplayName("Chosen cards go to opponent's hand, not caster's hand")
    void cardsGoToOpponentHandNotCasterHand() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        harness.setHand(player1, new ArrayList<>(List.of(new HeadGames())));
        setupOpponentLibrary();

        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        // Caster's hand should be empty (Head Games was cast from it)
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleCardChosen(player1, 0);

        // Caster's hand should still be empty
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        // Opponent's hand should have the card
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Hand-to-library step is logged")
    void handToLibraryIsLogged() {
        Card handCard1 = new GrizzlyBears();
        Card handCard2 = new Peek();
        harness.setHand(player2, new ArrayList<>(List.of(handCard1, handCard2)));
        setupOpponentLibrary();

        resolveHeadGames();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(log -> log.contains("puts 2 card(s) on top of their library"));
    }

    @Test
    @DisplayName("Library search is logged")
    void librarySearchIsLogged() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("searches") && log.contains("library"));
    }

    @Test
    @DisplayName("Completion is logged with shuffle")
    void completionIsLogged() {
        Card handCard = new GrizzlyBears();
        harness.setHand(player2, new ArrayList<>(List.of(handCard)));
        setupOpponentLibrary();

        resolveHeadGames();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("shuffles their library."));
    }

    @Test
    @DisplayName("Search cards are refreshed after each pick (chosen card no longer available)")
    void searchCardsRefreshAfterPick() {
        Card handCard1 = new GrizzlyBears();
        Card handCard2 = new Peek();
        harness.setHand(player2, new ArrayList<>(List.of(handCard1, handCard2)));
        setupOpponentLibrary();

        resolveHeadGames();

        int initialSearchSize = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().size();

        // First pick
        harness.handleCardChosen(player1, 0);

        // Search cards should have one fewer card
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(initialSearchSize - 1);
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("Opponent chooses hand order before the caster searches the top four cards")
    void opponentOrdersHandBeforeRestrictedSearch() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.setHand(player2, List.of(new GrizzlyBears(), new Peek(), new Plains(),
                new Swamp(), new GrizzlyBears()));
        setupOpponentLibrary();

        castHeadGames();

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The opponent's order of their hand on top of the library decides what the caster can reach")
    void opponentsOrderDecidesWhatRestrictedSearchReaches() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card bear = new GrizzlyBears();
        Card peek = new Peek();
        Card plains = new Plains();
        Card swamp = new Swamp();
        Card lastBear = new GrizzlyBears();
        harness.setHand(player2, List.of(bear, peek, plains, swamp, lastBear));
        setupOpponentLibrary();

        castHeadGames();
        var reorder = gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder.playerId()).isEqualTo(player2.getId());
        int lastBearIndex = reorder.cards().indexOf(lastBear);
        List<Integer> order = new ArrayList<>(IntStream.range(0, 5).boxed().toList());
        order.remove(Integer.valueOf(lastBearIndex));
        order.add(lastBearIndex);
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(order));

        // Aven Mindcensor: only the top four of the library are searched; the card ordered fifth can't be found.
        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().playerId()).isEqualTo(player1.getId());
        assertThat(search.params().remainingCount()).isEqualTo(4);
        assertThat(search.params().cards()).hasSize(4).doesNotContain(lastBear);
    }

    @Test
    @DisplayName("An initially empty library can return every former hand card")
    void emptyLibraryReturnsFormerHand() {
        Card bear = new GrizzlyBears();
        Card peek = new Peek();
        harness.setHand(player2, List.of(bear, peek));
        harness.setLibrary(player2, List.of());

        resolveHeadGames();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player2.getId())).containsExactlyInAnyOrder(bear, peek);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Head Games");
    }

    @Test
    @CardUsed(MindlockOrb.class)
    @DisplayName("Preventing the search still moves the opponent's entire hand into their library")
    void preventedSearchMovesEntireHandIntoLibrary() {
        Card bear = new GrizzlyBears();
        Card peek = new Peek();
        harness.addToBattlefield(player2, new MindlockOrb());
        harness.setHand(player2, List.of(bear, peek));
        harness.setLibrary(player2, List.of());

        resolveHeadGames();

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyInAnyOrder(bear, peek);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Head Games");
    }

    /** Casts and resolves Head Games, the opponent keeping the order of the hand they put on top (CR 401.4). */
    private void resolveHeadGames() {
        castHeadGames();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.LibraryReorder reorder) {
            gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(
                    IntStream.range(0, reorder.cards().size()).boxed().toList()));
        }
    }

    private void castHeadGames() {
        harness.setHand(player1, List.of(new HeadGames()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    private void setupOpponentLibrary() {
        harness.setLibrary(player2, List.of(new Plains(), new Swamp()));
    }
}

