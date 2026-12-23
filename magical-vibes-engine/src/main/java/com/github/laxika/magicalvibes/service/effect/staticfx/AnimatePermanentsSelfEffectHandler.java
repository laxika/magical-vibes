package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.springframework.stereotype.Component;

/**
 * Applies a static animation of a group ("Forests you control are 1/1 green Elf creatures") to its own source while
 * the group includes it (CR 611.3a). A {@code source()} subject is left to
 * {@link StaticEffectSupport#applySelfOnlyConditionalStaticEffect}.
 */
@Component
public class AnimatePermanentsSelfEffectHandler extends AnimatePermanentsEffectHandler {

    public AnimatePermanentsSelfEffectHandler(AmountEvaluationService amountEvaluationService,
                                              StaticEffectSupport support) {
        super(amountEvaluationService, support);
    }

    @Override
    public boolean selfOnly() {
        return true;
    }
}
