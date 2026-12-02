package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PlaneswalkEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Planeswalks to the top card of the planar deck, or to the planar deck's cards the effect names, all at once, by the
 * planar controller (CR 701.31a).
 */
@Component
@RequiredArgsConstructor
public class PlaneswalkEffectHandler implements NormalEffectHandlerBean {
    private final PlanechaseService planechase;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() { return PlaneswalkEffect.class; }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var planeswalk = (PlaneswalkEffect) effect;
        if (planeswalk.to() == null) {
            planechase.planeswalk(gameData);
            return;
        }
        if (gameData.planechase == null) {
            return;
        }
        planechase.planeswalkTo(gameData, subjectResolutionService.cards(gameData, entry, effect, planeswalk.to()),
                planeswalk.departing(), gameData.planechase.controllerId != null
                        ? gameData.planechase.controllerId : entry.getControllerId());
    }
}
