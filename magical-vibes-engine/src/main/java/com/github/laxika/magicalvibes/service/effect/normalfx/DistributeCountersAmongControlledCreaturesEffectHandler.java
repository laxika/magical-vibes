package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongControlledCreaturesEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves a non-targeting counter distribution by prompting for each controlled creature in
 * battlefield order. Choosing zero leaves a creature out of the distribution; the last available
 * creature must receive the remaining counters so the complete total is distributed.
 */
@Component
@RequiredArgsConstructor
public class DistributeCountersAmongControlledCreaturesEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DistributeCountersAmongControlledCreaturesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DistributeCountersAmongControlledCreaturesEffect) effect;
        List<Permanent> creatures;
        if (e.targetsPlayer()) {
            List<UUID> boundTargets = entry.targetsForBoundEffectGroup(effect);
            UUID playerId = boundTargets == null ? entry.getTargetId()
                    : boundTargets.stream().findFirst().orElse(null);
            FilterContext context = FilterContext.of(gameData).withSourceControllerId(entry.getControllerId());
            creatures = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(permanent -> e.permanentFilter() == null
                            ? gameQueryService.isCreature(gameData, permanent)
                            : predicateEvaluationService.matchesPermanentPredicate(
                                    permanent, e.permanentFilter(), context))
                    .toList();
        } else {
            creatures = eligibleCreatures(gameData, entry.getControllerId(), e.permanentFilter());
        }
        int total = amountEvaluationService.evaluate(gameData, e.total(),
                AmountContext.forStackEntry(entry, null));

        Map<UUID, Integer> assignments = new LinkedHashMap<>(gameData.pendingETBDamageAssignments);
        UUID pendingCreatureId = gameData.pendingDividedDamageTargetId;
        if (pendingCreatureId != null) {
            Integer chosen = gameData.chosenXValue;
            gameData.chosenXValue = null;
            gameData.pendingDividedDamageTargetId = null;
            if (chosen != null) {
                assignments.put(pendingCreatureId, chosen);
            }
        }

        if (total <= 0 || creatures.isEmpty()) {
            clearState(gameData);
            return;
        }

        int assigned = assignedCounters(assignments);
        int remaining = Math.max(0, total - assigned);
        if (remaining > 0) {
            Permanent nextCreature = nextUnassigned(creatures, assignments);
            if (nextCreature != null) {
                int remainingCreatures = (int) creatures.stream()
                        .filter(creature -> !assignments.containsKey(creature.getId()))
                        .count();
                int minimum = remainingCreatures == 1 ? remaining : 0;
                gameData.pendingETBDamageAssignments = assignments;
                gameData.pendingDividedDamageTargetId = nextCreature.getId();
                GameText.ObjectRef source = FaceDownVisibility.ref(gameData, entry);
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                        entry.getControllerId(), minimum, remaining,
                        GameText.builder().ref(source).text(" — Choose how many counters to put on ")
                                .ref(FaceDownVisibility.ref(gameData, nextCreature)).text(".").build(),
                        GameText.of(source)));
                return;
            }
        }

        simultaneousCounterSupport.put(gameData, entry, creatures.stream()
                .filter(creature -> assignments.getOrDefault(creature.getId(), 0) > 0)
                .map(creature -> new ChoiceContext.PlannedCounters(creature.getId(), e.counterType(),
                        assignments.get(creature.getId()), entry.getControllerId()))
                .toList());
        clearState(gameData);
    }

    private List<Permanent> eligibleCreatures(GameData gameData, UUID controllerId,
                                               PermanentPredicate filter) {
        if (filter == null) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
            if (battlefield == null) {
                return List.of();
            }
            return battlefield.stream()
                    .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                    .toList();
        }

        FilterContext context = FilterContext.of(gameData).withSourceControllerId(controllerId);
        List<Permanent> eligible = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (gameQueryService.isCreature(gameData, permanent)
                        && predicateEvaluationService.matchesPermanentPredicate(permanent, filter, context)) {
                    eligible.add(permanent);
                }
            }
        }
        return eligible;
    }

    private Permanent nextUnassigned(List<Permanent> creatures, Map<UUID, Integer> assignments) {
        return creatures.stream()
                .filter(creature -> !assignments.containsKey(creature.getId()))
                .findFirst()
                .orElse(null);
    }

    private int assignedCounters(Map<UUID, Integer> assignments) {
        return assignments.values().stream()
                .filter(amount -> amount != null && amount > 0)
                .mapToInt(Integer::intValue)
                .sum();
    }

    private void clearState(GameData gameData) {
        gameData.pendingETBDamageAssignments = Map.of();
        gameData.pendingDividedDamageTargetId = null;
    }
}
