package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EvolveEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class EvolveEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EvolveEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source != null) {
            // It evolves when one or more +1/+1 counters are put on it by its evolve ability (CR 702.100b).
            simultaneousCounterSupport.putOnThen(gameData, entry, source, CounterType.PLUS_ONE_PLUS_ONE, 1,
                    CounterChangeEvent.Kind.EVOLVED);
        }
    }
}
