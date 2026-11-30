package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterSourceControlLossSacrificeTriggerEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves {@link RegisterSourceControlLossSacrificeTriggerEffect}: links the subject's permanents to the source for
 * the control-loss sacrifice of the ability's controller, only while the source is still on the battlefield. The watch
 * starts from the source's current controller: when the ability's controller no longer controls the source as it
 * resolves, they sacrifice only after they regain control of it and lose it once more (Seraph's ruling).
 */
@Component
@RequiredArgsConstructor
public class RegisterSourceControlLossSacrificeTriggerEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterSourceControlLossSacrificeTriggerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RegisterSourceControlLossSacrificeTriggerEffect) effect;
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null || gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            return;
        }
        List<Permanent> linked = subjectResolutionService.permanents(gameData, entry, e, e.subject());
        if (linked.isEmpty()) {
            return;
        }
        for (Permanent permanent : linked) {
            gameData.seraphReturnedCreatures
                    .computeIfAbsent(sourcePermanentId, k -> ConcurrentHashMap.newKeySet())
                    .add(permanent.getId());
        }
        gameData.seraphControlWatch.putIfAbsent(sourcePermanentId,
                gameQueryService.findPermanentController(gameData, sourcePermanentId));
        gameData.seraphLinkedController.putIfAbsent(sourcePermanentId, entry.getControllerId());
    }
}
