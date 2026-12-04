package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Expands a repeated instruction into ordinary resolutions of the wrapped effect, put right after the repeat as the
 * resolution's next steps, so each repetition may stop for its own answers and resumes with the next one.
 */
@Component
@RequiredArgsConstructor
public class RepeatEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RepeatEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        RepeatEffect repeat = (RepeatEffect) effect;
        switch (repeat.loop()) {
            case RepeatEffect.Times times -> {
                int repetitions = repetitions(gameData, entry, times.times());
                if (repetitions > 0) {
                    insertNext(entry, Collections.nCopies(repetitions, repeat.effect()));
                }
            }
            case RepeatEffect.AddingUp addingUp -> {
                int repetitions = repetitions(gameData, entry, addingUp.times());
                entry.beginAddingUp(addingUp.kind());
                List<CardEffect> steps = new ArrayList<>(Collections.nCopies(Math.max(0, repetitions),
                        repeat.effect()));
                steps.add(new RepeatEffect(new RepeatEffect.AddingUpEnds(addingUp.kind()), null));
                insertNext(entry, steps);
            }
            case RepeatEffect.AddingUpEnds ends -> entry.endAddingUp(ends.kind());
            case RepeatEffect.ForEachTarget ignored -> forEachTarget(gameData, entry, repeat);
            case RepeatEffect.BoundTo bound -> {
                entry.setTargetId(bound.targetId());
                if (repeat.effect() != null) {
                    insertNext(entry, List.of(repeat.effect()));
                }
            }
            case RepeatEffect.MayRepeat may -> {
                CardEffect again = new MayEffect(repeat, may.prompt());
                if (may.offeredWhile() != null) {
                    again = new ConditionalEffect(may.offeredWhile(), again);
                }
                insertNext(entry, List.of(repeat.effect(), again));
            }
        }
    }

    private int repetitions(GameData gameData, StackEntry entry, DynamicAmount times) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return amountEvaluationService.evaluate(gameData, times, AmountContext.forStackEntry(entry, source));
    }

    /**
     * One repetition for each legal target of the loop's group, in turn order, each one binding the entry's target to
     * its own; a last step gives the entry its target back.
     */
    private void forEachTarget(GameData gameData, StackEntry entry, RepeatEffect repeat) {
        List<UUID> targets = entry.targetsForEffect(repeat);
        if (targets.isEmpty()) {
            return;
        }
        UUID entryTarget = entry.isTargetIdOverriddenForEffectResolution()
                ? entry.getPrimaryTargetBeforeEffectResolution() : entry.getTargetId();
        List<CardEffect> steps = new ArrayList<>();
        for (UUID targetId : inTurnOrder(gameData, targets)) {
            steps.add(new RepeatEffect(new RepeatEffect.BoundTo(targetId), repeat.effect()));
        }
        steps.add(new RepeatEffect(new RepeatEffect.BoundTo(entryTarget), null));
        insertNext(entry, steps);
    }

    /**
     * The targets starting with the active player and the permanents that player controls, then the next player in
     * turn order and so on; targets of the same player keep the order they were chosen in, and anything else
     * controlled by no player comes last.
     */
    private List<UUID> inTurnOrder(GameData gameData, List<UUID> targets) {
        List<UUID> turnOrder = gameData.orderedPlayerIds;
        int start = Math.max(0, turnOrder.indexOf(gameData.activePlayerId));
        return targets.stream()
                .sorted(Comparator.comparingInt(target -> {
                    UUID playerId = gameData.playerIds.contains(target) ? target
                            : gameQueryService.findPermanentController(gameData, target);
                    int index = playerId == null ? -1 : turnOrder.indexOf(playerId);
                    return index < 0 ? turnOrder.size() : Math.floorMod(index - start, turnOrder.size());
                }))
                .toList();
    }

    private void insertNext(StackEntry entry, List<CardEffect> steps) {
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
    }
}
