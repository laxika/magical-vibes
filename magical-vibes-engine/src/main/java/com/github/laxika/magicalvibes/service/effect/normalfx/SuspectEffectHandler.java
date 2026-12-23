package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SuspectEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Suspects each creature the subject names; a {@link StepKind#SUSPECT} step recording the creatures that became
 * suspected and their controllers. One already suspected can't become suspected again (CR 701.60d) and is not
 * recorded, nor is one that can't become suspected.
 */
@Component
@RequiredArgsConstructor
public class SuspectEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SuspectEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        SuspectEffect suspect = (SuspectEffect) effect;
        List<UUID> targetIds = subjectResolutionService.permanents(gameData, entry, effect, suspect.subject())
                .stream().map(Permanent::getId).toList();

        List<UUID> suspectedIds = new ArrayList<>();
        List<UUID> controllers = new ArrayList<>();
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null || !gameQueryService.isCreature(gameData, target)) {
                continue;
            }
            if (target.isSuspected() || gameQueryService.cantBecomeSuspected(gameData, target)) {
                continue;
            }
            target.becomeSuspected(gameData.nextTimestamp());
            gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " is suspected."));
            suspectedIds.add(targetId);
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (controllerId != null && !controllers.contains(controllerId)) {
                controllers.add(controllerId);
            }
        }
        entry.recordStep(StepKind.SUSPECT, StepOutcome.ofObjects(suspectedIds, controllers));
    }
}
