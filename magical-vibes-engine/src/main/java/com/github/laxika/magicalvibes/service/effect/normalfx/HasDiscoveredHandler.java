package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.stereotype.Component;

/** Resolves {@link DiscoverEffect.HasDiscovered}: the player has discovered, even if nothing was exiled (CR 701.57b). */
@Component
public class HasDiscoveredHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscoverEffect.HasDiscovered.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ActionEvents.discovered(gameData, entry.getControllerId(), ((DiscoverEffect.HasDiscovered) effect).n());
    }
}
