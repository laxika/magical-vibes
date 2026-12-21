package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A player paying a resolving ability's "remove N counters" cost (a ransom) picks the permanent and kind of the next
 * counter. The asking resolution resumes once the last one is removed (CR 118.12).
 */
@Component
@RequiredArgsConstructor
public class ResolutionCostCounterRemovalContinuation
        implements ListChoiceContinuation<ChoiceContext.ResolutionCostCounterRemoval> {

    private final ResolutionCostPaymentService resolutionCostPaymentService;

    @Override
    public Set<Class<? extends ChoiceContext.ResolutionCostCounterRemoval>> contextTypes() {
        return Set.of(ChoiceContext.ResolutionCostCounterRemoval.class);
    }

    /** Only publishes the state while the next counter is asked. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ResolutionCostCounterRemoval removal,
                          ListAnswer answer) {
        return resolutionCostPaymentService.completeCounterRemoval(gameData, answer.key(), removal)
                ? Epilogue.SBA_MAY_THEN_AUTO_PASS : Epilogue.PUBLISH_STATE;
    }
}
