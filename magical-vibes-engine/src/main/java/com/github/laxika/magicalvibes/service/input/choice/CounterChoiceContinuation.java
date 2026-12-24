package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveTimeCounterFromExiledCardEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveUpToCountersFromAllPermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TimeTravelService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A player picks which counter a resolving effect adds, removes or moves, or whether it adds or removes one: one
 * pick per object or counter kind, each asking the next until the effect is done. Most of these end with
 * state-based actions checked once, after the last pick, so a lethal -1/-1 counter or a planeswalker at 0 loyalty
 * is dealt with only after the whole effect.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CounterChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final StateBasedActionService stateBasedActionService;
    private final RemoveTimeCounterFromExiledCardEffectHandler removeTimeCounterFromExiledCardEffectHandler;
    private final RemoveUpToCountersFromAllPermanentsEffectHandler removeUpToCountersFromAllPermanentsEffectHandler;
    private final TimeTravelService timeTravelService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.AdjustCounterKindChoice.class,
                ChoiceContext.AdjustChosenCounterTypeChoice.class,
                ChoiceContext.AdjustChosenCounterActionChoice.class,
                ChoiceContext.TimeTravelActionChoice.class,
                ChoiceContext.AddAnotherCounterTypeChoice.class,
                ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice.class,
                ChoiceContext.ChooseCounterForEachControlledCounterKindChoice.class,
                ChoiceContext.CreateTokenCounterChoice.class,
                ChoiceContext.RemoveOneCounterChoice.class,
                ChoiceContext.MoveOneCounterChoice.class,
                ChoiceContext.MoveCountersAmountChoice.class);
    }

    /**
     * A picked counter label must name one of the record's counter kinds, and an amount of counters removed must be
     * within what the removal still allows.
     */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String choice = answer.key();
        switch (context) {
            case ChoiceContext.AdjustChosenCounterTypeChoice ctx -> counterType(ctx.counterTypes(), choice,
                    ChoiceContext.AdjustChosenCounterTypeChoice::counterLabel, "Unknown counter type: ");
            case ChoiceContext.AddAnotherCounterTypeChoice ctx -> {
                if (playerCounterType(ctx, choice) == null) {
                    counterType(ctx.counterTypes(), choice, ChoiceContext.AddAnotherCounterTypeChoice::counterLabel,
                            "Unknown counter type: ");
                }
            }
            case ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice ctx -> {
                if (!ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice.SKIP.equals(choice)) {
                    counterType(ctx.counterTypes(), choice,
                            ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice::counterLabel,
                            "Unknown counter type: ");
                }
            }
            case ChoiceContext.CreateTokenCounterChoice ctx -> counterType(ctx.counterTypes(), choice,
                    ChoiceContext.CreateTokenCounterChoice::counterLabel, "Unknown token counter type: ");
            case ChoiceContext.RemoveOneCounterChoice ctx -> counterType(ctx.counterTypes(), choice,
                    ChoiceContext.RemoveOneCounterChoice::counterLabel, "Unknown counter type: ");
            case ChoiceContext.MoveOneCounterChoice ctx -> counterType(ctx.counterTypes(), choice,
                    ChoiceContext.RemoveOneCounterChoice::counterLabel, "Unknown counter type: ");
            case ChoiceContext.MoveCountersAmountChoice ctx -> {
                int chosen = Integer.parseInt(choice);
                if (ctx.removal()) {
                    removeUpToCountersFromAllPermanentsEffectHandler.checkAnswer(gameData, ctx, chosen);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String choice = answer.key();
        return switch (context) {
            case ChoiceContext.AdjustCounterKindChoice ctx -> adjustCounterKind(gameData, choice, ctx);
            case ChoiceContext.AdjustChosenCounterTypeChoice ctx -> adjustChosenCounterType(gameData, choice, ctx);
            case ChoiceContext.AdjustChosenCounterActionChoice ctx -> adjustChosenCounterAction(gameData, choice, ctx);
            case ChoiceContext.TimeTravelActionChoice ctx -> timeTravelService.completeChoice(gameData, choice, ctx)
                    ? Epilogue.NONE
                    : gameData.interaction.isAwaitingInput() ? Epilogue.PUBLISH_STATE
                    : Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            case ChoiceContext.AddAnotherCounterTypeChoice ctx -> addAnotherCounterType(gameData, choice, ctx);
            case ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice ctx ->
                    addAnotherCounterTypeOnEachNonSagaPermanent(gameData, choice, ctx);
            case ChoiceContext.ChooseCounterForEachControlledCounterKindChoice ctx ->
                    chooseCounterForEachControlledCounterKind(gameData, choice, ctx);
            case ChoiceContext.CreateTokenCounterChoice ctx -> createTokenCounter(gameData, choice, ctx);
            case ChoiceContext.RemoveOneCounterChoice ctx -> removeOneCounter(gameData, choice, ctx);
            case ChoiceContext.MoveOneCounterChoice ctx -> moveOneCounter(gameData, choice, ctx);
            case ChoiceContext.MoveCountersAmountChoice ctx -> moveCountersAmount(gameData, player, choice, ctx);
            default -> throw new IllegalStateException("Not a counter choice: " + context);
        };
    }

    /**
     * Quarry Hauler: applies the controller's add/remove decision to the first remaining counter kind on the target,
     * then asks for the next kind (if any) or resumes the paused ETB resolution. ADD puts the counter once its
     * replacements are ordered (CR 616.1); REMOVE decrements and raises the removal's events (vanishing,
     * the last counter of a kind). State-based actions are checked once all kinds are done.
     */
    private Epilogue adjustCounterKind(GameData gameData, String choice, ChoiceContext.AdjustCounterKindChoice ctx) {
        CounterType kind = ctx.remainingKinds().getFirst();
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target != null) {
            if (ChoiceContext.AdjustCounterKindChoice.ADD.equals(choice)) {
                // The paused ETB trigger is the counter source (used for logging / saga chapters).
                if (!putBeforeNextChoice(gameData, target, kind, ctx.controllerId(), ctx)) {
                    return Epilogue.PUBLISH_STATE;
                }
            } else {
                int current = target.getCounterCount(kind);
                if (gameQueryService.removableCounterCount(gameData, target, kind) > 0) {
                    target.setCounterCount(kind, current - 1);
                    // The last time counter's removal triggers vanishing's sacrifice (CR 702.63a), and the
                    // removal is seen by "when you remove the last [kind] counter" abilities.
                    permanentCounterSupport.checkLastTimeCounterRemoved(gameData, target, kind, current);
                    permanentCounterSupport.notifyLastCounterRemoved(gameData, target, kind, 1, ctx.controllerId());
                    gameData.reportCountersRemoved(target);
                    String label = kind.name().toLowerCase().replace('_', ' ');
                    gameLogService.append(gameData, GameLog.builder().text(ctx.source())
                            .text(" removes a " + label + " counter from ").card(target.getCard()).text(".").build());
                    log.info("Game {} - {} removes a {} counter from {}", gameData.id,
                            ctx.source().renderPublic(), kind, target.getCard().getName());
                }
            }
        }
        return askNext(gameData, ctx);
    }

    /**
     * Goes on once the counter chosen in {@code answered} was put, removed or skipped: asks the next choice of the same
     * effect, or ends it.
     */
    public Epilogue askNext(GameData gameData, ChoiceContext answered) {
        return switch (answered) {
            case ChoiceContext.AdjustCounterKindChoice ctx -> askNextCounterKind(gameData, ctx);
            case ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice ctx ->
                    askNextNonSagaPermanent(gameData, ctx);
            case ChoiceContext.ChooseCounterForEachControlledCounterKindChoice ctx ->
                    askNextControlledCounterKind(gameData, ctx);
            case ChoiceContext.CreateTokenCounterChoice ctx -> askNextTokenCounter(gameData, ctx);
            default -> throw new IllegalStateException("No counter choice follows " + answered);
        };
    }

    /**
     * Puts one {@code kind} counter on {@code permanent} for the choice {@code answered}; {@code false} when its
     * replacements are ordered first (CR 616.1), after which {@link #askNext} goes on.
     */
    private boolean putBeforeNextChoice(GameData gameData, Permanent permanent, CounterType kind, UUID controllerId,
                                        ChoiceContext answered) {
        return simultaneousCounterSupport.putOnBeforeNextChoice(gameData, gameData.pendingEffectResolutionEntry,
                permanent, kind, 1, placerId(gameData, controllerId), answered);
    }

    private Epilogue askNextCounterKind(GameData gameData, ChoiceContext.AdjustCounterKindChoice ctx) {
        List<CounterType> remaining = ctx.remainingKinds().subList(1, ctx.remainingKinds().size());
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        // Still a kind left (and the target survived) — prompt for it before finishing.
        if (target != null && !remaining.isEmpty()) {
            playerInputService.beginAdjustCounterKindChoice(gameData, ctx.controllerId(), ctx.targetId(),
                    ctx.source(), remaining);
            return Epilogue.PUBLISH_STATE;
        }
        return checkStateThenMayThenAutoPass(gameData);
    }

    /** Clockspinning: the counter kind picked, the player is asked whether to add or remove one. */
    private Epilogue adjustChosenCounterType(GameData gameData, String choice,
                                             ChoiceContext.AdjustChosenCounterTypeChoice ctx) {
        CounterType counterType = counterType(ctx.counterTypes(), choice,
                ChoiceContext.AdjustChosenCounterTypeChoice::counterLabel, "Unknown counter type: ");
        playerInputService.beginAdjustChosenCounterActionChoice(
                gameData, ctx.controllerId(), ctx.targetId(), ctx.targetZone(),
                ctx.sourceCardName(), counterType, ctx.optional());
        return Epilogue.PUBLISH_STATE;
    }

    /** Adds or removes one counter of the picked kind on a permanent or an exiled card, or skips. */
    private Epilogue adjustChosenCounterAction(GameData gameData, String choice,
                                               ChoiceContext.AdjustChosenCounterActionChoice ctx) {
        if (ChoiceContext.AdjustChosenCounterActionChoice.SKIP.equals(choice)) {
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        if (ctx.targetZone() == Zone.EXILE) {
            if (ChoiceContext.AdjustChosenCounterActionChoice.ADD.equals(choice)) {
                if (gameData.findExiledCard(ctx.targetId()) != null
                        && gameData.exiledCardHasCounter(ctx.targetId(), CounterType.TIME)) {
                    gameData.addExiledCardCounters(ctx.targetId(), CounterType.TIME, 1);
                }
            } else {
                removeTimeCounterFromExiledCardEffectHandler.removeTimeCounter(gameData, ctx.targetId(),
                        gameData.pendingEffectResolutionEntry == null
                                ? null : gameData.pendingEffectResolutionEntry.getControllerId());
            }
        } else {
            Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
            if (target != null) {
                if (ChoiceContext.AdjustChosenCounterActionChoice.ADD.equals(choice)) {
                    simultaneousCounterSupport.putOn(gameData, gameData.pendingEffectResolutionEntry, target,
                            ctx.counterType(), 1, placerId(gameData, ctx.controllerId()));
                } else if (gameQueryService.removableCounterCount(gameData, target, ctx.counterType()) > 0) {
                    int previousCount = target.getCounterCount(ctx.counterType());
                    target.setCounterCount(ctx.counterType(), previousCount - 1);
                    permanentCounterSupport.checkLastTimeCounterRemoved(gameData, target, ctx.counterType(),
                            previousCount);
                    permanentCounterSupport.notifyLastCounterRemoved(gameData, target, ctx.counterType(),
                            1, gameData.pendingEffectResolutionEntry == null ? null
                                    : gameData.pendingEffectResolutionEntry.getControllerId());
                    gameData.reportCountersRemoved(target);
                }
            }
        }
        return checkStateThenMayThenAutoPass(gameData);
    }

    /** Animation Module: add one counter of the selected kind to the target (a permanent or a player). */
    private Epilogue addAnotherCounterType(GameData gameData, String choice,
                                           ChoiceContext.AddAnotherCounterTypeChoice ctx) {
        PlayerCounterType playerCounterType = playerCounterType(ctx, choice);
        if (playerCounterType != null) {
            simultaneousCounterSupport.put(gameData, gameData.pendingEffectResolutionEntry,
                    List.of(ChoiceContext.PlannedCounters.onPlayer(ctx.targetId(), playerCounterType, 1,
                            placerId(gameData, gameData.currentlyResolvingControllerId))));
        } else {
            CounterType counterType = counterType(ctx.counterTypes(), choice,
                    ChoiceContext.AddAnotherCounterTypeChoice::counterLabel, "Unknown counter type: ");
            Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
            if (target != null) {
                simultaneousCounterSupport.putOn(gameData, gameData.pendingEffectResolutionEntry, target, counterType,
                        1, placerId(gameData, gameData.currentlyResolvingControllerId));
            }
        }
        return checkStateThenMayThenAutoPass(gameData);
    }

    /** Adds one counter of the picked kind (or none) to this non-Saga permanent, then asks about the next one. */
    private Epilogue addAnotherCounterTypeOnEachNonSagaPermanent(
            GameData gameData, String choice, ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice ctx) {
        if (!ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice.SKIP.equals(choice)) {
            CounterType counterType = counterType(ctx.counterTypes(), choice,
                    ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice::counterLabel,
                    "Unknown counter type: ");
            Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
            if (target != null && !putBeforeNextChoice(gameData, target, counterType, ctx.controllerId(), ctx)) {
                return Epilogue.PUBLISH_STATE;
            }
        }
        return askNext(gameData, ctx);
    }

    private Epilogue askNextNonSagaPermanent(
            GameData gameData, ChoiceContext.AddAnotherCounterTypeOnEachNonSagaPermanentChoice ctx) {
        List<UUID> remainingTargetIds = new ArrayList<>(ctx.remainingTargetIds());
        while (!remainingTargetIds.isEmpty()) {
            UUID targetId = remainingTargetIds.removeFirst();
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                continue;
            }

            List<CounterType> counterTypes = new ArrayList<>();
            for (CounterType counterType : CounterType.values()) {
                if (counterType != CounterType.ANY && counterType != CounterType.SILVER
                        && target.getCounterCount(counterType) > 0) {
                    counterTypes.add(counterType);
                }
            }
            if (counterTypes.isEmpty()) {
                continue;
            }

            playerInputService.beginAddAnotherCounterTypeOnEachNonSagaPermanentChoice(
                    gameData, ctx.controllerId(), targetId, ctx.sourceCardName(),
                    remainingTargetIds, counterTypes);
            return Epilogue.NONE;
        }
        return checkStateThenMayThenAutoPass(gameData);
    }

    /**
     * For one counter kind the controller has, puts a counter of that kind or a +1/+1 counter (or none) on the
     * source, then asks about the next kind.
     */
    private Epilogue chooseCounterForEachControlledCounterKind(
            GameData gameData, String choice, ChoiceContext.ChooseCounterForEachControlledCounterKindChoice ctx) {
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (source != null && !ChoiceContext.ChooseCounterForEachControlledCounterKindChoice.SKIP.equals(choice)) {
            CounterType counterType = ChoiceContext.ChooseCounterForEachControlledCounterKindChoice
                    .counterLabel(CounterType.PLUS_ONE_PLUS_ONE).equals(choice)
                    ? CounterType.PLUS_ONE_PLUS_ONE
                    : ctx.currentKind();
            if (!putBeforeNextChoice(gameData, source, counterType, ctx.controllerId(), ctx)) {
                return Epilogue.PUBLISH_STATE;
            }
        }
        return askNext(gameData, ctx);
    }

    private Epilogue askNextControlledCounterKind(
            GameData gameData, ChoiceContext.ChooseCounterForEachControlledCounterKindChoice ctx) {
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        List<CounterType> remaining = ctx.remainingKinds().subList(1, ctx.remainingKinds().size());
        if (source != null && !remaining.isEmpty()) {
            playerInputService.beginChooseCounterForEachControlledCounterKindChoice(
                    gameData, ctx.controllerId(), ctx.sourcePermanentId(), ctx.sourceCardName(), remaining);
            return Epilogue.PUBLISH_STATE;
        }
        return checkStateThenMayThenAutoPass(gameData);
    }

    /** Invoke the Ancients: puts the picked keyword counter on one created token, then asks about the next token. */
    private Epilogue createTokenCounter(GameData gameData, String choice, ChoiceContext.CreateTokenCounterChoice ctx) {
        CounterType counterType = counterType(ctx.counterTypes(), choice,
                ChoiceContext.CreateTokenCounterChoice::counterLabel, "Unknown token counter type: ");
        Permanent token = gameQueryService.findPermanentById(gameData, ctx.tokenId());
        if (token != null && !putBeforeNextChoice(gameData, token, counterType, ctx.controllerId(), ctx)) {
            return Epilogue.PUBLISH_STATE;
        }
        return askNext(gameData, ctx);
    }

    private Epilogue askNextTokenCounter(GameData gameData, ChoiceContext.CreateTokenCounterChoice ctx) {
        if (!ctx.remainingTokenIds().isEmpty()) {
            playerInputService.beginCreateTokenCounterChoice(
                    gameData, ctx.controllerId(), ctx.sourceCard(), ctx.remainingTokenIds(), ctx.counterTypes());
            return Epilogue.NONE;
        }
        return checkStateThenMayThenAutoPass(gameData);
    }

    /** Removes one counter of the picked kind from the target, if it is still there (and still controlled). */
    private Epilogue removeOneCounter(GameData gameData, String choice, ChoiceContext.RemoveOneCounterChoice ctx) {
        CounterType counterType = counterType(ctx.counterTypes(), choice,
                ChoiceContext.RemoveOneCounterChoice::counterLabel, "Unknown counter type: ");
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target != null
                && (!ctx.requireControl()
                || ctx.controllerId().equals(gameQueryService.findPermanentController(gameData, ctx.targetId())))
                && target.getCounterCount(counterType) > 0) {
            permanentCounterSupport.removeCounterFromPermanent(gameData, target, counterType, 1);
            if (gameData.pendingEffectResolutionEntry != null) {
                gameData.pendingEffectResolutionEntry.setEventValue(1);
            }
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /** Moves one counter of the picked kind from the source permanent to the target. */
    private Epilogue moveOneCounter(GameData gameData, String choice, ChoiceContext.MoveOneCounterChoice ctx) {
        CounterType counterType = counterType(ctx.counterTypes(), choice,
                ChoiceContext.RemoveOneCounterChoice::counterLabel, "Unknown counter type: ");
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        permanentCounterSupport.moveCounters(gameData, gameData.pendingEffectResolutionEntry, source, target,
                counterType, 1);
        // The target's controller may be ordering the replacements of the moved counter (CR 616.1).
        return gameData.interaction.isAwaitingInput() ? Epilogue.PUBLISH_STATE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /** Moves or removes the answered number of counters for one slot, then asks the next slot. */
    private Epilogue moveCountersAmount(GameData gameData, Player player, String choice,
                                        ChoiceContext.MoveCountersAmountChoice ctx) {
        int chosen = Integer.parseInt(choice);
        boolean askedAgain = ctx.removal()
                ? removeUpToCountersFromAllPermanentsEffectHandler.answer(gameData,
                gameData.pendingEffectResolutionEntry, player.getId(), ctx, chosen)
                : permanentCounterSupport.answerCounterMove(gameData, gameData.pendingEffectResolutionEntry,
                player.getId(), ctx, chosen);
        return askedAgain ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Checks state-based actions right away, then ends as the default does: these effects always did so, ahead of
     * the epilogue's own suspended-prompt and departure handling.
     */
    private Epilogue checkStateThenMayThenAutoPass(GameData gameData) {
        if (gameData.interaction.isAwaitingInput()) {
            // The player who gets the counters is ordering their replacements first (CR 616.1).
            return Epilogue.PUBLISH_STATE;
        }
        stateBasedActionService.performStateBasedActions(gameData);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private static PlayerCounterType playerCounterType(ChoiceContext.AddAnotherCounterTypeChoice ctx, String choice) {
        return ctx.playerCounterTypes().stream()
                .filter(kind -> ChoiceContext.AddAnotherCounterTypeChoice.playerCounterLabel(kind).equals(choice))
                .findFirst()
                .orElse(null);
    }

    private static CounterType counterType(List<CounterType> counterTypes, String choice,
                                           java.util.function.Function<CounterType, String> label,
                                           String unknownMessage) {
        return counterTypes.stream()
                .filter(type -> label.apply(type).equals(choice))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(unknownMessage + choice));
    }

    /** Who puts the counters of an answer: the parked entry's controller, or {@code otherwise} with nothing parked. */
    private static UUID placerId(GameData gameData, UUID otherwise) {
        return gameData.pendingEffectResolutionEntry != null
                ? gameData.pendingEffectResolutionEntry.getControllerId() : otherwise;
    }
}
