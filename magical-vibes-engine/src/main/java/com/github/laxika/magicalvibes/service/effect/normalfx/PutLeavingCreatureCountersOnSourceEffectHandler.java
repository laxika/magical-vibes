package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutLeavingCreatureCountersOnSourceEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


/** Resolves the snapshot of counters collected from a creature that left the battlefield. */
@Component
@RequiredArgsConstructor
public class PutLeavingCreatureCountersOnSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutLeavingCreatureCountersOnSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            return;
        }

        simultaneousCounterSupport.put(gameData, entry, entry.triggeringPermanentCounters().entrySet().stream()
                .filter(counter -> counter.getValue() > 0)
                .map(counter -> new ChoiceContext.PlannedCounters(source.getId(), counter.getKey(), counter.getValue(),
                        entry.getControllerId()))
                .toList());
    }
}
