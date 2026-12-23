package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AddAnotherCounterOfEachKindToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AddAnotherCounterOfEachKindToTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AddAnotherCounterOfEachKindToTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> targetIds = entry.targetsForEffect(effect);
        UUID targetId = !targetIds.isEmpty() ? targetIds.getFirst() : entry.getTargetId();
        if (targetId == null) {
            return;
        }

        List<ChoiceContext.PlannedCounters> counters = new ArrayList<>();
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        if (permanent != null) {
            for (CounterType kind : PermanentCounterSupport.counterKindsOn(permanent)) {
                counters.add(new ChoiceContext.PlannedCounters(targetId, kind, 1, entry.getControllerId()));
            }
        } else if (gameData.playerIdToName.containsKey(targetId)) {
            for (PlayerCounterType kind : PlayerCounterType.values()) {
                if (gameData.playerCounterCount(targetId, kind) > 0) {
                    counters.add(ChoiceContext.PlannedCounters.onPlayer(targetId, kind, 1, entry.getControllerId()));
                }
            }
        }
        simultaneousCounterSupport.put(gameData, entry, counters);
    }
}
