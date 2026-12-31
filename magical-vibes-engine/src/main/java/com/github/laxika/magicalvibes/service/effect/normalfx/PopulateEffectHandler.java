package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PopulateEffect;
import org.springframework.stereotype.Component;

/** Populate (CR 701.36a): the choice of a creature token and its copy ({@link PopulateEffect#followingSteps}) come next. */
@Component
public class PopulateEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PopulateEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), ((PopulateEffect) effect).followingSteps(), false);
    }
}
