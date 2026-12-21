package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The controller picks how many counters a capped "put up to N counters" effect puts on its source; the number is
 * handed to the parked resolution as its chosen X.
 */
@Component
public class CappedCounterAmountContinuation
        implements ListChoiceContinuation<ChoiceContext.CappedCounterAmountChoice> {

    @Override
    public Set<Class<? extends ChoiceContext.CappedCounterAmountChoice>> contextTypes() {
        return Set.of(ChoiceContext.CappedCounterAmountChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.CappedCounterAmountChoice choice,
                          ListAnswer answer) {
        gameData.chosenXValue = Integer.parseInt(answer.key());
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
