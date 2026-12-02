package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GrantColorSelfEffectHandler implements StaticEffectHandlerBean {

    private final StaticEffectSupport support;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantColorEffect.class;
    }

    @Override
    public boolean selfOnly() {
        return true;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        var grant = (GrantColorEffect) effect;
        boolean matches = support.names(context, grant.subject(), grant.filter());
        if (matches && grant.isColorless()) {
            accumulator.setColorOverriding(true);
            return;
        }
        CardColor color = grant.ofChosenColor() ? context.source().getChosenColor() : grant.color();
        if (matches && color != null) {
            accumulator.addGrantedColor(color);
            if (grant.overriding()) {
                accumulator.setColorOverriding(true);
            }
        }
    }
}
