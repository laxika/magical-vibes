package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A player whose several permanents an "exile each target permanent, then its controller reveals until a card that
 * shares a card type" effect exiled picks whose replacement is revealed next. The pick is written into the paused
 * effect, which resolves again with it.
 */
@Component
public class PermanentReplacementOrderContinuation
        implements ListChoiceContinuation<ChoiceContext.PermanentReplacementOrder> {

    @Override
    public Set<Class<? extends ChoiceContext.PermanentReplacementOrder>> contextTypes() {
        return Set.of(ChoiceContext.PermanentReplacementOrder.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.PermanentReplacementOrder order,
                          ListAnswer answer) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        int index = gameData.pendingEffectResolutionIndex;
        var effect = (ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect)
                entry.getEffectsToResolve().get(index);
        entry.replaceEffectToResolve(index, new ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect(
                effect.remaining(), order.permanentIds().get(answer.index())));
        gameData.rerunCurrentEffectAfterInteraction = false;
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
