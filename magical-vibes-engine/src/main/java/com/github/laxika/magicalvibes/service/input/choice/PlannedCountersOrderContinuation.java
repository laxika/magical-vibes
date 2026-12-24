package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlannedCounterReplacementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The controller of a permanent getting some of the counters put at once picks which of the replacement effects that
 * modify them applies next (CR 616.1); once every order is chosen the counters are put and what they were for goes on.
 */
@Component
@RequiredArgsConstructor
public class PlannedCountersOrderContinuation implements ListChoiceContinuation<ChoiceContext.PlannedCountersOrder> {

    private final PlannedCounterReplacementSupport plannedCounterReplacementSupport;
    private final ProliferateContinuation proliferateContinuation;
    private final CounterChoiceContinuation counterChoiceContinuation;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Set<Class<? extends ChoiceContext.PlannedCountersOrder>> contextTypes() {
        return Set.of(ChoiceContext.PlannedCountersOrder.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.PlannedCountersOrder order,
                          ListAnswer answer) {
        Optional<List<ChoiceContext.PlannedCounters>> counters =
                plannedCounterReplacementSupport.resolveOrder(gameData, order, answer.key());
        if (counters.isEmpty()) {
            return Epilogue.PUBLISH_STATE;
        }
        return switch (order.then()) {
            case ChoiceContext.AfterPlannedCounters.Proliferate proliferate ->
                    proliferateContinuation.putCountersAndGoOn(gameData, proliferate, counters.get());
            case ChoiceContext.AfterPlannedCounters.Resolution resolution -> {
                simultaneousCounterSupport.putReplaced(gameData, resolution, counters.get());
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case ChoiceContext.AfterPlannedCounters.NextCounterChoice choice -> {
                simultaneousCounterSupport.putReplaced(gameData, choice.entry(), counters.get());
                yield counterChoiceContinuation.askNext(gameData, choice.answered());
            }
        };
    }
}
