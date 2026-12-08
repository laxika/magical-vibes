package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link GoadTargetCreatureUntilNextTurnEffect}: one floating combat requirement for each creature its target or
 * subject names, for the effect's duration, the source permanent kept for a "while this remains" duration; records
 * {@link StepKind#GOAD}. A creature its controller already goaded for that duration is left alone and not recorded
 * (CR 701.15d).
 */
@Component
@RequiredArgsConstructor
public class GoadTargetCreatureUntilNextTurnEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final DurationClock durationClock;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GoadTargetCreatureUntilNextTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var goad = (GoadTargetCreatureUntilNextTurnEffect) effect;
        List<UUID> targetIds;
        PermanentSubject goaded = goad.goaded();
        if (goaded != null) {
            targetIds = subjectResolutionService.permanentIds(gameData, entry, effect, goaded);
        } else {
            targetIds = entry.targetsForEffect(effect);
            if (targetIds.isEmpty() && entry.getTargetId() != null) {
                targetIds = List.of(entry.getTargetId());
            }
        }

        entry.recordStep(StepKind.GOAD, StepOutcome.NONE);
        boolean whileSource = goad.duration().asLongAs() != null;
        if (whileSource && entry.getSourcePermanentId() == null) {
            return;
        }
        // "For as long as they control it" follows the player named now, while the goading player stays you.
        Duration duration = subjectResolutionService.lockDuration(gameData, entry, goad, goad.duration());
        if (duration == null) {
            return;
        }
        List<UUID> goadedIds = new ArrayList<>();
        List<UUID> controllers = new ArrayList<>();
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null || !gameQueryService.isCreature(gameData, target)) {
                continue;
            }
            UUID sourceId = whileSource ? entry.getSourcePermanentId() : null;
            // A duration that already ended as the goad would begin does nothing (CR 611.2b).
            if (!durationClock.beginsAnchored(gameData, entry, goad, duration, targetId)
                    || alreadyGoadedThisWay(gameData, targetId, entry.getControllerId(), sourceId, duration)) {
                continue;
            }
            gameData.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), FaceDownVisibility.ref(gameData, entry).renderPublic(),
                    sourceId, entry.getControllerId(),
                    effect, targetId, null, null, duration, 0));
            goadedIds.add(targetId);
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (controllerId != null) {
                controllers.add(controllerId);
            }
        }
        entry.recordStep(StepKind.GOAD, StepOutcome.ofObjects(goadedIds, controllers));
    }

    /**
     * Whether {@code controllerId} already goaded the creature for as long as this goad would last: goading it again
     * has no effect (CR 701.15d), so it isn't goaded this way.
     */
    private static boolean alreadyGoadedThisWay(GameData gameData, UUID creatureId, UUID controllerId, UUID sourceId,
                                                Duration duration) {
        synchronized (gameData.floatingEffects) {
            return gameData.floatingEffects.stream().anyMatch(floating ->
                    floating.effect() instanceof GoadTargetCreatureUntilNextTurnEffect
                            && creatureId.equals(floating.affectedPermanentId())
                            && controllerId.equals(floating.controllerId())
                            && duration.equals(floating.duration())
                            && java.util.Objects.equals(sourceId, floating.sourcePermanentId()));
        }
    }
}
