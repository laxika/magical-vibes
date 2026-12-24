package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CastCostDeterminationTest {

    private static final UUID CARD_ID = UUID.randomUUID();

    @Test
    @DisplayName("Until it is locked, a cost change is read from the game each time")
    void readsTheGameUntilLocked() {
        CastCostDetermination costs = new CastCostDetermination(CARD_ID);

        assertThat(costs.<Integer>determine(() -> 1, "generic", null)).isEqualTo(1);
        assertThat(costs.<Integer>determine(() -> 2, "generic", null)).isEqualTo(2);
        assertThat(costs.isLockedFor(CARD_ID)).isFalse();
    }

    @Test
    @DisplayName("Once locked, a cost change stays what it was last, and one not worked out before is read from the game")
    void keepsLockedChanges() {
        CastCostDetermination costs = new CastCostDetermination(CARD_ID);
        costs.<Integer>determine(() -> 1, "generic", null);
        CastCostDetermination locked = costs.lock();

        assertThat(locked.<Integer>determine(() -> 5, "generic", null)).isEqualTo(1);
        assertThat(locked.<Integer>determine(() -> 5, "generic", CARD_ID)).isEqualTo(5);
        assertThat(locked.isLockedFor(CARD_ID)).isTrue();
        assertThat(locked.isLockedFor(UUID.randomUUID())).isFalse();
        assertThat(locked.lock()).isSameAs(locked);
    }

    @Test
    @DisplayName("Changes worked out on a copy don't reach the original")
    void copyIsIndependent() {
        CastCostDetermination costs = new CastCostDetermination(CARD_ID);
        costs.<Integer>determine(() -> 1, "generic");
        StateCopier.copyOf(costs).<Integer>determine(() -> 2, "generic");

        assertThat(costs.lock().<Integer>determine(() -> 3, "generic")).isEqualTo(1);
    }
}
