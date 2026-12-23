package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.FinishGraveyardReturnEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Gives a returned card the rest of its return once the choice about how it enters was answered. */
@Component
@RequiredArgsConstructor
public class FinishGraveyardReturnEffectHandler implements NormalEffectHandlerBean {

    private final GraveyardReturnSupport graveyardReturnSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return FinishGraveyardReturnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        graveyardReturnSupport.finishReturn(gameData, entry, (FinishGraveyardReturnEffect) effect);
    }
}
