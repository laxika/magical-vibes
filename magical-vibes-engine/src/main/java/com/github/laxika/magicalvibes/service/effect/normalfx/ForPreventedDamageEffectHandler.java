package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ForPreventedDamageEffect;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Reads the damage a prevention effect prevented and makes what it does for it the ability's next instructions. */
@Component
@RequiredArgsConstructor
public class ForPreventedDamageEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ForPreventedDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var later = (ForPreventedDamageEffect) effect;
        Integer prevented = gameData.damagePreventedForLater.remove(later.preventionId());
        if (prevented != null) {
            entry.setEventValue(prevented);
            entry.setTriggeringPermanentId(entry.getTargetId());
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, later.effects());
        }
    }
}
