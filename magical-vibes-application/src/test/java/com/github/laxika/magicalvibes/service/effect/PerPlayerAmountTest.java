package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.LeastAmongPlayers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * The amounts a per-player sacrifice or discard reads for each player: "the number the player with the fewest has"
 * ({@link LeastAmongPlayers}) and "a third, rounded up" ({@link Divided#roundedUp}).
 */
class PerPlayerAmountTest {

    private AmountEvaluationService amountEvaluationService;
    private GameData gd;
    private UUID firstId;
    private UUID secondId;

    @BeforeEach
    void setUp() {
        amountEvaluationService = new AmountEvaluationService(mock(PredicateEvaluationService.class),
                mock(GameQueryService.class));
        firstId = UUID.randomUUID();
        secondId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", firstId, "Player1");
        gd.orderedPlayerIds.add(firstId);
        gd.orderedPlayerIds.add(secondId);
        gd.playerHands.put(firstId, new ArrayList<>(cards(5)));
        gd.playerHands.put(secondId, new ArrayList<>(cards(2)));
    }

    private static List<Card> cards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Card card = new Card();
            card.setName("Card " + i);
            cards.add(card);
        }
        return cards;
    }

    private int evaluateFor(UUID playerId, DynamicAmount amount) {
        return amountEvaluationService.evaluate(gd, amount, AmountContext.forCasting(playerId));
    }

    @Test
    @DisplayName("The fewest among players is the same whichever player reads it")
    void leastAmongPlayersIsTheSameForEveryReader() {
        DynamicAmount fewestCards = new LeastAmongPlayers(new CardsInHand(CountScope.CONTROLLER));

        assertThat(evaluateFor(firstId, fewestCards)).isEqualTo(2);
        assertThat(evaluateFor(secondId, fewestCards)).isEqualTo(2);
    }

    @Test
    @DisplayName("A player's number above the fewest is their excess, and 0 for the player with the fewest")
    void aboveLeastIsEachPlayersExcess() {
        DynamicAmount excess = LeastAmongPlayers.aboveLeast(new CardsInHand(CountScope.CONTROLLER));

        assertThat(evaluateFor(firstId, excess)).isEqualTo(3);
        assertThat(evaluateFor(secondId, excess)).isZero();
    }

    @Test
    @DisplayName("A division rounded up rounds a remainder up and keeps an exact quotient")
    void dividedRoundedUpRoundsARemainderUp() {
        DynamicAmount third = Divided.roundedUp(new CardsInHand(CountScope.CONTROLLER), 3);

        assertThat(evaluateFor(firstId, third)).isEqualTo(2);
        assertThat(evaluateFor(secondId, third)).isEqualTo(1);
        gd.playerHands.get(firstId).add(new Card());
        assertThat(evaluateFor(firstId, third)).isEqualTo(2);
        gd.playerHands.get(secondId).clear();
        assertThat(evaluateFor(secondId, third)).isZero();
    }
}
