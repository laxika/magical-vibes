package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link DeclareTargetEffect}: nothing happens. The target it declared was chosen as the spell or ability was
 * put on the stack and checked as it began to resolve (CR 608.2b); the steps beside it act on what the target leads to.
 */
@Component
public class DeclareTargetEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DeclareTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
    }
}
