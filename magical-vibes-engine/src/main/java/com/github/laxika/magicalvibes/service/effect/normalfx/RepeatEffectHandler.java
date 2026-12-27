package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Expands a repeated instruction into ordinary resolutions of the wrapped effect, put right after the repeat as the
 * resolution's next steps, so each repetition may stop for its own answers and resumes with the next one. A run for
 * each player begins and ends its scope on the entry ({@code StackEntry.beginPlayerRuns}, {@code beginPlayerRun},
 * {@code endPlayerRuns}) with steps of its own around the runs.
 */
@Component
@RequiredArgsConstructor
public class RepeatEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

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
                // Every unbound step of the repetition reads its target, those spliced in later too.
                entry.setBoundTargetId(repeat.effect() != null ? bound.targetId() : null);
                if (repeat.effect() != null) {
                    insertNext(entry, List.of(repeat.effect()));
                }
            }
            case RepeatEffect.ForEachPlayer forEach -> forEachPlayer(gameData, entry, repeat, forEach);
            case RepeatEffect.ForPlayer run -> {
                if (gameData.playerIds.contains(run.playerId())) {
                    entry.beginPlayerRun(run.playerId());
                    insertNext(entry, List.of(repeat.effect()));
                }
            }
            case RepeatEffect.ForEachPlayerEnds ignored -> entry.endPlayerRuns();
            case RepeatEffect.ForAccepted time -> {
                entry.setAcceptedPlayerIds(time.playerIds());
                insertNext(entry, List.of(repeat.effect()));
            }
            case RepeatEffect.UntilNoOne until -> repeatOnce(entry, repeat.effect(), until.kind(), StepOutcome.NONE);
            case RepeatEffect.UntilNoOneAgain again -> {
                StepOutcome latest = entry.getResolutionResults().outcome(again.kind());
                StepOutcome total = again.soFar().plus(latest);
                if (latest.happened()) {
                    repeatOnce(entry, repeat.effect(), again.kind(), total);
                } else {
                    entry.recordStep(again.kind(), total);
                }
            }
            case RepeatEffect.MayRepeat may -> {
                CardEffect again = may.manaCost() == null ? new MayEffect(repeat, may.prompt(), null, may.decider())
                        : new UnlessPaysEffect(Subjects.you(), new PayManaCost(may.manaCost()), null, repeat,
                                may.prompt());
                if (may.offeredWhile() != null) {
                    again = new ConditionalEffect(may.offeredWhile(), again);
                }
                insertNext(entry, List.of(repeat.effect(), again));
            }
        }
    }

    /**
     * One more repetition of an {@link RepeatEffect.UntilNoOne} loop and the check after it; the {@code kind} step is
     * nothing until the repetition records its own, so the check never reads an earlier step's.
     */
    private void repeatOnce(StackEntry entry, CardEffect effect, StepKind kind, StepOutcome soFar) {
        entry.recordStep(kind, StepOutcome.NONE);
        insertNext(entry, List.of(effect, new RepeatEffect(new RepeatEffect.UntilNoOneAgain(kind, soFar), effect)));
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
     * One run for each player the loop names, found once as it begins, each player once however often the subject
     * names them ("each player who controlled one of those permanents"), in turn order from the active player
     * (CR 101.4) or from the first player the loop names; a last step adds the runs' results up. A player who has left the game by their run has none.
     */
    private void forEachPlayer(GameData gameData, StackEntry entry, RepeatEffect repeat,
                               RepeatEffect.ForEachPlayer forEach) {
        List<UUID> players = subjectResolutionService.players(gameData, entry, repeat, forEach.players()).stream()
                .distinct()
                .toList();
        if (players.isEmpty()) {
            return;
        }
        entry.beginPlayerRuns();
        List<CardEffect> steps = new ArrayList<>();
        for (UUID playerId : forEach.first().order(inTurnOrder(gameData, players), gameData.orderedPlayerIds,
                entry.getControllerId())) {
            steps.add(new RepeatEffect(new RepeatEffect.ForPlayer(playerId), repeat.effect()));
        }
        steps.add(new RepeatEffect(new RepeatEffect.ForEachPlayerEnds(), null));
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
