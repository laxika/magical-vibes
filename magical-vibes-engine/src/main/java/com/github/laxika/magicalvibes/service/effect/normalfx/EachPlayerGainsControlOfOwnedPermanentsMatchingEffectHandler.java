package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerGainsControlOfOwnedPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Returns matching permanents to their respective owners with permanent control, all at the same time. */
@Component
@RequiredArgsConstructor
public class EachPlayerGainsControlOfOwnedPermanentsMatchingEffectHandler implements NormalEffectHandlerBean {

    private final CreatureControlService creatureControlService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerGainsControlOfOwnedPermanentsMatchingEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var resolvingEffect = (EachPlayerGainsControlOfOwnedPermanentsMatchingEffect) effect;
        List<CreatureControlService.ControlGrant> toReturn = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            UUID ownerId = gameData.defaultControllerOf(permanent.getId());
            if (ownerId != null && needsPermanentControlByOwner(gameData, permanent, ownerId, controllerId)
                    && predicateEvaluationService.matchesPermanentPredicate(
                    permanent, resolvingEffect.filter(), FilterContext.of(gameData)
                            .withSourceControllerId(entry.getControllerId()))) {
                toReturn.add(new CreatureControlService.ControlGrant(permanent, ownerId));
            }
        });

        creatureControlService.applyControlEffects(gameData, toReturn,
                new GainControlOfTargetEffect(Duration.PERMANENT), Duration.PERMANENT, null,
                entry.getCard().getName());
    }

    /**
     * An owner already holding a permanent through a temporary control effect still gains control of it permanently,
     * so the permanent effect outlives the temporary one. One whose newest control effect already gives it to its
     * owner permanently, or that has none, needs no new effect.
     */
    private boolean needsPermanentControlByOwner(GameData gameData, Permanent permanent, UUID ownerId,
                                                 UUID controllerId) {
        if (!ownerId.equals(controllerId)) {
            return true;
        }
        FloatingContinuousEffect newest = gameData.newestControlEffectFor(permanent.getId());
        return newest != null && !(Duration.PERMANENT.equals(newest.duration())
                && ownerId.equals(gameData.resolveControlEffectController(newest)));
    }
}
