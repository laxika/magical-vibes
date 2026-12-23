package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LibraryHistoryTest {

    private final UUID player = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();

    @Test
    @DisplayName("Draws are counted per player, in draw order, a draw of no known card counted without an id")
    void drawsPerPlayer() {
        Card first = card("First", CardType.INSTANT);
        Card second = card("Second", CardType.LAND);
        TurnHistory history = TurnHistory.EMPTY
                .append(new LibraryEvent.Drew(player, first, true, 1), player)
                .append(new LibraryEvent.Drew(opponent, null, false, 1), player)
                .append(new LibraryEvent.Drew(player, second, false, 2), player);

        assertThat(LibraryHistory.cardsDrawn(history, player)).isEqualTo(2);
        assertThat(LibraryHistory.cardsDrawn(history, opponent)).isEqualTo(1);
        assertThat(LibraryHistory.cardsDrawn(history, null)).isZero();
        assertThat(LibraryHistory.drawnCardIds(history, player)).containsExactly(first.getId(), second.getId());
        assertThat(LibraryHistory.drawnCardIds(history, opponent)).isEmpty();
        assertThat(LibraryHistory.cardsDrawnByPlayer(history)).containsEntry(player, 2).containsEntry(opponent, 1);
    }

    @Test
    @DisplayName("A draw added after the count was asked is counted on the next question")
    void drawCountFollowsTheHistory() {
        TurnHistory history = TurnHistory.EMPTY.append(new LibraryEvent.Drew(player, null, false, 1), player);
        assertThat(LibraryHistory.cardsDrawn(history, player)).isEqualTo(1);

        TurnHistory later = history.append(new LibraryEvent.Drew(player, null, false, 2), player);

        assertThat(LibraryHistory.cardsDrawn(later, player)).isEqualTo(2);
        assertThat(LibraryHistory.cardsDrawn(history, player)).isEqualTo(1);
    }

    @Test
    @DisplayName("A card discarded into the library unrevealed is a discarded card but no nonland card")
    void unrevealedDiscardIsNoNonlandCard() {
        TurnHistory history = TurnHistory.EMPTY.append(new LibraryEvent.Discarded(player,
                card("Shock", CardType.INSTANT), false, true, true, true), player);

        assertThat(LibraryHistory.countDiscarded(history, player)).isEqualTo(1);
        assertThat(LibraryHistory.countNonlandDiscarded(history, player)).isZero();
    }

    @Test
    @DisplayName("Discards count cyclings, nonland discards and cyclings are counted apart")
    void discardCounts() {
        Card land = card("Forest", CardType.LAND);
        Card spell = card("Shock", CardType.INSTANT);
        TurnHistory history = TurnHistory.EMPTY
                .append(new LibraryEvent.Discarded(player, land, false, false, true), player)
                .append(new LibraryEvent.Discarded(player, spell, true, false, true), player)
                .append(new LibraryEvent.Discarded(opponent, spell, false, true, true), player);

        assertThat(LibraryHistory.countDiscarded(history, player)).isEqualTo(2);
        assertThat(LibraryHistory.countNonlandDiscarded(history, player)).isEqualTo(1);
        assertThat(LibraryHistory.countCycled(history, player)).isEqualTo(1);
        assertThat(LibraryHistory.discarded(history, opponent)).isTrue();
        assertThat(LibraryHistory.discarded(history, UUID.randomUUID())).isFalse();
        assertThat(LibraryHistory.anyDiscarded(history)).isTrue();
        assertThat(LibraryHistory.anyDiscarded(TurnHistory.EMPTY)).isFalse();
    }

    @Test
    @DisplayName("A discarded card stops being one once it leaves the graveyard, even if it comes back")
    void discardedCardIsANewObjectOnceItLeaves() {
        Card kept = card("Kept", CardType.CREATURE);
        Card returned = card("Returned", CardType.CREATURE);
        TurnHistory history = discard(discard(TurnHistory.EMPTY, kept, false), returned, false)
                .append(new ZoneChangeEvent(returned, player, Zone.GRAVEYARD, Zone.HAND, ZoneChangeCause.OTHER,
                        null, null), player)
                .append(new ZoneChangeEvent(returned, player, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.OTHER,
                        null, null), player);

        assertThat(LibraryHistory.discardedCardIdsInGraveyard(history, player)).containsExactly(kept.getId());
        assertThat(LibraryHistory.discardedAndInGraveyard(history, player, kept.getId())).isTrue();
        assertThat(LibraryHistory.discardedAndInGraveyard(history, player, returned.getId())).isFalse();
        assertThat(LibraryHistory.discardedAndInGraveyard(history, opponent, kept.getId())).isFalse();
    }

    @Test
    @DisplayName("A card discarded into exile was not put into a graveyard by its discard")
    void discardIntoExileIsNoGraveyardDiscard() {
        Card madness = card("Madness Card", CardType.CREATURE);
        TurnHistory history = TurnHistory.EMPTY
                .append(new ZoneChangeEvent(madness, player, Zone.HAND, Zone.EXILE, ZoneChangeCause.DISCARD, null,
                        null), player)
                .append(new LibraryEvent.Discarded(player, madness, false, false, true), player);

        assertThat(LibraryHistory.discardedCardIdsInGraveyard(history, player)).isEmpty();
    }

    @Test
    @DisplayName("Only the discards an opponent's spell or ability caused are discards by an opponent")
    void discardsByOpponent() {
        Card own = card("Own Discard", CardType.CREATURE);
        Card forced = card("Forced Discard", CardType.CREATURE);
        TurnHistory history = discard(discard(TurnHistory.EMPTY, own, false), forced, true);

        assertThat(LibraryHistory.discardedByOpponentCardIdsInGraveyard(history, player))
                .containsExactly(forced.getId());
        assertThat(LibraryHistory.discardedCardIdsInGraveyard(history, player))
                .containsExactly(own.getId(), forced.getId());
    }

    @Test
    @DisplayName("Scries, surveils and searches are credited to the player who made them")
    void scrySurveilSearch() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new LibraryEvent.Scried(player, 0, 0), player)
                .append(new LibraryEvent.Surveilled(opponent, true), player)
                .append(new LibraryEvent.Searched(opponent), player);

        assertThat(LibraryHistory.scried(history, player)).isTrue();
        assertThat(LibraryHistory.scried(history, opponent)).isFalse();
        assertThat(LibraryHistory.surveilled(history, opponent)).isTrue();
        assertThat(LibraryHistory.surveilled(history, player)).isFalse();
        assertThat(LibraryHistory.searched(history, opponent)).isTrue();
        assertThat(LibraryHistory.searched(history, player)).isFalse();
        assertThat(LibraryHistory.searched(history, null)).isFalse();
    }

    @Test
    @DisplayName("A card a surveil put into a graveyard counts while it stays there, a milled card doesn't")
    void surveilledIntoGraveyard() {
        Card surveilled = card("Surveilled", CardType.CREATURE);
        Card milled = card("Milled", CardType.CREATURE);
        TurnHistory history = TurnHistory.EMPTY
                .append(new ZoneChangeEvent(surveilled, player, Zone.LIBRARY, Zone.GRAVEYARD,
                        ZoneChangeCause.SURVEIL, null, null), player)
                .append(new ZoneChangeEvent(milled, player, Zone.LIBRARY, Zone.GRAVEYARD, ZoneChangeCause.MILL,
                        null, null), player);

        assertThat(LibraryHistory.surveilledIntoGraveyard(history, player, surveilled.getId())).isTrue();
        assertThat(LibraryHistory.surveilledIntoGraveyard(history, player, milled.getId())).isFalse();
        assertThat(LibraryHistory.surveilledIntoGraveyard(history, opponent, surveilled.getId())).isFalse();

        TurnHistory left = history.append(new ZoneChangeEvent(surveilled, player, Zone.GRAVEYARD, Zone.EXILE,
                ZoneChangeCause.OTHER, null, null), player);

        assertThat(LibraryHistory.surveilledIntoGraveyard(left, player, surveilled.getId())).isFalse();
    }

    private TurnHistory discard(TurnHistory history, Card card, boolean causedByOpponent) {
        return history
                .append(new ZoneChangeEvent(card, player, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD, null,
                        null), player)
                .append(new LibraryEvent.Discarded(player, card, false, causedByOpponent, true), player);
    }

    private static Card card(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }
}
