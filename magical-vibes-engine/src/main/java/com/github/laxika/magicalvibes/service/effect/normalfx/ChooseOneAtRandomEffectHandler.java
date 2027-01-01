package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtRandomEffect;
import org.springframework.stereotype.Component;


/** Resolves a random modal when it is used as an ordinary stack effect: what the mode says are the next steps. */
@Component
public class ChooseOneAtRandomEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOneAtRandomEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ChooseOneAtRandomEffect randomEffect = (ChooseOneAtRandomEffect) effect;
        var option = gameData.random.pick(randomEffect.options());
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), option.effectsForSelection(), false);
    }
}
