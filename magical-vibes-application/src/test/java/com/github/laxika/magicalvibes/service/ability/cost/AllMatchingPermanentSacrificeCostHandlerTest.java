package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllMatchingPermanentSacrificeCostHandlerTest {

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PermanentSacrificeAction sacrificeAction;

    private final PermanentPredicate filter = new PermanentIsLandPredicate();
    private final SacrificePermanentCost cost = SacrificePermanentCost.all(filter);
    private GameData gameData;
    private UUID playerId;
    private AllMatchingPermanentSacrificeCostHandler handler;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "TestPlayer");
        gameData.playerBattlefields.put(playerId, new ArrayList<>());
        handler = new AllMatchingPermanentSacrificeCostHandler(cost, predicateEvaluationService, gameQueryService,
                sacrificeAction);
    }

    @Test
    @DisplayName("Offers every matching permanent and pays them all without asking")
    void paysEveryMatchingPermanent() {
        Permanent land = new Permanent(new Card());
        Permanent other = new Permanent(new Card());
        gameData.playerBattlefields.get(playerId).addAll(List.of(land, other));
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, land, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, other, filter)).thenReturn(false);
        when(gameQueryService.canSacrificePermanentForCosts(gameData, land)).thenReturn(true);

        assertThat(handler.getValidChoiceIds(gameData, playerId)).containsExactly(land.getId());
        assertThat(handler.shouldAutoPayAll(gameData, playerId, 1)).isTrue();
    }

    @Test
    @DisplayName("Can't be paid while a matching permanent can't be sacrificed")
    void unpayableWithAnUnsacrificeableMatch() {
        Permanent land = new Permanent(new Card());
        gameData.playerBattlefields.get(playerId).add(land);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, land, filter)).thenReturn(true);
        when(gameQueryService.canSacrificePermanentForCosts(gameData, land)).thenReturn(false);

        assertThatThrownBy(() -> handler.validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be sacrificed");
    }

    @Test
    @DisplayName("Refuses a sacrifice cost that isn't the all form")
    void refusesOtherForms() {
        assertThatThrownBy(() -> new AllMatchingPermanentSacrificeCostHandler(
                SacrificePermanentCost.anyNumber(filter), predicateEvaluationService, gameQueryService,
                sacrificeAction))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("all form");
    }
}
