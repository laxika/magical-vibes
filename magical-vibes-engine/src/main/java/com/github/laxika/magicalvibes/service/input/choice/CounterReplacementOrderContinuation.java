package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutCountersEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The controller of a permanent getting counters picks which of several replacement effects that modify that
 * placement applies next (CR 616.1); the placement goes on once every one is ordered.
 */
@Component
@RequiredArgsConstructor
public class CounterReplacementOrderContinuation
        implements ListChoiceContinuation<ChoiceContext.CounterReplacementOrder> {

    private final PutCountersEffectHandler counterPlacementHandler;

    @Override
    public Set<Class<? extends ChoiceContext.CounterReplacementOrder>> contextTypes() {
        return Set.of(ChoiceContext.CounterReplacementOrder.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.CounterReplacementOrder order,
                          ListAnswer answer) {
        counterPlacementHandler.resolveReplacementOrder(gameData, order, answer.key());
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
