package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A cumulative-upkeep payment of counters on an opponent's creatures picks one creature at a time; the counters go on
 * together after the last pick, which ends with {@link Epilogue#FINISH}. A pick that asks for the next creature ends
 * with that prompt.
 */
@Component
@RequiredArgsConstructor
public class PlaceCountersOnChosenContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext.OpponentCreatureCounterPlacement> {

    private final ResolutionCostPaymentService resolutionCostPaymentService;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext.OpponentCreatureCounterPlacement>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.OpponentCreatureCounterPlacement.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player,
                          MultiPermanentChoiceContext.OpponentCreatureCounterPlacement context,
                          List<UUID> permanentIds) {
        if (!resolutionCostPaymentService.completeOpponentCreatureCounterPick(gameData, permanentIds, context)) {
            return Epilogue.NONE;
        }
        // The permanent's controller may be ordering the counter replacements (CR 616.1).
        return gameData.interaction.isAwaitingInput() ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
    }
}
