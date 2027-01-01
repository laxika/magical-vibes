package com.github.laxika.magicalvibes.service.input.choice;

import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import java.util.Map;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import org.springframework.stereotype.Component;

import java.util.Set;

/** The controller picks how many counters a capped "put up to N counters" effect puts on its source, which puts them. */
@Component
@RequiredArgsConstructor
public class CappedCounterAmountContinuation
        implements ListChoiceContinuation<ChoiceContext.CappedCounterAmountChoice> {

    private final GameQueryService gameQueryService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends ChoiceContext.CappedCounterAmountChoice>> contextTypes() {
        return Set.of(ChoiceContext.CappedCounterAmountChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.CappedCounterAmountChoice choice,
                          ListAnswer answer) {
        int count = Integer.parseInt(answer.key());
        Permanent permanent = gameQueryService.findPermanentById(gameData, choice.permanentId());
        if (count > 0 && permanent != null) {
            CounterType type = choice.counterType();
            permanent.setCounterCount(type, permanent.getCounterCount(type) + count);
            permanentCounterSupport.announceCountersPut(gameData, permanent, Map.of(type, count), player.getId());
            gameLogService.append(gameData, GameLog.builder().card(permanent.getCard())
                    .text(" gets " + count + " counter(s).").build());
        }
        return Epilogue.FINISH;
    }
}
