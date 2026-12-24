package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.TimeTravelEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Coordinates the repeated per-object choices required by time travel. */
@Service
@RequiredArgsConstructor
public class TimeTravelService {

    private final GameQueryService gameQueryService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final RemoveTimeCounterFromExiledCardEffectHandler removeTimeCounterHandler;
    private final PlayerInputService playerInputService;

    public void begin(GameData gameData, StackEntry entry, int times) {
        List<ChoiceContext.TimeTravelTarget> targets = eligibleTargets(gameData, entry.getControllerId());
        if (!targets.isEmpty()) {
            if (times > 1) {
                // Each time travel is an instruction of its own, begun once the counters of the one before are on.
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                        List.of(new TimeTravelEffect(times - 1)));
            }
            beginChoice(gameData, entry.getControllerId(), entry.getCard().getName(), targets, 0, List.of());
        }
    }

    /**
     * Records the answered action ({@link ChoiceContext.TimeTravelActionChoice#OPTIONS}) for the current object and
     * asks about the next one; after the last, every chosen counter change is made, the counters added once their
     * replacements are ordered (CR 616.1). The answer's prompt is already cleared.
     *
     * @return whether another object's action is asked
     */
    public boolean completeChoice(GameData gameData, String choice, ChoiceContext.TimeTravelActionChoice context) {
        List<ChoiceContext.TimeTravelTargetChoice> choices = new ArrayList<>(context.choicesSoFar());
        if (!ChoiceContext.TimeTravelActionChoice.SKIP.equals(choice)) {
            choices.add(new ChoiceContext.TimeTravelTargetChoice(context.target(), choice));
        }

        int nextTargetIndex = context.targetIndex() + 1;
        if (nextTargetIndex < context.targets().size()) {
            beginChoice(gameData, context.controllerId(), context.sourceCardName(), context.targets(),
                    nextTargetIndex, choices);
            return true;
        }

        // CR 701.56a: time travel chooses every object first and then adds or removes its counter, so
        // all of this event's counter changes happen together once the last decision is made.
        List<ChoiceContext.PlannedCounters> added = new ArrayList<>();
        for (ChoiceContext.TimeTravelTargetChoice made : choices) {
            applyChoice(gameData, made.choice(), made.target(), context.controllerId(), added);
        }
        simultaneousCounterSupport.put(gameData, gameData.pendingEffectResolutionEntry, added);
        return false;
    }

    private void beginChoice(GameData gameData, UUID controllerId, String sourceCardName,
                             List<ChoiceContext.TimeTravelTarget> targets, int targetIndex,
                             List<ChoiceContext.TimeTravelTargetChoice> choicesSoFar) {
        playerInputService.beginTimeTravelChoice(gameData,
                new ChoiceContext.TimeTravelActionChoice(
                        controllerId, sourceCardName, targets, targetIndex, choicesSoFar));
    }

    private List<ChoiceContext.TimeTravelTarget> eligibleTargets(GameData gameData, UUID controllerId) {
        List<ChoiceContext.TimeTravelTarget> targets = new ArrayList<>();
        gameData.forEachPermanent((permanentControllerId, permanent) -> {
            if (Objects.equals(controllerId, permanentControllerId)
                    && permanent.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.TIME) > 0) {
                targets.add(new ChoiceContext.TimeTravelTarget(permanent.getId(), Zone.BATTLEFIELD));
            }
        });

        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry exiled : gameData.exiledCards) {
                UUID cardId = exiled.card().getId();
                if (Objects.equals(controllerId, exiled.ownerId()) && gameData.isSuspended(cardId)) {
                    targets.add(new ChoiceContext.TimeTravelTarget(cardId, Zone.EXILE));
                }
            }
        }
        return targets;
    }

    /** Makes one chosen change, or for a counter added to a permanent lists it in {@code added}, to be put at once. */
    private void applyChoice(GameData gameData, String choice, ChoiceContext.TimeTravelTarget selected,
                             UUID controllerId, List<ChoiceContext.PlannedCounters> added) {
        if (selected.zone() == Zone.EXILE) {
            ExiledCardEntry exiled = gameData.findExiledCard(selected.id());
            if (exiled == null || exiled.faceDown() || !Objects.equals(exiled.ownerId(), controllerId)
                    || !gameData.exiledCardHasCounter(selected.id(),
                    com.github.laxika.magicalvibes.model.CounterType.TIME)) {
                return;
            }
            if (ChoiceContext.TimeTravelActionChoice.ADD.equals(choice)) {
                gameData.addExiledCardCounters(selected.id(), com.github.laxika.magicalvibes.model.CounterType.TIME, 1);
            } else {
                removeTimeCounterHandler.removeTimeCounter(gameData, selected.id());
            }
            return;
        }

        Permanent permanent = gameQueryService.findPermanentById(gameData, selected.id());
        if (permanent == null
                || !Objects.equals(controllerId,
                gameQueryService.findPermanentController(gameData, permanent.getId()))) {
            return;
        }
        if (ChoiceContext.TimeTravelActionChoice.ADD.equals(choice)) {
            if (permanent.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.TIME) > 0) {
                added.add(new ChoiceContext.PlannedCounters(permanent.getId(),
                        com.github.laxika.magicalvibes.model.CounterType.TIME, 1, controllerId));
            }
        } else if (permanent.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.TIME) > 0) {
            permanentCounterSupport.removeCountersFromPermanent(gameData, permanent,
                    com.github.laxika.magicalvibes.model.CounterType.TIME, 1);
        }
    }
}
