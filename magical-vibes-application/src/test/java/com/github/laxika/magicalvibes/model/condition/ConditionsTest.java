package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/** What {@link Conditions} and the fact markers answer about a condition without judging it. */
class ConditionsTest {

    private static final Predicate<DynamicAmount> EVENT_VALUE = EventValue.class::isInstance;

    @Test
    @DisplayName("A condition compares an amount when it, or one it is made of, has it on either side")
    void compares() {
        Condition onEvent = Conditions.eventValueAtLeast(1);
        Condition onX = Conditions.xAtLeast(1);

        assertThat(List.of(onEvent, AmountComparison.greaterThan(new XValue(), new EventValue()),
                new NotCondition(onEvent), new AllOf(List.of(onX, onEvent)), new AllConditions(List.of(onX, onEvent)),
                new AnyOf(List.of(onX, onEvent)))).allMatch(condition -> Conditions.compares(condition, EVENT_VALUE));
        assertThat(List.of(onX, new NotCondition(onX), new Kicked()))
                .noneMatch(condition -> Conditions.compares(condition, EVENT_VALUE));
        assertThat(Conditions.compares(null, EVENT_VALUE)).isFalse();
    }

    @Test
    @DisplayName("What the event was can't change afterwards; what is counted on the board can")
    void eventFacts() {
        assertThat(List.of(Conditions.eventValueAtLeast(1), Conditions.attackersAtLeast(2), Conditions.attackersExactly(2),
                Conditions.attackedWith(new PermanentTruePredicate()), Conditions.attackersTotalPowerAtLeast(6),
                Conditions.treasureManaSpentToActivate(),
                new AllOf(List.of(Conditions.attackersAtLeast(2), Conditions.eventValueAtLeast(1)))))
                .allMatch(Conditions::isEventFact);
        assertThat(List.of(Conditions.controlsAtLeast(2, new PermanentTruePredicate()), Conditions.nthResolutionThisTurn(2),
                AmountComparison.greaterThan(new XValue(), new CardsInLibrary(CountScope.CONTROLLER)),
                Conditions.spentToCast(ManaColor.RED))).noneMatch(Conditions::isEventFact);
    }

    @Test
    @DisplayName("What was paid for a permanent was fixed as it was cast; the event's value and the board weren't")
    void entryFacts() {
        assertThat(List.of(Conditions.spentToCast(ManaColor.RED), Conditions.additionalCostPaid("{1}{B}"),
                Conditions.snowManaSpentToCast(), Conditions.treasureManaSpentToCast(),
                new NotCondition(Conditions.spentToCast(ManaColor.RED)))).allMatch(EntryFactCondition::isEntryFact);
        assertThat(List.of(Conditions.xAtLeast(5), Conditions.eventValueAtLeast(1),
                Conditions.controlsAtLeast(2, new PermanentTruePredicate()))).noneMatch(EntryFactCondition::isEntryFact);
    }
}
