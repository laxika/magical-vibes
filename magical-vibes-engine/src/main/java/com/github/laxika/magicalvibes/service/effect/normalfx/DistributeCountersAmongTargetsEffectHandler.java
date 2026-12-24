package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.ArrayList;
import java.util.Collections;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Resolves {@link DistributeCountersAmongTargetsEffect} for both division modes.
 *
 * <p>EVEN splits {@code total} evenly across the effect's chosen target group and places
 * {@code floor(total / targetCount)} counters on each surviving target; CHOSEN reads the
 * controller-announced per-target amounts from {@code StackEntry.damageAssignments}. The counters are
 * put at once ({@link SimultaneousCounterSupport}), unless each is an instruction of its own; the delayed
 * removal is made once they are on.
 */
@Component
@RequiredArgsConstructor
public class DistributeCountersAmongTargetsEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCounters {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DistributeCountersAmongTargetsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DistributeCountersAmongTargetsEffect) effect;

        applyAssignments(gameData, entry, e, assignments(gameData, entry, e));
    }

    private Map<UUID, Integer> assignments(GameData gameData, StackEntry entry,
                                           DistributeCountersAmongTargetsEffect e) {
        if (e.etbAssignments()) {
            return entry.getDamageAssignments();
        }
        return e.mode() == DivisionMode.CHOSEN ? chosenAssignments(entry) : evenAssignments(gameData, entry, e);
    }

    private void applyAssignments(
            GameData gameData,
            StackEntry entry,
            DistributeCountersAmongTargetsEffect e,
            Map<UUID, Integer> assignments) {
        List<UUID> boundTargets = entry.targetsForBoundEffectGroup(e);
        List<ChoiceContext.PlannedCounters> placements = new ArrayList<>();
        for (Map.Entry<UUID, Integer> assignment : assignments.entrySet()) {
            if (boundTargets != null && !entry.isTargetIdsFromAssignments()
                    && (!boundTargets.contains(assignment.getKey())
                            || !entry.isAssignmentTargetLegal(assignment.getKey()))) {
                continue;
            }
            Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
            if (target == null) {
                continue; // Partially resolves — skip targets that left the battlefield.
            }
            // An announced target that is no longer a creature at resolution is illegal and isn't
            // affected (CR 608.2b) — never put the counters on an animated land that reverted.
            if (assignment.getValue() == null || assignment.getValue() <= 0) {
                continue;
            }
            if (!isLegalTarget(gameData, entry, e, target)) {
                continue;
            }
            if (e.targetRestriction() != null
                    && !predicateEvaluationService.matchesPermanentPredicate(
                    target, e.targetRestriction(), FilterContext.of(gameData)
                            .withSourceControllerId(entry.getControllerId()))) {
                continue;
            }
            placements.add(new ChoiceContext.PlannedCounters(target.getId(), e.counterType(), assignment.getValue(),
                    entry.getControllerId()));
        }
        if (e.separateInstructions()) {
            // Each counter is a placement of its own, whose replacements apply to it alone.
            List<CardEffect> steps = new ArrayList<>();
            for (ChoiceContext.PlannedCounters placement : placements) {
                steps.addAll(Collections.nCopies(placement.count(),
                        new PutCountersEffect(Subjects.named(placement.recipientId()), e.counterType(), 1)));
            }
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
        } else if (e.removeAtNextCleanup() || e.removeAtNextEndStep()) {
            simultaneousCounterSupport.putThenGoOn(gameData, entry, placements, e);
        } else {
            simultaneousCounterSupport.put(gameData, entry, placements);
        }
    }

    /** Makes the delayed triggers that remove the counters put on each target. */
    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        var e = (DistributeCountersAmongTargetsEffect) step.effect();
        Map<UUID, Integer> assignments = assignments(gameData, entry, e);
        step.counters().forEach((targetId, placed) -> {
            if (e.removeAtNextCleanup()) {
                gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                        Triggers.cleanup(), entry.getControllerId(), entry.getCard(), entry.getSourcePermanentId(),
                        targetId, RemoveCountersEffect.fromTarget(e.counterType(), placed)));
            }
            if (e.removeAtNextEndStep()) {
                // The removal amount is the amount assigned to this target, not the number placed, so a
                // doubled placement still removes only the assigned counters.
                gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                        Triggers.endStep(ActivePlayer.ANY), entry.getControllerId(), entry.getCard(),
                        entry.getSourcePermanentId(), targetId,
                        RemoveCountersEffect.fromTarget(e.counterType(), assignments.get(targetId))));
            }
        });
    }

    private boolean isLegalTarget(GameData gameData, StackEntry entry,
                                  DistributeCountersAmongTargetsEffect effect, Permanent target) {
        if (effect.targetRestriction() == null) {
            return gameQueryService.isCreature(gameData, target);
        }
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        FilterContext context = new FilterContext(
                gameData, entry.getCard().getId(), entry.getControllerId(), null,
                source, entry.getSourcePermanentId());
        return predicateEvaluationService.matchesPermanentPredicate(
                target, effect.targetRestriction(), context);
    }

    private Map<UUID, Integer> chosenAssignments(StackEntry entry) {
        Map<UUID, Integer> announced = entry.getDamageAssignments();
        if (announced == null || announced.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Integer> assignments = new LinkedHashMap<>();
        for (Map.Entry<UUID, Integer> assignment : announced.entrySet()) {
            if (entry.isAssignmentTargetLegal(assignment.getKey())) {
                assignments.put(assignment.getKey(), assignment.getValue());
            }
        }
        return assignments;
    }

    private Map<UUID, Integer> evenAssignments(
            GameData gameData, StackEntry entry, DistributeCountersAmongTargetsEffect e) {
        List<UUID> targetIds = entry.targetsForEffect(e);
        if (targetIds.isEmpty()) {
            return Map.of();
        }
        int total = amountEvaluationService.evaluate(gameData, e.total(),
                AmountContext.forStackEntry(entry, null));
        StackEntry declaredEntry = new StackEntry(entry);
        declaredEntry.setDeclaredTargetIds(entry.getDeclaredTargetIds());
        int declaredCount = declaredEntry.targetsForEffect(e).size();
        int countPerTarget = declaredCount == 0 ? 0 : total / declaredCount;
        if (countPerTarget <= 0) {
            return Map.of();
        }
        Map<UUID, Integer> assignments = new LinkedHashMap<>();
        for (UUID targetId : targetIds) {
            assignments.put(targetId, countPerTarget);
        }
        return assignments;
    }
}
