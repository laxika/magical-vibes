package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * {@link AmountEvaluationService#bindAmounts} fixes a {@link PermanentStatAmountPredicate}'s amount once (CR 608.2h):
 * a strict comparison is the inclusive bound one step inside it.
 */
class PermanentStatAmountBindingTest {

    private AmountEvaluationService amountEvaluationService;
    private GameData gd;
    private AmountContext ctx;

    @BeforeEach
    void setUp() {
        amountEvaluationService = new AmountEvaluationService(mock(PredicateEvaluationService.class),
                mock(GameQueryService.class));
        UUID controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        ctx = AmountContext.forEstimation(controllerId);
    }

    @Test
    @DisplayName("\"Power less than N\" binds to power at most N - 1, and \"greater than N\" to at least N + 1")
    void strictPowerBoundsStepInside() {
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.lessThan(Stat.POWER, new Fixed(3)), ctx))
                .isEqualTo(new PermanentPowerAtMostPredicate(2));
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.greaterThan(Stat.POWER, new Fixed(3)), ctx))
                .isEqualTo(new PermanentPowerAtLeastPredicate(4));
    }

    @Test
    @DisplayName("\"At most\" and \"at least\" keep the amount as their bound")
    void inclusiveBoundsKeepTheAmount() {
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.atMost(Stat.POWER, new Fixed(3)), ctx))
                .isEqualTo(new PermanentPowerAtMostPredicate(3));
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.atLeast(Stat.MANA_VALUE, new Fixed(3)), ctx))
                .isEqualTo(new PermanentMinManaValuePredicate(3));
    }

    @Test
    @DisplayName("Toughness and mana value bind to their own bounds")
    void toughnessAndManaValueBindToTheirBounds() {
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.lessThan(Stat.TOUGHNESS, new Fixed(3)), ctx))
                .isEqualTo(new PermanentToughnessAtMostPredicate(2));
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.greaterThan(Stat.TOUGHNESS, new Fixed(0)), ctx))
                .isEqualTo(new PermanentToughnessAtLeastPredicate(1));
        assertThat(amountEvaluationService.bindAmounts(gd,
                PermanentStatAmountPredicate.lessThan(Stat.MANA_VALUE, new Fixed(4)), ctx))
                .isEqualTo(new PermanentMaxManaValuePredicate(3));
    }

    @Test
    @DisplayName("A comparison inside a combined filter is bound where it is")
    void nestedComparisonIsBound() {
        assertThat(amountEvaluationService.bindAmounts(gd, new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                PermanentStatAmountPredicate.lessThan(Stat.TOUGHNESS, new Fixed(2)))), ctx))
                .isEqualTo(new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        new PermanentToughnessAtMostPredicate(1))));
    }
}
