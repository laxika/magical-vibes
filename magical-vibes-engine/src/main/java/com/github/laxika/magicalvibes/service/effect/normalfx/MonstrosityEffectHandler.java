package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MonstrosityEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonstrosityEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;
    private final PermanentCounterSupport permanentCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MonstrosityEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        if (entry.getSourcePermanentId() == null) {
            return;
        }

        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null || source.isMonstrous()) {
            return;
        }

        var monstrosity = (MonstrosityEffect) effect;
        int amount = amountEvaluationService.evaluate(gameData, monstrosity.amount(),
                AmountContext.forStackEntry(entry, source));
        permanentCounterSupport.placeCounterOnPermanentForPlayer(gameData, entry, source,
                CounterType.PLUS_ONE_PLUS_ONE, amount, entry.getControllerId());
        gameLogService.append(gameData, GameLog.cardThen(source.getCard(), " becomes monstrous."));
        log.info("Game {} - {} becomes monstrous", gameData.id, source.getCard().getName());
        source.setMonstrous(true);

        var controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        if (controllerId != null) {
            gameData.rulesEvents.occur(CounterChangeEvent.of(CounterChangeEvent.Kind.MONSTROUS, source, controllerId,
                    null, entry.getXValue()));
        }
    }
}
