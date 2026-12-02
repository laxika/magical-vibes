package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChaosEnsuesEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Chaos ensues on the face-up planar cards, or on the planar cards the effect names (CR 311.7). */
@Component
@RequiredArgsConstructor
public class ChaosEnsuesEffectHandler implements NormalEffectHandlerBean {
    private final PlanechaseService planechase;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() { return ChaosEnsuesEffect.class; }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var chaos = (ChaosEnsuesEffect) effect;
        if (chaos.on() == null) {
            planechase.chaos(gameData);
            return;
        }
        if (gameData.planechase == null) {
            return;
        }
        planechase.chaosOn(gameData, subjectResolutionService.cards(gameData, entry, effect, chaos.on()),
                gameData.planechase.controllerId != null
                        ? gameData.planechase.controllerId : entry.getControllerId());
    }
}
