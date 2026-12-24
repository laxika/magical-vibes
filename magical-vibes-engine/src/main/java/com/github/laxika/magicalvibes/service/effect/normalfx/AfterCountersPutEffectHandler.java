package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** Hands the rest of an effect that put counters to that effect's own handler ({@link GoesOnAfterCounters}). */
@Component
public class AfterCountersPutEffectHandler implements NormalEffectHandlerBean {

    private final EffectHandlerRegistry registry;

    public AfterCountersPutEffectHandler(@Lazy EffectHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AfterCountersPutEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        AfterCountersPutEffect step = (AfterCountersPutEffect) effect;
        if (registry.getHandler(step.effect()) instanceof GoesOnAfterCounters handler) {
            handler.goOnAfterCounters(gameData, entry, step);
        } else {
            throw new IllegalStateException("Nothing goes on after the counters of " + step.effect());
        }
    }
}
