package com.github.laxika.magicalvibes.model.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LifeHistoryTest {

    private final UUID player = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();

    @Test
    @DisplayName("Life gained and lost are summed per player")
    void sumsPerPlayer() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new LifeEvent.Gained(player, 3, null, null), player)
                .append(new LifeEvent.Gained(player, 2, null, null), player)
                .append(new LifeEvent.Lost(opponent, 4), player)
                .append(new LifeEvent.Lost(player, 1), player);

        assertThat(LifeHistory.lifeGained(history, player)).isEqualTo(5);
        assertThat(LifeHistory.lifeGained(history, opponent)).isZero();
        assertThat(LifeHistory.lifeLost(history, opponent)).isEqualTo(4);
        assertThat(LifeHistory.lifeLost(history, player)).isEqualTo(1);
        assertThat(LifeHistory.lifeLost(history, null)).isZero();
        assertThat(LifeHistory.lifeLostByPlayer(history)).containsEntry(opponent, 4).containsEntry(player, 1);
    }

    @Test
    @DisplayName("Paying life counts once, as the loss beside the payment")
    void paymentCountsOnce() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new LifeEvent.Lost(player, 2), player)
                .append(new LifeEvent.Paid(player, 2), player);

        assertThat(LifeHistory.lifeLost(history, player)).isEqualTo(2);
    }

    @Test
    @DisplayName("A canceled payment takes its loss back, never below none")
    void canceledPaymentTakesTheLossBack() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new LifeEvent.Lost(player, 5), player)
                .append(new LifeEvent.LossCanceled(player, 2), player);

        assertThat(LifeHistory.lifeLost(history, player)).isEqualTo(3);

        TurnHistory overCanceled = history.append(new LifeEvent.LossCanceled(player, 4), player);

        assertThat(LifeHistory.lifeLost(overCanceled, player)).isZero();
        assertThat(LifeHistory.lifeLost(overCanceled.append(new LifeEvent.Lost(player, 1), player), player))
                .isEqualTo(1);
    }
}
