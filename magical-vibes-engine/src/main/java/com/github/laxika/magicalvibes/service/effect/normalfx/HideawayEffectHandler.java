package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.HideawayEffect;
import org.springframework.stereotype.Component;

/** Resolves {@link HideawayEffect} by putting its steps in its place. */
@Component
public class HideawayEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return HideawayEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), ((HideawayEffect) effect).steps(), false);
    }
}
