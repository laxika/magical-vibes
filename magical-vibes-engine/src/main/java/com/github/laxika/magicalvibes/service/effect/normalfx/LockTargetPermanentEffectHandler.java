package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.LockTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.target.TargetPredicateEvaluationService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link LockTargetPermanentEffect} by stamping a {@link FloatingContinuousEffect} onto
 * the target creature, or onto each permanent a non-target subject names. The floating effect carries the lock facts (read via
 * {@code PermanentLockEffect} by the combat and ability-activation services) and expires through
 * the standard duration machinery ({@code UNTIL_END_OF_TURN} at cleanup, {@code UNTIL_YOUR_NEXT_TURN}
 * at the ability controller's next turn start).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LockTargetPermanentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final TargetPredicateEvaluationService targetPredicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LockTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LockTargetPermanentEffect lock = (LockTargetPermanentEffect) effect;
        if (!lock.subject().declaresTarget()) {
            for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, lock, lock.subject())) {
                lockOne(gameData, entry, lock, permanent.getId(), false);
            }
            return;
        }
        if (entry.getDeclaredTargetIds().isEmpty()) {
            lockOne(gameData, entry, lock, entry.getTargetId(), true);
            return;
        }
        for (UUID targetId : entry.targetsForEffect(lock)) {
            lockOne(gameData, entry, lock, targetId, true);
        }
    }

    private void lockOne(GameData gameData, StackEntry entry, LockTargetPermanentEffect lock, UUID targetId,
                         boolean judgeDeclaredTarget) {
        if (targetId == null) {
            return;
        }
        if (Duration.WHILE_SOURCE_CONTROLLED.equals(lock.duration())
                || Duration.WHILE_SOURCE_REMAINS.equals(lock.duration())
                || Duration.WHILE_SOURCE_TAPPED.equals(lock.duration())
                || Duration.WHILE_SOURCE_REMAINS_TAPPED.equals(lock.duration())
                || Duration.WHILE_ATTACHED.equals(lock.duration())) {
            UUID sourcePermanentId = entry.getSourcePermanentId();
            Permanent source = sourcePermanentId == null ? null
                    : gameQueryService.findPermanentById(gameData, sourcePermanentId);
            if (source == null) {
                return;
            }
            if (Duration.WHILE_SOURCE_REMAINS_TAPPED.equals(lock.duration()) && !source.isTapped()) {
                return;
            }
            if (Duration.WHILE_SOURCE_CONTROLLED.equals(lock.duration())) {
                UUID sourceController = gameQueryService.findPermanentController(gameData, sourcePermanentId);
                Permanent sourceSnapshot = entry.getSourcePermanentSnapshot();
                if (sourceController == null || !sourceController.equals(entry.getControllerId())
                        || sourceSnapshot != null
                        && source.getControlChangeSequence() != sourceSnapshot.getControlChangeSequence()) {
                    return;
                }
            }
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            log.info("Game {} - lock ability fizzles, target left the battlefield", gameData.id);
            return;
        }
        TargetPredicate declaredTarget = lock.declaredTarget() != null
                ? lock.declaredTarget() : TargetPredicates.creature();
        FilterContext targetContext = FilterContext.of(gameData)
                .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId())
                .withSourceControllerId(entry.getControllerId())
                .withSourcePermanentId(entry.getSourcePermanentId())
                .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot());
        if (judgeDeclaredTarget
                && !targetPredicateEvaluationService.matchesPermanent(declaredTarget, target, targetContext)) {
            return;
        }

        gameData.addFloatingEffect(new FloatingContinuousEffect(
                UUID.randomUUID(), FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getSourcePermanentId(),
                entry.getControllerId(), lock, target.getId(), null, null, lock.duration(), 0));

        gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " " + describe(lock) + "."));
        log.info("Game {} - {} locked ({})", gameData.id, target.getCard().getName(), describe(lock));
    }

    private String describe(LockTargetPermanentEffect lock) {
        String combat;
        if (lock.locksAttacking() && lock.locksBlocking()) {
            combat = "can't attack or block";
        } else if (lock.locksBlocking()) {
            combat = "can't block";
        } else if (lock.locksAttacking()) {
            combat = "can't attack";
        } else {
            combat = null;
        }
        if (!lock.locksActivatedAbilities()) {
            return combat == null ? "is locked" : combat;
        }
        return combat == null
                ? "can't have its activated abilities activated"
                : combat + " and its activated abilities can't be activated";
    }
}
