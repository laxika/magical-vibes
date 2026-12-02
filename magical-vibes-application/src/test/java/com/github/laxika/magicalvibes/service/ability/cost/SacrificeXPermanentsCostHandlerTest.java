package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SacrificeXPermanentsCostHandlerTest {

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private PermanentSacrificeAction sacrificeAction;

    private final PermanentPredicate filter = new PermanentIsArtifactPredicate();
    private GameData gameData;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "TestPlayer");
        gameData.playerBattlefields.put(playerId, new ArrayList<>());
    }

    private SacrificeXPermanentsCostHandler handler(SacrificePermanentCost cost, int xValue) {
        return new SacrificeXPermanentsCostHandler(cost, xValue, predicateEvaluationService, sacrificeAction, null);
    }

    @Test
    @DisplayName("Requires as many permanents as the announced X")
    void requiresAnnouncedX() {
        assertThat(handler(SacrificePermanentCost.x(filter), 3).requiredCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("X of zero is a legal payment unless X can't be 0")
    void zeroXOnlyWhenAllowed() {
        assertThatCode(() -> handler(SacrificePermanentCost.x(filter), 0).validateCanPay(gameData, playerId))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> handler(SacrificePermanentCost.xAtLeastOne(filter), 0)
                .validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least one");
    }

    @Test
    @DisplayName("Can't pay an X larger than the matching permanents")
    void xBoundedByMatchingPermanents() {
        Permanent artifact = new Permanent(new Card());
        gameData.playerBattlefields.get(playerId).add(artifact);
        when(predicateEvaluationService.matchesPermanentPredicate(eq(artifact), eq(filter), any(FilterContext.class)))
                .thenReturn(true);

        assertThatThrownBy(() -> handler(SacrificePermanentCost.x(filter), 2).validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("need 2, have 1");
    }

    @Test
    @DisplayName("Refuses a sacrifice cost that isn't the X form")
    void refusesOtherForms() {
        assertThatThrownBy(() -> handler(SacrificePermanentCost.of(2, filter), 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("X form");
    }
}
