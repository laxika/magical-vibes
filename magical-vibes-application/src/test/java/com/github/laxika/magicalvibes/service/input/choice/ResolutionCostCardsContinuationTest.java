package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResolutionCostCardsContinuationTest {

    private final ResolutionCostPaymentService payments = mock(ResolutionCostPaymentService.class);
    private final Player player = new Player(UUID.randomUUID(), "Alice");
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", player.getId(), "Alice");
    private final List<Card> chosen = List.of(new Card(), new Card());
    private ResolutionCostCardsContinuation continuation;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ObjectProvider<ResolutionCostPaymentService> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(payments);
        continuation = new ResolutionCostCardsContinuation(provider);
    }

    @Test
    @DisplayName("The game goes on once the whole cost is paid, and waits while another payment is asked for")
    void waitsForTheNextPayment() {
        var upkeep = new CardChoiceContext.ResolutionCostPayment(
                PutCardsFromGraveyardOnBottomOfLibraryCost.fromSingleGraveyard(2, 2), List.of());
        when(payments.completeGraveyardCards(gameData, player, upkeep, chosen)).thenReturn(false, true);

        assertThat(continuation.apply(gameData, player, upkeep, chosen)).isEqualTo(Epilogue.NEXT_PROMPT);
        assertThat(continuation.apply(gameData, player, upkeep, chosen)).isEqualTo(Epilogue.FINISH);
    }

    @Test
    @DisplayName("Cards that don't pay the cost are refused before anything is paid")
    void refusesCardsThatDoNotPay() {
        var evidence = new CardChoiceContext.ResolutionCostPayment(new CollectEvidenceCost(4), List.of());
        doThrow(new IllegalStateException("Not enough")).when(payments).checkGraveyardCards(gameData, evidence, chosen);

        assertThatThrownBy(() -> continuation.validate(gameData, player, evidence, chosen))
                .isInstanceOf(IllegalStateException.class).hasMessage("Not enough");
        verify(payments, never()).completeGraveyardCards(any(), any(), any(), any());
    }
}
