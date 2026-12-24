package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExchangeControlOfTargetPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.OptionalTargetEffect;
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
import com.github.laxika.magicalvibes.service.input.choice.TriggerTargetQueueSupport.TriggerTargetQueue;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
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
 * on the stack (CR 603.3d): the answer finishes the parked ability (or records the choice on the stacked object), and
 * then the next ability waiting in the same queue is asked about, else the next queued "you may", else the answer ends
 * with {@link Epilogue#MAY_THEN_AUTO_PASS}, each record draining the queues it always drained
 * ({@link TriggerTargetQueueSupport#continueQueuedChoices}). A two-step choice (Puca's Mischief's own permanent, a
 * multi-target enters ability's next slot, a target player's graveyard cards) asks its next step instead.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TriggerTargetChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final TriggerTargetQueueSupport queueSupport;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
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
        return Set.of(PermanentChoiceContext.AttackTriggerTarget.class,
                PermanentChoiceContext.ChooseOpponentToChooseTriggerTarget.class,
                PermanentChoiceContext.EntersTriggerTarget.class,
                PermanentChoiceContext.ETBSpellTargetTrigger.class,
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
        if (context instanceof PermanentChoiceContext.ChooseOpponentToChooseTriggerTarget chooser
                && (chosenId.equals(chooser.target().controllerId())
                || !gameData.orderedPlayerIds.contains(chosenId))) {
            throw new IllegalStateException("Invalid player choice");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.AttackTriggerTarget att -> {
                finishParkedTarget(gameData, chosenId, att);
                yield permanentChoiceTriggerHandlerService.continueAfterAttackTrigger(gameData);
            }
            case PermanentChoiceContext.ChooseOpponentToChooseTriggerTarget chooser -> {
                gameData.queueInteractionFirst(chooser.target().withChoosingPlayer(chosenId));
                triggeredAbilityQueueService.processNextAttackTriggerTarget(gameData);
                yield gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
            }
            case PermanentChoiceContext.EntersTriggerTarget ett -> {
                finishEntersTrigger(gameData, chosenId, ett);
                yield queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                        TriggerTargetQueue.ENTERS_TRIGGER);
            }
            case PermanentChoiceContext.ETBSpellTargetTrigger etbStt -> {
                finishETBSpellTargetTrigger(gameData, chosenId, etbStt);
                yield queueSupport.continueQueuedChoices(gameData, true, Epilogue.MAY_THEN_AUTO_PASS,
                        TriggerTargetQueue.ETB_SPELL_TARGET);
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
                yield queueSupport.continueQueuedChoices(gameData, true, Epilogue.MAY_THEN_AUTO_PASS,
                        TriggerTargetQueue.DAY_NIGHT_ATTACHMENT);
            }
            case PermanentChoiceContext.PucasMischiefOwnTarget pmot -> beginPucasMischiefOpponentTarget(gameData,
                    chosenId, pmot);
            case PermanentChoiceContext.PucasMischiefOpponentTarget pmot -> {
                finishPucasMischief(gameData, chosenId, pmot);
                yield continueAfterPucasMischief(gameData);
            }
            case PermanentChoiceContext.SagaChapterTarget sct -> sct.targetGroups().isEmpty()
                    ? finishSagaChapterTarget(gameData, chosenId, sct)
                    : advanceSagaChapterMultiTarget(gameData, chosenId, sct);
            case PermanentChoiceContext.SagaChapterPlayerTarget scpt -> {
                finishSagaChapterPlayerTarget(gameData, chosenId, scpt);
                yield queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                        TriggerTargetQueue.SAGA_CHAPTER_PLAYER, TriggerTargetQueue.SAGA_CHAPTER);
            }
            case PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger playerTarget -> {
                graveyardTargetingService.chooseTargetPlayersGraveyardCards(gameData, chosenId, playerTarget);
                // With no matching card the ability went on the stack targeting the player alone: it ends as its
                // card choice would have.
                yield gameData.interaction.isAwaitingInput() ? Epilogue.NONE
                        : queueSupport.continueQueuedChoices(gameData, false,
                        Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES, TriggerTargetQueue.SAGA_CHAPTER_GRAVEYARD,
                        TriggerTargetQueue.SPELL_GRAVEYARD_TARGET);
            }
            case PermanentChoiceContext.StackedModalTriggerTarget stackedModalTarget -> {
                stackedModalTriggerService.recordTargetChosen(gameData, chosenId, stackedModalTarget);
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            case PermanentChoiceContext.ModeChoosingOpponent modeChoosingOpponent -> {
                stackedModalTriggerService.recordModeChooser(gameData, chosenId, modeChoosingOpponent);
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            default -> throw new IllegalStateException("Not a trigger target choice: " + context);
        };
    }

    /**
     * Finishes an ability the stack door parked for its target ({@code TriggeredAbilityStackService.finishParked}): the
     * chosen permanent, player, or graveyard or exiled card, or no target when its controller declined an optional one.
     * A target that no longer exists leaves the ability with no legal target, and it is removed (CR 603.3d).
     */
    private void finishParkedTarget(GameData gameData, UUID chosenId, PermanentChoiceContext.AttackTriggerTarget att) {
        Permanent target = gameQueryService.findPermanentById(gameData, chosenId);
        boolean exiledCard = target == null && gameQueryService.findCardInExileById(gameData, chosenId) != null;
        boolean player = target == null && gameData.playerIdToName.containsKey(chosenId);
        boolean graveyardCard = target == null && !exiledCard && !player
                && gameQueryService.findCardInGraveyardById(gameData, chosenId) != null;
        boolean spell = target == null && !exiledCard && !player && !graveyardCard
                && gameData.stack.stream().anyMatch(stacked -> stacked.isIdentifiedBy(chosenId));
        boolean declined = player && chosenId.equals(att.controllerId())
                && triggeredAbilityQueueService.isOptionalSingleTarget(att.sourceCard(), att.effects());
        if (declined) {
            triggeredAbilityStackService.finishParked(gameData, att.triggerRecord(), entry -> {
                entry.replaceEffectsToResolve(att.effects());
                entry.setTargetId(null);
                entry.setNonTargeting(false);
            });
            gameLogService.append(gameData, GameLog.cardThen(att.sourceCard(), "'s ability targets nothing."));
            return;
        }
        if (target == null && !player && !exiledCard && !graveyardCard && !spell) {
            gameLogService.append(gameData, GameLog.cardThen(att.sourceCard(), "'s ability has no valid target."));
            return;
        }
        TargetFilter targetFilter = exiledCard || graveyardCard || spell ? null
                : triggeredAbilityQueueService.targetFilterOf(att);
        triggeredAbilityStackService.finishParked(gameData, att.triggerRecord(), entry -> {
            entry.replaceEffectsToResolve(att.effects());
            entry.setTargetId(chosenId);
            entry.setNonTargeting(false);
            entry.setTargetZone(null);
            if (exiledCard || graveyardCard) {
                entry.setTargetZone(graveyardCard ? Zone.GRAVEYARD : Zone.EXILE);
            } else if (spell) {
                entry.setTargetZone(Zone.STACK);
            } else if (targetFilter != null) {
                entry.setTargetFilter(targetFilter);
            }
        });
        gameLogService.append(gameData, GameLog.builder().card(att.sourceCard())
                .text("'s ability targets ").text(queueSupport.targetDisplayName(gameData, chosenId)).text(".")
                .build());
    }

    /**
     * Finishes a modal enters ability the stack door parked for its chosen mode's target: the chosen permanent, player
     * or exiled card, or no target when its controller declined an optional one. A target that no longer exists
     * leaves the ability parked with no valid target.
     */
    private void finishEntersTrigger(GameData gameData, UUID permanentId,
                                     PermanentChoiceContext.EntersTriggerTarget ett) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        boolean isExiledCardTarget = target == null
                && gameQueryService.findCardInExileById(gameData, permanentId) != null;
        boolean isPlayerTarget = target == null && gameData.playerIdToName.containsKey(permanentId);
        boolean declined = hasOptionalSingleTarget(ett.sourceCard(), ett.effects())
                && isPlayerTarget
                && permanentId.equals(ett.controllerId());
        if (target != null || isPlayerTarget || isExiledCardTarget) {
            // The chosen mode's target: the ability the stack door parked for its mode goes on the stack with it.
            triggeredAbilityStackService.finishParked(gameData, ett.triggerRecord(), ett.sourceCard(), entry -> {
                entry.replaceEffectsToResolve(ett.effects());
                entry.setNonTargeting(false);
                entry.setTargetId(declined ? null : permanentId);
                entry.setTargetZone(isExiledCardTarget ? Zone.EXILE : null);
            });
            if (declined) {
                gameLogService.append(gameData, GameLog.cardThen(ett.sourceCard(), "'s ability targets nothing."));
            } else {
                GameText targetName = queueSupport.targetDisplayName(gameData, permanentId);
                gameLogService.append(gameData, GameLog.builder().card(ett.sourceCard())
                        .text("'s ability targets ").text(targetName).text(".").build());
            }
        } else {
            gameLogService.append(gameData, GameLog.cardThen(ett.sourceCard(), "'s ability has no valid target."));
        }
    }

    private boolean hasOptionalSingleTarget(Card card, List<CardEffect> effects) {
        if (effects.stream().anyMatch(effect -> effect instanceof OptionalTargetEffect
                || effect.hasOptionalTarget())) {
            return true;
        }
        return card.getTargetGroups().stream()
                .filter(target -> effects.stream().anyMatch(effect -> isBoundToTargetGroup(card, effect,
                        target.getIndex())))
                .anyMatch(target -> target.getMinTargets() == 0 && target.getMaxTargets() == 1);
    }

    /** Whether the effect belongs to the card's target group. */
    private static boolean isBoundToTargetGroup(Card card, CardEffect effect, int targetIndex) {
        return card.getEffectTargetIndex(effect) == targetIndex;
    }

    /** Finishes an enters ability the stack door parked for its chosen mode's spell target. */
    private void finishETBSpellTargetTrigger(GameData gameData, UUID cardId,
                                             PermanentChoiceContext.ETBSpellTargetTrigger etbStt) {
        Permanent targetPermanent = gameQueryService.findPermanentById(gameData, cardId);
        GameText targetName = targetPermanent == null ? GameText.empty()
                : GameText.of(FaceDownVisibility.ref(gameData, targetPermanent));
        Zone targetZone = targetPermanent == null ? Zone.STACK : null;
        if (targetPermanent == null) {
            for (StackEntry se : gameData.stack) {
                if (se.isIdentifiedBy(cardId)) {
                    targetName = GameText.of(FaceDownVisibility.ref(gameData, se));
                    break;
                }
            }
        }

        // The chosen mode's spell target: the ability the stack door parked for its mode goes on the stack with it.
        triggeredAbilityStackService.finishParked(gameData, etbStt.triggerRecord(), etbStt.sourceCard(), entry -> {
            entry.replaceEffectsToResolve(etbStt.effects());
            entry.setNonTargeting(false);
            entry.setTargetId(cardId);
            entry.setTargetZone(targetZone);
        });
        gameLogService.append(gameData, GameLog.builder().card(etbStt.sourceCard()).text("'s ETB ability targets ")
                .text(targetName).text(".").build());
        log.info("Game {} - {} ETB spell-target trigger targets {}", gameData.id, etbStt.sourceCard().getName(),
                targetName);
    }

    /** Attaches an Aura that enchants a player to the chosen player as day and night transform it. */
    private void attachDayNightAura(GameData gameData, UUID chosenId,
                                    PermanentChoiceContext.DayNightTransformAttachment dnta) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, dnta.permanentId());
        if (permanent != null && permanent.getCard().isAura() && permanent.getCard().isEnchantPlayer()) {
            permanent.setAttachedTo(chosenId);
            permanent.setTimestamp(gameData.nextTimestamp());
            gameLogService.append(gameData, GameLog.builder().card(permanent.getCard()).text(" attaches to ")
                    .text(queueSupport.targetDisplayName(gameData, chosenId)).text(".").build());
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
            return continueAfterPucasMischief(gameData);
        }

        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.PucasMischiefOpponentTarget(
                pmot.sourceCard(), pmot.controllerId(), pmot.effects(), pmot.sourcePermanentId(), permanentId,
                pmot.triggerRecord()));
        playerInputService.beginPermanentChoice(gameData, pmot.controllerId(), validOpponentTargets,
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

    private Epilogue continueAfterPucasMischief(GameData gameData) {
        return queueSupport.continueQueuedChoices(gameData, true, Epilogue.MAY_THEN_AUTO_PASS,
                TriggerTargetQueue.PUCAS_MISCHIEF);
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
            GameText targetName = queueSupport.targetDisplayName(gameData, chosenId);
            gameLogService.append(gameData, GameLog.builder().card(sct.sourceCard())
                    .text("'s chapter " + sct.chapterName() + " targets ").text(targetName).text(".").build());
            log.info("Game {} - {} chapter {} targets {}", gameData.id, sct.sourceCard().getName(), sct.chapterName(),
                    targetName);
        }
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        return queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                TriggerTargetQueue.SAGA_CHAPTER);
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
        triggeredAbilityQueueService.processNextSagaChapterTarget(gameData);
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        return queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                TriggerTargetQueue.SAGA_CHAPTER);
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
