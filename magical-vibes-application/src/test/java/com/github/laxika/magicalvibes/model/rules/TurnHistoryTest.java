package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TurnHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    @DisplayName("Appending returns a new history and leaves the one it extends unchanged")
    void appendIsPersistent() {
        TurnHistory one = TurnHistory.EMPTY.append(new TurnEvent.Began(alice), alice);
        TurnHistory two = one.append(new TurnEvent.Cleanup(alice), alice);

        assertThat(TurnHistory.EMPTY.isEmpty()).isTrue();
        assertThat(one.size()).isEqualTo(1);
        assertThat(two.size()).isEqualTo(2);
        assertThat(one.events()).containsExactly(new TurnEvent.Began(alice));
    }

    @Test
    @DisplayName("Entries are read oldest first, with the player active when they were recorded")
    void entriesAreOldestFirst() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new TurnEvent.Began(alice), alice)
                .append(new TurnEvent.Cleanup(alice), alice)
                .append(new TurnEvent.Began(bob), bob);

        assertThat(history.events()).containsExactly(
                new TurnEvent.Began(alice), new TurnEvent.Cleanup(alice), new TurnEvent.Began(bob));
        assertThat(history).extracting(TurnHistory.Entry::activePlayerId).containsExactly(alice, alice, bob);
        assertThat(history.events(TurnEvent.Began.class))
                .containsExactly(new TurnEvent.Began(alice), new TurnEvent.Began(bob));
    }

    @Test
    @DisplayName("An appended event is a deep copy that does not alias the live permanent")
    void appendDeepCopiesTheEvent() {
        ZoneChangeEvent departure = departure(new Card(), ZoneChangeCause.SACRIFICE);

        ZoneChangeEvent recorded = TurnHistory.EMPTY.append(departure, alice)
                .events(ZoneChangeEvent.class).findFirst().orElseThrow();

        assertThat(recorded.permanent()).isNotSameAs(departure.permanent());
        assertThat(recorded.permanent().getId()).isEqualTo(departure.permanent().getId());
    }

    @Test
    @DisplayName("Draining takes in only the batches stamped with the current turn")
    void appendDrainedSkipsBatchesOfAnotherTurn() {
        RulesEventBatch earlier = new RulesEventBatch(1, List.of(new TurnEvent.Cleanup(alice)), new TurnStamp(1, alice));
        RulesEventBatch current = new RulesEventBatch(2, List.of(new TurnEvent.Began(bob)), new TurnStamp(2, bob));

        TurnHistory history = TurnHistory.EMPTY.appendDrained(List.of(earlier, current), 2);

        assertThat(history.entries()).containsExactly(new TurnHistory.Entry(new TurnEvent.Began(bob), bob));
    }

    @Test
    @DisplayName("A view with pending batches holds their live events after the drained ones")
    void withPendingAddsLiveEventsWithoutCopying() {
        ZoneChangeEvent departure = departure(new Card(), ZoneChangeCause.SACRIFICE);
        TurnHistory drained = TurnHistory.EMPTY.append(new TurnEvent.Began(alice), alice);

        TurnHistory view = drained.withPending(
                List.of(new RulesEventBatch(5, List.of(departure), new TurnStamp(3, alice))), 3);

        assertThat(view.events()).containsExactly(new TurnEvent.Began(alice), departure);
        assertThat(view.events(ZoneChangeEvent.class).findFirst().orElseThrow()).isSameAs(departure);
        assertThat(drained.size()).isEqualTo(1);
        assertThat(drained.withPending(
                List.of(new RulesEventBatch(5, List.of(departure), new TurnStamp(2, alice))), 3).size()).isEqualTo(1);
    }

    @Test
    @DisplayName("Ending a player's part of the turn drops their entries and the batches later stamped with them")
    void withoutActivePlayerDropsThatPlayersPart() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new TurnEvent.Began(alice), alice)
                .append(new TurnEvent.Began(bob), bob)
                .append(new TurnEvent.Cleanup(alice), alice);

        TurnHistory ended = history.withoutActivePlayer(alice);

        assertThat(ended.entries()).containsExactly(new TurnHistory.Entry(new TurnEvent.Began(bob), bob));
        TurnHistory later = ended.appendDrained(List.of(
                new RulesEventBatch(7, List.of(new TurnEvent.Cleanup(alice)), new TurnStamp(4, alice)),
                new RulesEventBatch(8, List.of(new TurnEvent.Cleanup(bob)), new TurnStamp(4, bob))), 4);
        assertThat(later.events()).containsExactly(new TurnEvent.Began(bob), new TurnEvent.Cleanup(bob));
        assertThat(history.size()).isEqualTo(3);
    }

    @Test
    @DisplayName("A batch stamped with no active player is taken in, drained or pending, even after a player's part ended")
    void batchWithNoActivePlayerIsTakenIn() {
        RulesEventBatch beforeTheFirstTurn = new RulesEventBatch(1, List.of(new TurnEvent.Began(alice)),
                new TurnStamp(1, null));

        TurnHistory drained = TurnHistory.EMPTY.appendDrained(List.of(beforeTheFirstTurn), 1);
        TurnHistory ended = TurnHistory.EMPTY.withoutActivePlayer(alice);

        assertThat(drained.entries()).containsExactly(new TurnHistory.Entry(new TurnEvent.Began(alice), null));
        assertThat(TurnHistory.EMPTY.withPending(List.of(beforeTheFirstTurn), 1).size()).isEqualTo(1);
        assertThat(ended.appendDrained(List.of(beforeTheFirstTurn), 1).size()).isEqualTo(1);
        assertThat(ended.withPending(List.of(beforeTheFirstTurn), 1).size()).isEqualTo(1);
        assertThat(drained.withoutActivePlayer(null)).isSameAs(drained);
    }

    @Test
    @DisplayName("A fold's answer is kept on a drained history and extended only by the entries appended since")
    void foldIsKeptAndExtended() {
        CountingFold fold = new CountingFold();
        TurnHistory one = TurnHistory.EMPTY.append(new TurnEvent.Began(alice), alice);
        TurnHistory two = one.append(new TurnEvent.Cleanup(alice), alice);

        assertThat(one.fold(fold)).containsExactly(new TurnEvent.Began(alice));
        assertThat(one.fold(fold)).containsExactly(new TurnEvent.Began(alice));
        assertThat(two.fold(fold)).containsExactly(new TurnEvent.Began(alice), new TurnEvent.Cleanup(alice));

        assertThat(fold.added).isEqualTo(2);
        assertThat(one.fold(fold)).containsExactly(new TurnEvent.Began(alice));
    }

    @Test
    @DisplayName("A view folds its pending entries on top of its drained history's answer and keeps none of them")
    void viewFoldsPendingEntriesWithoutKeepingThem() {
        CountingFold fold = new CountingFold();
        TurnHistory drained = TurnHistory.EMPTY.append(new TurnEvent.Began(alice), alice);
        TurnHistory view = drained.withPending(
                List.of(new RulesEventBatch(1, List.of(new TurnEvent.Cleanup(alice)), new TurnStamp(1, alice))), 1);

        assertThat(view.fold(fold)).containsExactly(new TurnEvent.Began(alice), new TurnEvent.Cleanup(alice));
        assertThat(drained.fold(fold)).containsExactly(new TurnEvent.Began(alice));
        assertThat(view.fold(fold)).hasSize(2);

        assertThat(fold.added).isEqualTo(3);
    }

    private static final class CountingFold implements TurnHistory.Fold<List<RulesEvent>> {
        private int added;

        @Override
        public List<RulesEvent> empty() {
            return new ArrayList<>();
        }

        @Override
        public List<RulesEvent> copy(List<RulesEvent> answer) {
            return new ArrayList<>(answer);
        }

        @Override
        public void add(List<RulesEvent> answer, TurnHistory.Entry entry) {
            added++;
            answer.add(entry.event());
        }
    }

    private ZoneChangeEvent departure(Card card, ZoneChangeCause cause) {
        return new ZoneChangeEvent(card, alice, Zone.BATTLEFIELD, Zone.GRAVEYARD, cause, new Permanent(card), alice);
    }
}
