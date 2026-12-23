package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.BoostByOtherCreaturesWithSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scoped form of {@link BoostByOtherCreaturesWithSameNameEffect}: a continuous effect of its source that
 * boosts each creature in scope by the number of other creatures with that creature's name. The
 * self-only form is handled by {@link BoostByOtherCreaturesWithSameNameSelfEffectHandler}.
 */
@Component
@RequiredArgsConstructor
public class BoostByOtherCreaturesWithSameNameScopedEffectHandler implements StaticEffectHandlerBean {

    private final StaticEffectSupport support;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BoostByOtherCreaturesWithSameNameEffect.class;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        var boost = (BoostByOtherCreaturesWithSameNameEffect) effect;
        if (boost.subject() == null || !support.namesBeyondSource(context, boost.subject(), boost.filter())) {
            return;
        }
        Permanent boosted = context.target();
        List<String> names = BoostByOtherCreaturesWithSameNameSelfEffectHandler.sameNameCheckNames(boosted);
        boolean hasAnimateArtifacts = support.hasAnimateArtifactEffect(context.gameData());

        final int[] count = {0};
        context.gameData().forEachPermanent((playerId, permanent) -> {
            if (permanent.getId().equals(boosted.getId())) return;
            if (boost.onlyControlled() && !playerId.equals(context.sourceControllerId())) return;
            if (!support.isEffectivelyCreature(context.gameData(), permanent, hasAnimateArtifacts)) return;
            if (!CardNames.share(names, BoostByOtherCreaturesWithSameNameSelfEffectHandler.sameNameCheckNames(permanent))) {
                return;
            }
            count[0]++;
        });

        accumulator.addPower(count[0] * boost.powerPerCreature());
        accumulator.addToughness(count[0] * boost.toughnessPerCreature());
    }
}
