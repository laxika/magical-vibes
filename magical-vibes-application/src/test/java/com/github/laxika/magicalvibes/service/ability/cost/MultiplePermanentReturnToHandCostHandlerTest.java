package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MultiplePermanentReturnToHandCostHandlerTest {

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PermanentBounceAction bounceAction;

    private final PermanentPredicate filter = new PermanentIsLandPredicate();

    private GameData gameData;
    private Player player;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        player = new Player(playerId, "TestPlayer");
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "TestPlayer");
        gameData.playerBattlefields.put(playerId, new ArrayList<>());
    }

    private MultiplePermanentReturnToHandCostHandler handler(ReturnPermanentToHandCost cost) {
        return new MultiplePermanentReturnToHandCostHandler(cost, predicateEvaluationService, gameQueryService,
                bounceAction);
    }

    @Test
    @DisplayName("Requires as many choices as the cost's count")
    void requiredCountIsTheCostsCount() {
        ReturnPermanentToHandCost cost = ReturnPermanentToHandCost.youControl(2, filter, "lands you control");

        assertThat(handler(cost).costEffect()).isSameAs(cost);
        assertThat(handler(cost).requiredCount()).isEqualTo(2);
        assertThat(handler(ReturnPermanentToHandCost.youControl(filter, "land you control")).requiredCount())
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Refuses the any-number form, a spell's additional cost only")
    void refusesAnyNumberForm() {
        assertThatThrownBy(() -> handler(ReturnPermanentToHandCost.anyNumberYouControl(filter)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("spell's additional cost");
    }

    @Test
    @DisplayName("Offers only the activator's matching permanents that can be chosen")
    void offersMatchingChoosablePermanents() {
        Permanent land = createPermanent("Land");
        Permanent hexproofLand = createPermanent("Unchoosable Land");
        Permanent creature = createPermanent("Creature");
        gameData.playerBattlefields.get(playerId).addAll(List.of(land, hexproofLand, creature));
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, land, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, hexproofLand, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, creature, filter)).thenReturn(false);
        when(gameQueryService.cantBeChosen(gameData, land)).thenReturn(false);
        when(gameQueryService.cantBeChosen(gameData, hexproofLand)).thenReturn(true);

        assertThat(handler(ReturnPermanentToHandCost.youControl(filter, "land you control"))
                .getValidChoiceIds(gameData, playerId)).containsExactly(land.getId());
    }

    @Test
    @DisplayName("Can't be paid with fewer matching permanents than the count")
    void cantPayWithTooFewPermanents() {
        Permanent land = createPermanent("Land");
        gameData.playerBattlefields.get(playerId).add(land);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, land, filter)).thenReturn(true);

        assertThatThrownBy(() -> handler(ReturnPermanentToHandCost.youControl(2, filter, "lands you control"))
                .validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("need 2, have 1");
    }

    @Test
    @DisplayName("Returns a chosen matching permanent and refuses one that doesn't match")
    void returnsMatchingAndRefusesOthers() {
        Permanent land = createPermanent("Land");
        Permanent creature = createPermanent("Creature");
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, land, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, creature, filter)).thenReturn(false);
        MultiplePermanentReturnToHandCostHandler handler =
                handler(ReturnPermanentToHandCost.youControl(filter, "land you control"));

        handler.validateAndPay(gameData, player, land);
        assertThatThrownBy(() -> handler.validateAndPay(gameData, player, creature))
                .isInstanceOf(IllegalStateException.class);

        verify(bounceAction).bounce(gameData, player, land);
        verify(bounceAction, never()).bounce(any(), any(), eq(creature));
    }

    @Test
    @DisplayName("A single return names its noun in the prompt; several count down")
    void promptNamesNounOrCountsDown() {
        assertThat(handler(ReturnPermanentToHandCost.youControl(filter, "land you control")).getPromptMessage(1))
                .isEqualTo("Choose a permanent to return to its owner's hand (land you control).");
        assertThat(handler(ReturnPermanentToHandCost.youControl(3, filter, "lands you control")).getPromptMessage(2))
                .isEqualTo("Choose a permanent to return to its owner's hand (2 remaining).");
    }

    @Test
    @DisplayName("A cost any player's permanent can pay is not an activation cost")
    void anyControllerIsRefused() {
        assertThatThrownBy(() -> handler(ReturnPermanentToHandCost.anyPlayers(filter, "land")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Tracking the returned permanent is only for a single return the payer controls")
    void trackingIsSingleOnly() {
        assertThat(ReturnPermanentToHandCost.youControl(filter, "land you control").withReturnedPermanentTracked()
                .tracksChosenPermanents()).isTrue();
        assertThatThrownBy(() -> ReturnPermanentToHandCost.youControl(2, filter, "lands you control")
                .withReturnedPermanentTracked())
                .isInstanceOf(IllegalArgumentException.class);
    }

    private Permanent createPermanent(String name) {
        Card card = new Card();
        card.setName(name);
        card.setManaCost("{0}");
        return new Permanent(card);
    }
}
