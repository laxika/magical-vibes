package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AmountAtLeast;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;

/** {@link AmountAtLeast} as {@link ConditionEvaluationService} judges it for a resolving entry. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceAmountAtLeastTest {

    private static final DynamicAmount COUNTED = new CardsInLibrary(CountScope.CONTROLLER);

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private AmountEvaluationService amountEvaluationService;

    private ConditionEvaluationService service;
    private GameData gd;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        ReflectionTestUtils.setField(service, "amountEvaluationService", amountEvaluationService);
        UUID controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        Card source = new Card();
        source.setName("Source");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, controllerId, "Source", List.of());
    }

    private void counts(int counted, int x) {
        lenient().when(amountEvaluationService.evaluate(eq(gd), eq(COUNTED), any())).thenReturn(counted);
        lenient().when(amountEvaluationService.evaluate(eq(gd), eq(new XValue()), any())).thenReturn(x);
    }

    private boolean met(Condition condition) {
        return service.isMet(gd, condition, ConditionContext.forStackEntry(entry));
    }

    @Test
    @DisplayName("A written minimum is met when the amount reaches it")
    void writtenMinimum() {
        counts(2, 0);

        assertThat(met(new AmountAtLeast(COUNTED, 2))).isTrue();
        assertThat(met(new AmountAtLeast(COUNTED, 3))).isFalse();
    }

    @Test
    @DisplayName("A counted minimum is read for the resolving entry as the condition is judged")
    void countedMinimum() {
        counts(2, 3);

        assertThat(met(AmountAtLeast.atLeast(COUNTED, new XValue()))).isFalse();
        assertThat(met(AmountAtLeast.atLeast(new XValue(), COUNTED))).isTrue();
    }

    @Test
    @DisplayName("Two counted minimums in opposite directions are met only when the amounts are equal")
    void exactlyEqual() {
        AllOf exactly = new AllOf(List.of(
                AmountAtLeast.atLeast(COUNTED, new XValue()), AmountAtLeast.atLeast(new XValue(), COUNTED)));

        counts(2, 2);
        assertThat(met(exactly)).isTrue();

        counts(1, 2);
        assertThat(met(exactly)).isFalse();

        counts(3, 2);
        assertThat(met(exactly)).isFalse();
    }

    @Test
    @DisplayName("With no resolving entry the condition is not met")
    void noResolvingEntry() {
        counts(5, 0);

        assertThat(service.isMet(gd, new AmountAtLeast(COUNTED, 0), ConditionContext.forCasting(UUID.randomUUID())))
                .isFalse();
    }
}
