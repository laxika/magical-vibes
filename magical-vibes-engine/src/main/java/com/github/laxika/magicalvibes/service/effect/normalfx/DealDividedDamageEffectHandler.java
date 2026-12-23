package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;

import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.PlayerRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link DealDividedDamageEffect} for every {@link com.github.laxika.magicalvibes.model.effect.DivisionMode}.
 *
 * <p>CHOSEN reads the controller-announced per-target amounts from {@code StackEntry.damageAssignments}, which a
 * triggered ability announced as it was put on the stack (CR 601.2d, 603.3d); EVEN splits the total evenly
 * across {@code StackEntry.targetIds}; ORDERED assigns the effect's fixed amounts by target order.
 * All three then run the same per-target damage loop that routes through {@link DamageSupport} so
 * prevention, protection and damage-multiplier shields keep working per target.
 */
@Component
@RequiredArgsConstructor
public class DealDividedDamageEffectHandler implements NormalEffectHandlerBean {

    private final DamageSupport damageSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;

    @Autowired
    private AmountEvaluationService amountEvaluationService;
    @Autowired
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired
    private PredicateEvaluationService predicateEvaluationService;
    @Autowired
    private TapUntapSupport tapUntapSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DealDividedDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DealDividedDamageEffect) effect;

        switch (e.mode()) {
            case CHOSEN -> {
                if (e.etbAssignments()) {
                    if (!entry.getDamageAssignments().isEmpty()) {
                        dealToAssignments(gameData, entry, e, entry.getDamageAssignments());
                        return;
                    }
                    // An ability with no target restriction announced its division as it was put on the stack (CR
                    // 603.3d); with none announced it has no target and deals no damage.
                    if (e.targetRestriction() != null) {
                        resolveResolutionTimeAssignments(gameData, entry, e);
                    }
                    return;
                }
                Map<UUID, Integer> assignments = entry.getDamageAssignments();
                if (assignments == null || assignments.isEmpty()) return;
                dealToAssignments(gameData, entry, e, assignments);
            }
            case EVEN -> {
                List<UUID> declaredTargets = entry.getDeclaredTargetIds();
                boolean usesFlatTargets = !declaredTargets.isEmpty();
                if (declaredTargets.isEmpty()) {
                    if (entry.getTargetId() != null) {
                        declaredTargets = List.of(entry.getTargetId());
                    } else {
                        return;
                    }
                }
                List<UUID> legalTargets = new java.util.ArrayList<>();
                for (int i = 0; i < declaredTargets.size(); i++) {
                    if (!usesFlatTargets || entry.isTargetLegal(i)) {
                        legalTargets.add(declaredTargets.get(i));
                    }
                }
                if (legalTargets.isEmpty()) {
                    return;
                }
                int damagePerTarget = entry.getXValue() / legalTargets.size();
                Map<UUID, Integer> assignments = new LinkedHashMap<>();
                for (UUID target : legalTargets) {
                    assignments.put(target, damagePerTarget);
                }
                dealToAssignments(gameData, entry, e, assignments);
            }
            case ORDERED -> {
                List<UUID> targets = entry.getDeclaredTargetIds();
                List<Integer> amounts = e.orderedAmounts();
                Map<UUID, Integer> assignments = new LinkedHashMap<>();
                for (int i = 0; i < Math.min(targets.size(), amounts.size()); i++) {
                    if (entry.isTargetLegal(i)) {
                        assignments.merge(targets.get(i), amounts.get(i), Integer::sum);
                    }
                }
                dealToAssignments(gameData, entry, e, assignments);
            }
        }
    }

    private void resolveResolutionTimeAssignments(GameData gameData, StackEntry entry,
                                                  DealDividedDamageEffect effect) {
        List<UUID> targets = entry.targetsForEffect(effect);
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int total = amountEvaluationService.evaluate(gameData, effect.totalDamage(),
                AmountContext.forStackEntry(entry, source));
        Map<UUID, Integer> assignments = new LinkedHashMap<>();
        for (Map.Entry<UUID, Integer> assignment : gameData.pendingETBDamageAssignments.entrySet()) {
            if (targets.contains(assignment.getKey()) && assignment.getValue() > 0) {
                assignments.put(assignment.getKey(), assignment.getValue());
            }
        }

        UUID pendingTargetId = gameData.pendingDividedDamageTargetId;
        if (pendingTargetId != null) {
            Integer chosen = gameData.chosenXValue;
            gameData.chosenXValue = null;
            gameData.pendingDividedDamageTargetId = null;
            if (chosen == null || !targets.contains(pendingTargetId)) {
                gameData.pendingETBDamageAssignments = assignments;
                return;
            }
            assignments.put(pendingTargetId, chosen);
            gameData.pendingETBDamageAssignments = assignments;
        }

        int assignedTotal = assignments.values().stream().mapToInt(Integer::intValue).sum();
        if (targets.isEmpty() || total <= 0) {
            gameData.pendingETBDamageAssignments = Map.of();
            return;
        }

        if (assignments.keySet().containsAll(targets)) {
            gameData.pendingETBDamageAssignments = Map.of();
            if (assignedTotal == total) {
                dealToAssignments(gameData, entry, effect, assignments);
            }
            return;
        }

        int remainingTargets = (int) targets.stream().filter(id -> !assignments.containsKey(id)).count();
        int remainingDamage = total - assignedTotal;
        if (remainingDamage < remainingTargets) {
            gameData.pendingETBDamageAssignments = Map.of();
            return;
        }

        UUID nextTarget = targets.stream().filter(id -> !assignments.containsKey(id)).findFirst().orElseThrow();
        int min = remainingTargets == 1 ? remainingDamage : 1;
        int max = remainingDamage - remainingTargets + 1;
        gameData.pendingDividedDamageTargetId = nextTarget;
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                entry.getControllerId(), min, max,
                entry.getCard().getName() + "'s ability — Choose damage for the target creature.",
                entry.getCard().getName()));
    }

    private void dealToAssignments(GameData gameData, StackEntry entry, DealDividedDamageEffect e,
                                   Map<UUID, Integer> assignments) {
        for (Map.Entry<UUID, Integer> assignment : assignments.entrySet()) {
            UUID targetId = assignment.getKey();
            if (!entry.isAssignmentTargetLegal(targetId)) continue;

            int rawDamage = assignment.getValue();

            boolean targetIsPlayer = gameData.playerIds.contains(targetId);
            Permanent targetPermanent = targetIsPlayer ? null : gameQueryService.findPermanentById(gameData, targetId);

            if (!targetIsPlayer && targetPermanent == null) continue;

            // Divided damage is "any target" damage (CR 115.4). A permanent that is not a creature,
            // planeswalker or battle at resolution (e.g. an animated land that reverted) is an
            // illegal target and isn't affected (CR 608.2b) — never burn lands.
            if (!targetIsPlayer && !damageSupport.isAnyTargetDamageRecipient(gameData, targetPermanent)) {
                continue;
            }

            if (!targetIsPlayer && e.targetRestriction() != null && predicateEvaluationService != null
                    && !predicateEvaluationService.matchesPermanentPredicate(gameData, targetPermanent,
                    e.targetRestriction())) {
                continue;
            }

            if (targetIsPlayer) {
                damageSupport.dealDamageToPlayer(gameData, entry, targetId, rawDamage);
            } else {
                damageSupport.dealCreatureDamage(gameData, entry, targetPermanent, rawDamage);
            }
        }

        if (e.damagedCreaturesCantBlock() || e.tapDamagedCreatures()) {
            applyToDamagedCreatures(gameData, entry, e);
        }

        if (e.damagedPlayersCantCastNoncreatureSpells()) {
            for (UUID playerId : entry.getPlayersDealtDamageThisResolution()) {
                gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(entry.getCard().getName(),
                        entry.getSourcePermanentId(), entry.getControllerId(),
                        PlayerRestrictionEffect.thisTurn(Subjects.playersDealtDamageThisResolution(),
                                PlayerRestriction.castingNoncreatureSpells()), playerId,
                        Duration.UNTIL_END_OF_TURN));
                gameLogService.append(gameData, GameLog.text(
                        gameData.playerIdToName.get(playerId) + " can't cast noncreature spells this turn."));
            }
        }

        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * "Creatures dealt damage this way can't block this turn", "tap each creature dealt damage this way": the creatures
     * the damage was really dealt to, one a redirection effect sent it to included (CR 614.9).
     */
    private void applyToDamagedCreatures(GameData gameData, StackEntry entry, DealDividedDamageEffect e) {
        for (UUID permanentId : List.copyOf(entry.getPermanentsDealtDamageThisResolution())) {
            Permanent damaged = gameQueryService.findPermanentById(gameData, permanentId);
            if (damaged == null || !gameQueryService.isCreature(gameData, damaged)) continue;
            if (e.damagedCreaturesCantBlock()) {
                gameData.addEffectOnPermanent(entry, new CantBlockEffect(), permanentId, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.cardThen(damaged.getCard(), " can't block this turn."));
            }
            if (e.tapDamagedCreatures() && tapUntapSupport.tapPermanent(gameData, damaged, entry.getControllerId())) {
                gameLogService.append(gameData, GameLog.cardThen(damaged.getCard(), " becomes tapped."));
            }
        }
    }
}
