package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TargetHistoryTest {

    private final UUID player = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, new Card(), player, "spell", List.of());

    @Test
    @DisplayName("Only a targeting before the event being matched makes it a later one")
    void becameTargetBefore() {
        TargetEvent first = targeting(target);
        TargetEvent second = targeting(target);
        TargetEvent elsewhere = targeting(UUID.randomUUID());
        TurnHistory history = TurnHistory.EMPTY.withPending(List.of(new RulesEventBatch(1,
                List.<RulesEvent>of(elsewhere, first, second), new TurnStamp(0, player))), 0);

        assertThat(TargetHistory.becameTargetBefore(history, first, target)).isFalse();
        assertThat(TargetHistory.becameTargetBefore(history, second, target)).isTrue();
    }

    @Test
    @DisplayName("A targeting drained earlier this turn makes a later one of the same permanent not its first")
    void drainedTargetingIsEarlier() {
        TargetEvent later = targeting(target);
        TurnHistory history = TurnHistory.EMPTY.append(targeting(target), player).withPending(
                List.of(new RulesEventBatch(2, List.<RulesEvent>of(later), new TurnStamp(0, player))), 0);

        assertThat(TargetHistory.becameTargetBefore(history, later, target)).isTrue();
    }

    private TargetEvent targeting(UUID targetId) {
        return new TargetEvent(TargetEvent.Kind.BECAME_TARGET_OF_SPELL, spell, Set.of(), List.of(targetId));
    }
}
