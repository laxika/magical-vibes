package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.BoostByOtherCreaturesWithSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BoostByOtherCreaturesWithSameNameSelfEffectHandler implements StaticEffectHandlerBean {

    private final StaticEffectSupport support;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BoostByOtherCreaturesWithSameNameEffect.class;
    }

    @Override
    public boolean selfOnly() {
        return true;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        var boost = (BoostByOtherCreaturesWithSameNameEffect) effect;
        if (boost.subject() != null) {
            return;
        }
        GameData gameData = context.gameData();
        List<String> sourceNames = sameNameCheckNames(context.source());
        boolean hasAnimateArtifacts = support.hasAnimateArtifactEffect(gameData);

        final int[] count = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.getId().equals(context.sourceId())) return;
            if (boost.onlyControlled() && !playerId.equals(context.sourceControllerId())) return;
            if (!support.isEffectivelyCreature(gameData, permanent, hasAnimateArtifacts)) return;
            if (!CardNames.share(sourceNames, sameNameCheckNames(permanent))) return;
            count[0]++;
        });

        accumulator.addPower(count[0] * boost.powerPerCreature());
        accumulator.addToughness(count[0] * boost.toughnessPerCreature());
    }

    /** The names of {@code permanent} in the layers applied so far; none while face down with no name set. */
    static List<String> sameNameCheckNames(Permanent permanent) {
        CharacteristicState activeState = LayerSystemService.activeStateFor(permanent.getId());
        return GameQueryService.namesOf(permanent, activeState != null ? activeState.getName()
                : permanent.isFaceDown() ? null : permanent.getCard().getName());
    }
}
