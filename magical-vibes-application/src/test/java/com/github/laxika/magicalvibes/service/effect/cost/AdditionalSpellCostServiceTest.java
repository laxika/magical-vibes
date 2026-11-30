package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdditionalSpellCostServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;

    private AdditionalSpellCostService svc;
    private GameData gd;
    private Permanent permanent;

    @BeforeEach
    void setUp() {
        svc = new AdditionalSpellCostService(gameQueryService, predicateEvaluationService);
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
        permanent = new Permanent(new Card());
    }

    @Nested
    @DisplayName("removableCostCounters")
    class RemovableCostCounters {

        @Test
        @DisplayName("A cost of any kind counts every removable counter")
        void anyKindCountsEveryRemovableCounter() {
            when(gameQueryService.removableCounterTotal(gd, permanent)).thenReturn(4);

            assertThat(svc.removableCostCounters(gd, permanent, null)).isEqualTo(4);
        }

        @Test
        @DisplayName("A cost of one kind counts only that kind's removable counters")
        void oneKindCountsThatKind() {
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.LOYALTY)).thenReturn(3);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.LOYALTY)).isEqualTo(3);
        }

        @Test
        @DisplayName("A cost of one kind counts no locked stun counter")
        void lockedStunCountersDontCount() {
            permanent.setCounterCount(CounterType.STUN, 2);
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.STUN)).thenReturn(0);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.STUN)).isZero();
        }

        @Test
        @DisplayName("ANY counts the removable +1/+1 and -1/-1 counters")
        void anyCountsPlusOneAndMinusOneCounters() {
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.MINUS_ONE_MINUS_ONE)).thenReturn(1);
            when(gameQueryService.removableCounterCount(gd, permanent, CounterType.PLUS_ONE_PLUS_ONE)).thenReturn(2);

            assertThat(svc.removableCostCounters(gd, permanent, CounterType.ANY)).isEqualTo(3);
        }
    }
}
