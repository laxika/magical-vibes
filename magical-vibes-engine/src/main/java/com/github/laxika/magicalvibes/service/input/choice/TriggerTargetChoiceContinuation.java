package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ExchangeControlOfTargetPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceKind;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The target, attachment or chooser picked for a triggered ability or spell waiting at the stack door, as it is put
 * on the stack (CR 603.3d): the answer finishes the parked ability (or records the choice on the stacked object) and
 * ends, and the ending begins the next ability's choice. A two-step choice (Puca's Mischief's own permanent, a
 * multi-target enters ability's next slot, a target player's graveyard cards) asks its next step instead.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TriggerTargetChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final ChosenTargetNames chosenTargetNames;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final TriggerChoiceService triggerChoiceService;
    private final ETBTokenTargetService etbTokenTargetService;
    private final PermanentChoiceTriggerHandlerService permanentChoiceTriggerHandlerService;
    private final StackedModalTriggerService stackedModalTriggerService;
    private final GraveyardTargetingService graveyardTargetingService;
    private final TargetabilityService targetabilityService;
    private final PlayerInputService playerInputService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.TriggerTargetChoice.class,
                PermanentChoiceContext.ETBTokenMultiTargetTrigger.class,
                PermanentChoiceContext.DayNightTransformAttachment.class,
                PermanentChoiceContext.PucasMischiefOwnTarget.class,
                PermanentChoiceContext.PucasMischiefOpponentTarget.class,
                PermanentChoiceContext.SagaChapterTarget.class,
                PermanentChoiceContext.SagaChapterPlayerTarget.class,
                PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger.class,
                PermanentChoiceContext.StackedModalTriggerTarget.class,
                PermanentChoiceContext.ModeChoosingOpponent.class);
    }

    /**
     * Refuses, for "any target of an opponent's choice" (Karplusan Minotaur), a chooser who is the ability's controller
     * or no longer in the game.
     */
    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        if (context instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)
                && TriggerChoiceKind.of(trigger) == TriggerChoiceKind.CHOOSER
                && (chosenId.equals(trigger.getControllerId()) || !gameData.orderedPlayerIds.contains(chosenId))) {
            throw new IllegalStateException("Invalid player choice");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger) -> {
                if (TriggerChoiceKind.of(trigger) == TriggerChoiceKind.CHOOSER) {
                    triggerChoiceService.chooseChooser(gameData, trigger, chosenId);
                } else {
                    triggerChoiceService.chooseTargets(gameData, trigger, List.of(chosenId));
                }
                yield Epilogue.FINISH;
            }
            case PermanentChoiceContext.ETBTokenMultiTargetTrigger etbMtt -> {
                // Once the group's minimum has been met, a response equal to the controller's own player ID means
                // "stop adding targets in this group" — unless the controller is itself a legal target for the
                // group, in which case it targets them.
                boolean groupDone = etbMtt.chosenInCurrentGroup() >= etbTokenTargetService.effectiveMinTargets(
                        gameData, etbMtt)
                        && chosenId.equals(etbMtt.controllerId())
                        && etbTokenTargetService.controllerChoiceStopsGroup(gameData, etbMtt);
                yield permanentChoiceTriggerHandlerService.advanceETBTokenMultiTargetTrigger(gameData, etbMtt,
                        groupDone ? null : chosenId);
            }
            case PermanentChoiceContext.DayNightTransformAttachment dnta -> {
                attachDayNightAura(gameData, chosenId, dnta);
                // Each is attached as it transforms, before a resolution that transformed several goes on.
                triggeredAbilityQueueService.processNextDayNightTriggerTarget(gameData);
                yield endUnlessAsking(gameData);
            }
            case PermanentChoiceContext.PucasMischiefOwnTarget pmot -> beginPucasMischiefOpponentTarget(gameData,
                    chosenId, pmot);
            case PermanentChoiceContext.PucasMischiefOpponentTarget pmot -> {
                finishPucasMischief(gameData, chosenId, pmot);
                yield Epilogue.FINISH;
            }
            case PermanentChoiceContext.SagaChapterTarget sct -> sct.targetGroups().isEmpty()
                    ? finishSagaChapterTarget(gameData, chosenId, sct)
                    : advanceSagaChapterMultiTarget(gameData, chosenId, sct);
            case PermanentChoiceContext.SagaChapterPlayerTarget scpt -> {
                finishSagaChapterPlayerTarget(gameData, chosenId, scpt);
                yield Epilogue.FINISH;
            }
            case PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger playerTarget -> {
                graveyardTargetingService.chooseTargetPlayersGraveyardCards(gameData, chosenId, playerTarget);
                // With no matching card the ability went on the stack targeting the player alone: it ends as its
                // card choice would have.
                yield endUnlessAsking(gameData);
            }
            case PermanentChoiceContext.StackedModalTriggerTarget stackedModalTarget -> {
                stackedModalTriggerService.recordTargetChosen(gameData, chosenId, stackedModalTarget);
                yield Epilogue.FINISH;
            }
            case PermanentChoiceContext.ModeChoosingOpponent modeChoosingOpponent -> {
                stackedModalTriggerService.recordModeChooser(gameData, chosenId, modeChoosingOpponent);
                yield Epilogue.FINISH;
            }
            default -> throw new IllegalStateException("Not a trigger target choice: " + context);
        };
    }

    /** The ending of an answer that went on to its next step: none when that asks a player. */
    private static Epilogue endUnlessAsking(GameData gameData) {
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
    }

    /** Attaches an Aura that enchants a player to the chosen player as day and night transform it. */
    private void attachDayNightAura(GameData gameData, UUID chosenId,
                                    PermanentChoiceContext.DayNightTransformAttachment dnta) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, dnta.permanentId());
        if (permanent != null && permanent.getCard().isAura() && permanent.getCard().isEnchantPlayer()) {
            permanent.setAttachedTo(chosenId);
            permanent.setTimestamp(gameData.nextTimestamp());
            gameLogService.append(gameData, GameLog.builder().card(permanent.getCard()).text(" attaches to ")
                    .text(chosenTargetNames.of(gameData, chosenId)).text(".").build());
        }
    }

    /**
     * Step 1 of Puca's Mischief complete: the nonland permanent its controller controls is chosen. Asks for the
     * opponent's nonland permanent with mana value at most the chosen one's (or, for Spawnbroker, the creature with
     * power at most the chosen one's); with none left, the ability does nothing and the queues go on.
     */
    private Epilogue beginPucasMischiefOpponentTarget(GameData gameData, UUID permanentId,
                                                      PermanentChoiceContext.PucasMischiefOwnTarget pmot) {
        Permanent ownTarget = gameQueryService.findPermanentById(gameData, permanentId);
        int ownManaValue = ownTarget != null ? gameQueryService.getPermanentManaValue(gameData, ownTarget) : 0;
        ExchangeControlOfTargetPermanentsEffect exchange = pmot.effects().stream()
                .map(effect -> effect instanceof MayEffect may ? may.wrapped() : effect)
                .filter(ExchangeControlOfTargetPermanentsEffect.class::isInstance)
                .map(ExchangeControlOfTargetPermanentsEffect.class::cast)
                .findFirst().orElse(null);

        TargetSource targeting = targetabilityService.triggeredAbility(gameData, pmot.sourceCard(),
                pmot.sourcePermanentId(), pmot.controllerId(), pmot.effects(), null);
        List<UUID> validOpponentTargets = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            if (pid.equals(pmot.controllerId())) continue;
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent p : bf) {
                if ((exchange != null && exchange.requireOpponentPowerNotGreater()
                        ? ownTarget != null && gameQueryService.isCreature(gameData, p)
                                && gameQueryService.getEffectivePower(gameData, p)
                                <= gameQueryService.getEffectivePower(gameData, ownTarget)
                        : !p.getCard().hasType(CardType.LAND)
                                && gameQueryService.getPermanentManaValue(gameData, p) <= ownManaValue)
                        && targetabilityService.reason(gameData, p, targeting).isEmpty()) {
                    validOpponentTargets.add(p.getId());
                }
            }
        }

        if (validOpponentTargets.isEmpty()) {
            // No legal opponent permanent — the trigger does nothing (should not happen after
            // the step-1 pre-filter, but guarded for safety).
            log.info("Game {} - {} has no legal opponent target", gameData.id, pmot.sourceCard().getName());
            return Epilogue.FINISH;
        }

        playerInputService.beginPermanentChoice(gameData, pmot.controllerId(), validOpponentTargets,
                new PermanentChoiceContext.PucasMischiefOpponentTarget(pmot.sourceCard(), pmot.controllerId(),
                        pmot.effects(), pmot.sourcePermanentId(), permanentId, pmot.triggerRecord()),
                pmot.sourceCard().getName()
                        + " — Choose a nonland permanent an opponent controls with equal or lesser mana value.");

        log.info("Game {} - {} upkeep trigger awaiting opponent target selection",
                gameData.id, pmot.sourceCard().getName());
        return Epilogue.NONE;
    }

    /**
     * Step 2 of Puca's Mischief complete: the parked ability goes on the stack with both targets. The MayEffect wrapper
     * carried in its effects prompts the "you may" at resolution (CR 603.5), then the exchange resolves.
     */
    private void finishPucasMischief(GameData gameData, UUID permanentId,
                                     PermanentChoiceContext.PucasMischiefOpponentTarget pmot) {
        List<UUID> targetIds = new ArrayList<>(List.of(pmot.ownTargetId(), permanentId));
        triggeredAbilityStackService.finishParked(gameData, pmot.triggerRecord(), entry -> {
            entry.setNonTargeting(false);
            entry.setTargetId(null);
            entry.chooseTargetIds(targetIds);
        });

        Permanent ownTarget = gameQueryService.findPermanentById(gameData, pmot.ownTargetId());
        Permanent opponentTarget = gameQueryService.findPermanentById(gameData, permanentId);
        GameText ownName = ownTarget != null ? GameText.of(FaceDownVisibility.ref(gameData, ownTarget))
                : GameText.plain(pmot.ownTargetId().toString());
        GameText oppName = opponentTarget != null ? GameText.of(FaceDownVisibility.ref(gameData, opponentTarget))
                : GameText.plain(permanentId.toString());

        gameLogService.append(gameData, GameLog.builder().card(pmot.sourceCard()).text("'s ability targets ")
                .text(ownName).text(" and ").text(oppName).text(".").build());
        log.info("Game {} - {} upkeep trigger targets {} and {}",
                gameData.id, pmot.sourceCard().getName(), ownName, oppName);
    }

    /**
     * Finishes a Saga chapter ability with a single "up to one" target: the chosen permanent, or no target when its
     * controller chose themselves (declined) or the target no longer exists.
     */
    private Epilogue finishSagaChapterTarget(GameData gameData, UUID chosenId,
                                             PermanentChoiceContext.SagaChapterTarget sct) {
        // If the player chose their own player ID, it means "skip" (up to one — chose zero)
        boolean skipped = gameData.playerIdToName.containsKey(chosenId)
                && chosenId.equals(sct.controllerId());

        Permanent target = skipped ? null : gameQueryService.findPermanentById(gameData, chosenId);
        if (skipped || target == null) {
            // "Up to one" declined, or the target no longer exists: the ability goes on the stack with no target.
            triggeredAbilityStackService.finishParked(gameData, sct.triggerRecord(),
                    entry -> entry.setNonTargeting(false));
            gameLogService.append(gameData, GameLog.builder().card(sct.sourceCard()).text("'s chapter "
                    + sct.chapterName() + (skipped ? " targets no creature." : " target no longer exists.")).build());
        } else {
            TargetFilter chapterFilter = sct.targetFilters().isEmpty() ? null : sct.targetFilters().iterator().next();
            triggeredAbilityStackService.finishParked(gameData, sct.triggerRecord(), entry -> {
                entry.setTargetId(chosenId);
                entry.setNonTargeting(false);
                if (chapterFilter != null) {
                    entry.setTargetFilter(chapterFilter);
                }
            });
            GameText targetName = chosenTargetNames.of(gameData, chosenId);
            gameLogService.append(gameData, GameLog.builder().card(sct.sourceCard())
                    .text("'s chapter " + sct.chapterName() + " targets ").text(targetName).text(".").build());
            log.info("Game {} - {} chapter {} targets {}", gameData.id, sct.sourceCard().getName(), sct.chapterName(),
                    targetName);
        }
        return Epilogue.FINISH;
    }

    /**
     * Adds {@code chosenId} to the current group of a Saga chapter ability with target groups (or closes the group when
     * its controller chose themselves to skip an optional one), then asks for the next target or finishes the ability.
     */
    private Epilogue advanceSagaChapterMultiTarget(GameData gameData, UUID chosenId,
                                                   PermanentChoiceContext.SagaChapterTarget sct) {
        SagaChapterTargetGroup group = sct.targetGroups().get(sct.currentGroupIndex());
        boolean skipped = group.minTargets() == 0
                && gameData.playerIdToName.containsKey(chosenId)
                && chosenId.equals(sct.controllerId());
        List<UUID> chosenTargets = new ArrayList<>(sct.chosenTargetsSoFar());
        if (!skipped) {
            chosenTargets.add(chosenId);
        }

        boolean repeatVariableLastGroup = !skipped
                && sct.targetGroups().size() == 1
                && chosenTargets.size() < group.maxTargets();

        gameData.pollPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
        gameData.queueInteractionFirst(sct.withProgress(chosenTargets,
                repeatVariableLastGroup ? sct.currentGroupIndex() : sct.currentGroupIndex() + 1,
                repeatVariableLastGroup
                        ? sct.completedGroupTargetCounts()
                        : sct.closeCurrentGroup(chosenTargets.size())));
        return Epilogue.FINISH;
    }

    /** Finishes a Saga chapter ability the stack door parked for its target player. */
    private void finishSagaChapterPlayerTarget(GameData gameData, UUID chosenId,
                                               PermanentChoiceContext.SagaChapterPlayerTarget scpt) {
        triggeredAbilityStackService.finishParked(gameData, scpt.triggerRecord(), entry -> {
            entry.setTargetId(chosenId);
            entry.setNonTargeting(false);
        });

        gameLogService.append(gameData, GameLog.builder().card(scpt.sourceCard())
                .text("'s chapter " + scpt.chapterName() + " targets "
                        + gameData.playerIdToName.get(chosenId) + ".").build());
        log.info("Game {} - {} chapter {} targets player {}", gameData.id,
                scpt.sourceCard().getName(), scpt.chapterName(), gameData.playerIdToName.get(chosenId));
    }
}
