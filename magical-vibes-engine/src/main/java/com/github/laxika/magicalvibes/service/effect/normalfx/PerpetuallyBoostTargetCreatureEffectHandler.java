package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostTargetCreatureEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Applies a perpetual power/toughness change to targeted creature runtime cards. */
@Component
@RequiredArgsConstructor
public class PerpetuallyBoostTargetCreatureEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallyBoostTargetCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PerpetuallyBoostTargetCreatureEffect boost =
                (PerpetuallyBoostTargetCreatureEffect) effect;
        boolean targeted = boost.subject().declaresTarget();
        List<UUID> targetIds = targeted ? entry.targetsForEffect(effect)
                : subjectResolutionService.permanentIds(gameData, entry, effect, boost.subject());
        if (targeted && targetIds.isEmpty() && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }

        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                continue;
            }

            PerpetualCardPowerToughnessSupport.remember(
                    gameData, target.getOriginalCard(), boost.powerBoost(), boost.toughnessBoost());
        }
    }
}
