package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.effect.RevealXCardsFromHandCost;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActivationCostContinuationTest {

    private static final CostKey KEY = CostKey.ability(1);

    private final AbilityActivationPipeline pipeline = mock(AbilityActivationPipeline.class);
    private final Player player = new Player(UUID.randomUUID(), "Alice");
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", player.getId(), "Alice");
    private final Card first = new Card();
    private final Card second = new Card();
    private ActivationCostContinuation continuation;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ObjectProvider<AbilityActivationPipeline> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(pipeline);
        continuation = new ActivationCostContinuation(provider);
        gameData.playerHands.put(player.getId(), new ArrayList<>(List.of(first, new Card(), second)));
    }

    @Test
    @DisplayName("Hand cards to reveal are named by their place in the hand, in the order chosen")
    void namesHandCardsByIndex() {
        assertThat(paidWith(new RevealTwoCardsSharingColorCost()))
                .isEqualTo(CostPayment.handCards(KEY, List.of(2, 0)));
        assertThat(paidWith(new RevealXCardsFromHandCost(null)))
                .isEqualTo(CostPayment.handCards(KEY, List.of(2, 0)));
    }

    @Test
    @DisplayName("Cards of any other zone are named by id, in the order chosen")
    void namesOtherCardsById() {
        assertThat(paidWith(new CollectEvidenceCost(4)))
                .isEqualTo(CostPayment.cardIds(KEY, List.of(second.getId(), first.getId())));
    }

    @Test
    @DisplayName("Cards that don't pay the cost are refused before the activation is made again")
    void refusesCardsThatDoNotPay() {
        doThrow(new IllegalStateException("Not enough")).when(pipeline).requireAnswerPays(any(), any(), any());

        assertThatThrownBy(() -> continuation.validate(gameData, player,
                new CardChoiceContext.ActivationCost(new CollectEvidenceCost(4)), List.of(first)))
                .isInstanceOf(IllegalStateException.class).hasMessage("Not enough");
        verify(pipeline, never()).answerCost(any(), any(), any());
    }

    @SuppressWarnings("unchecked")
    private CostPayment paidWith(CostEffect cost) {
        clearInvocations(pipeline);
        assertThat(continuation.apply(gameData, player, new CardChoiceContext.ActivationCost(cost),
                List.of(second, first))).isEqualTo(Epilogue.NONE);
        ArgumentCaptor<Function<CostKey, CostPayment>> payment = ArgumentCaptor.forClass(Function.class);
        verify(pipeline).answerCost(eq(gameData), eq(player), payment.capture());
        return payment.getValue().apply(KEY);
    }
}
