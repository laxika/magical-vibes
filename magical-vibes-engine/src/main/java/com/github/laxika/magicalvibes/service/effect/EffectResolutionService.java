package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.TextChangedEffects;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.condition.ColorSpentToCast;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardMatches;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardManaValueIsUncrossedChosenDigit;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasSubtype;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.TriggeringSpellMatches;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.SnowManaSpentToCast;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.condition.OpponentAttacksWithAtLeastCreatures;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnlessPaysEffectHandler;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.StackResolutionService;
import com.github.laxika.magicalvibes.service.battlefield.DeathReplacementChoicePending;
import com.github.laxika.magicalvibes.service.effect.normalfx.CoinFlipChoicePending;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.event.VisualCueService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Resolves the effects of spells and abilities as they come off the stack.
 *
 * <p>Iterates through each {@link CardEffect} on a {@link StackEntry}, delegating to the
 * appropriate {@link EffectHandler} via the {@link EffectHandlerRegistry}. Handles conditional
 * effects (e.g. metalcraft, equipped) by re-evaluating their conditions at resolution time
 * per the intervening-if-clause rule, and conditional replacement effects by selecting the
 * base or upgraded effect based on the current game state. Condition evaluation is delegated
 * to {@link ConditionEvaluationService}.</p>
 *
 * <p>Supports asynchronous resolution: when an effect requires player input (e.g. proliferate
 * choices, X value selection), resolution pauses and stores resumption state on the
 * {@link GameData} so that {@link #resolveEffectsFrom} can continue from where it left off.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EffectResolutionService {
    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.replacement.HeldMoveService heldMoveService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport copySupport;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private DepartureService departureService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private UnlessPaysEffectHandler unlessPaysEffectHandler;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.target.TargetLegalityService targetLegalityService;

    private final ConditionEvaluationService conditionEvaluationService;
    private final EffectHandlerRegistry registry;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport damageSupport;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.SacrificePermanentsEffectHandler sacrificePermanentsEffectHandler;
    private final GameOutcomeService gameOutcomeService;
    private final com.github.laxika.magicalvibes.service.replacement.DamageJournalService damageJournalService;
    // ObjectProvider breaks the construction-time cycle StateBasedActionService -> LegendRuleService
    // -> PlayerInputService -> (interaction handlers) -> EffectResolutionService.
    private final ObjectProvider<StateBasedActionService> stateBasedActionService;
    // Resolution resumes from input handlers after StackResolutionService has returned.
    private final ObjectProvider<StackResolutionService> stackResolutionService;
    private final VisualCueService visualCueService;

    /** The index of a resolution parked behind a nested one before the effect that began it has ended. */
    private static final int RESUMES_AFTER_CURRENT_EFFECT = -1;

    /**
     * Resolves all effects on the given stack entry from the beginning.
     *
     * @param gameData the current game state
     * @param entry    the stack entry whose effects should be resolved
     */
    public void resolveEffects(GameData gameData, StackEntry entry) {
        resolveEffectsFrom(gameData, entry, 0);
    }

    /**
     * Resolves {@code nested} as part of the resolution that is parked for an answer ({@link
     * GameData#pendingEffectResolutionEntry}): an optional action that resolution offered is carried out in it
     * (CR 608.2d), by an entry of its own that says who acts and on what, and nothing is put on the stack. The parked
     * resolution is set aside ({@link GameData#parkedOuterResolutions}) and is the pending one again once {@code
     * nested} has finished, which may be after {@code nested} itself stopped for an answer; the caller's epilogue
     * resumes it. With nothing parked, {@code nested} resolves on its own. Whether the parked resolution runs its
     * effect again is already in the index it resumes at, and the "you may" it may still be waiting for (a payment a
     * mana ability was activated under, CR 605.3a) is its own, so its {@link GameData#rerunCurrentEffectAfterInteraction}
     * and {@link GameData#resolvingMayEffectFromStack} are no answers of {@code nested}'s: they are set aside while
     * {@code nested} resolves, and back once it has finished, also when it stopped for an answer in between.
     */
    public void resolveNestedInParkedResolution(GameData gameData, StackEntry nested) {
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (parked == null) {
            resolveEffects(gameData, nested);
            return;
        }
        gameData.parkedOuterResolutions.push(new GameData.ParkedResolution(parked,
                gameData.pendingEffectResolutionIndex, nested, gameData.rerunCurrentEffectAfterInteraction,
                gameData.resolvingMayEffectFromStack));
        gameData.pendingEffectResolutionEntry = null;
        gameData.pendingEffectResolutionIndex = 0;
        gameData.rerunCurrentEffectAfterInteraction = false;
        gameData.resolvingMayEffectFromStack = false;
        resolveEffects(gameData, nested);
    }

    /**
     * Resolves {@code nested}, an entry of its own for an ability that applies as part of what is happening now and
     * uses no stack (an "as this Equipment becomes attached" choice), inside whatever resolution is under
     * way. With a resolution parked for an answer this is {@link #resolveNestedInParkedResolution}. With one resolving,
     * a {@code nested} that stopped for an answer before its last step is resumed first once the resolving one has
     * finished the effect that began it; that one then goes on with its next effect.
     */
    public void resolveNestedInCurrentResolution(GameData gameData, StackEntry nested) {
        StackEntry resolving = gameData.resolvingEntry;
        if (resolving == null) {
            if (gameData.pendingEffectResolutionEntry != null) {
                resolveNestedInParkedResolution(gameData, nested);
            } else {
                resolveEffects(gameData, nested);
            }
            return;
        }
        resolveEffects(gameData, nested);
        if (gameData.pendingEffectResolutionEntry == nested) {
            // The resolving entry parks behind it as its effect ends (resolveEffectsLoop).
            gameData.parkedOuterResolutions.push(
                    new GameData.ParkedResolution(resolving, RESUMES_AFTER_CURRENT_EFFECT, nested));
        }
    }

    /**
     * Resumes Word of Command once the card it chose has been played and, as a spell, has left the stack. Returns
     * whether it did.
     */
    public boolean resumeWordOfCommandIfReady(GameData gameData) {
        StackEntry pendingEntry = gameData.wordOfCommandPendingResolutionEntry;
        if (pendingEntry == null || gameData.wordOfCommandCastingCard) {
            return false;
        }
        if (gameData.wordOfCommandAwaitingCardResolution
                && gameData.stack.stream().anyMatch(entry -> entry.getCard() != null
                && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(entry.getCard().getId()))) {
            return false;
        }

        gameData.wordOfCommandAwaitingCardResolution = false;
        gameData.wordOfCommandPendingResolutionEntry = null;
        gameData.wordOfCommandCardId = null;
        if (gameData.wordOfCommandControllerPlayerId != null && gameData.wordOfCommandControlledPlayerId != null) {
            gameData.endPlayerControl(gameData.wordOfCommandControllerPlayerId,
                    gameData.wordOfCommandControlledPlayerId);
        }
        gameData.wordOfCommandControllerPlayerId = null;
        gameData.wordOfCommandControlledPlayerId = null;
        gameData.pendingEffectResolutionEntry = pendingEntry;
        gameData.pendingEffectResolutionIndex = gameData.wordOfCommandPendingResolutionIndex;
        gameData.wordOfCommandPendingResolutionIndex = 0;
        resolveEffectsFrom(gameData, pendingEntry, gameData.pendingEffectResolutionIndex);
        return true;
    }

    /**
     * Resumes resolving effects on the given stack entry starting from the specified index.
     *
     * <p>Called after an asynchronous player input (e.g. proliferate choice, X value selection)
     * completes, to continue resolving the remaining effects of the same spell or ability.
     * If another effect requires input, resolution pauses again and stores the new resumption
     * index on {@link GameData}.</p>
     *
     * @param gameData   the current game state
     * @param entry      the stack entry whose effects are being resolved
     * @param startIndex the zero-based index of the first effect to resolve
     */
    public void resolveEffectsFrom(GameData gameData, StackEntry entry, int startIndex) {
        UUID previousTriggeredAbilityControllerId = gameData.currentlyResolvingTriggeredAbilityControllerId;
        StackEntry previousResolvingEntry = gameData.resolvingEntry;
        gameData.resolvingEntry = entry;
        gameData.bindAwaitedGraveyardEntry(entry);
        if (entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            gameData.currentlyResolvingTriggeredAbilityControllerId = entry.getControllerId();
        }
        // CR 704.3 / 104.3b — defer the player-loss state-based action until this whole resolution
        // ends (see GameData.deferPlayerLossCheck). The depth counter keeps the suppression in place
        // across nested sub-resolutions (e.g. Kinship, counter riders) so that a nested completion
        // does not re-enable the loss check for the enclosing spell/ability mid-resolution.
        gameData.effectResolutionDepth++;
        gameData.deferPlayerLossCheck = true;
        // A mana ability resolving through steps holds what triggers as it resolves, even resumed after an answer,
        // until a player would next receive priority (CR 603.3).
        if (entry.isManaAbility()) {
            gameData.manaAbilityResolutionDepth++;
        }
        visualCueService.beginResolution(gameData, entry);
        try {
            resolveEffectsLoop(gameData, entry, startIndex);
        } finally {
            visualCueService.endResolution(gameData);
            if (entry.isManaAbility()) {
                gameData.manaAbilityResolutionDepth--;
            }
            gameData.effectResolutionDepth--;
            // Finalize only when unwinding the outermost frame AND the resolution is not paused for
            // player input (pendingEffectResolutionEntry set). On a pause the flag stays set so the
            // suppression survives until the resumed resolution drains and completes here.
            if (gameData.effectResolutionDepth == 0 && gameData.pendingEffectResolutionEntry == null) {
                gameData.endPausedSimultaneousTokenEntry();
                // The last damage event's lifelink, gained before the loss check below so it counts
                // toward the controller's life total.
                damageSupport.endDamageEvent(gameData);
                gameData.deferPlayerLossCheck = false;
                if (gameData.currentlyResolvingControllerId == null) {
                    stackResolutionService.getObject().completeDeferredSpellResolution(gameData, entry);
                    // Async-resumed resolution: the interaction handler that re-entered here ran the
                    // state-based check *before* resuming, so damage/counters dealt by the resumed
                    // effects (e.g. Flameblast Dragon's X, Roar of the Crowd's counted damage) have
                    // not yet been checked. Run the single-kill-site SBA now (it also covers the
                    // deferred player-loss check). Synchronous stack resolution instead runs SBA
                    // itself in StackResolutionService right after the effect list finishes, so only
                    // the player-loss check is needed here.
                    stateBasedActionService.getObject().performStateBasedActions(gameData);
                } else {
                    gameOutcomeService.checkWinCondition(gameData);
                }
            }
            gameData.currentlyResolvingTriggeredAbilityControllerId = previousTriggeredAbilityControllerId;
            gameData.resolvingEntry = previousResolvingEntry;
        }
    }

    /**
     * {@code effect} of the resolving spell {@code entry} read through a global color-word change (Swirl the Mists,
     * CR 612.1). A change made to the spell itself is in the effect already; both are applied to the printed effect
     * again, so that the newer one comes last (CR 613.7).
     */
    private static CardEffect readThroughGlobalWordChange(GameData gameData, StackEntry entry, CardEffect effect) {
        List<TextReplacement> global = TextChangeTransformer.globalColorWordReplacements(gameData);
        if (global.isEmpty()) {
            return effect;
        }
        List<TextReplacement> own = gameData.spellTextReplacements.getOrDefault(entry.getCard().getId(), List.of());
        return own.isEmpty() ? TextChangeTransformer.transform(effect, global)
                : TextChangeTransformer.transform(TextChangedEffects.printed(effect), own, global);
    }

    private void resolveEffectsLoop(GameData gameData, StackEntry entry, int startIndex) {
        SimultaneousEventBatch simultaneousEvent = new SimultaneousEventBatch(gameData);
        try {
            resolveEffectsLoop(gameData, entry, startIndex, simultaneousEvent);
        } finally {
            simultaneousEvent.close();
        }
    }

    private void resolveEffectsLoop(GameData gameData, StackEntry entry, int startIndex,
                                    SimultaneousEventBatch simultaneousEvent) {
        // A step that ended on a pending departure (DepartureService.departAsStep) parked the resolution at the
        // step after it; that departure happens, and its results are recorded, before the next step resolves.
        if (departureService != null && !departureService.finishStepDeparture(gameData, entry)) {
            parkResolution(gameData, entry, startIndex);
            return;
        }
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (int i = startIndex; i < effects.size(); i++) {
            // A game that ended (a player won, it is a draw) ends at once (CR 104.1): no later step happens.
            if (gameData.gameResult != null) {
                return;
            }
            // Tokens whose creation paused for an answer enter with the rest of their step's creations; once the
            // resolution goes on to another step, that event is over.
            gameData.endSimultaneousTokenEntryPausedIn(entry, entry.damageEventAt(i));
            // A new damage event ends the open one first; held simultaneous damage that prompts its
            // player brings the resolution back to this effect once answered.
            if (!damageSupport.beginDamageEvent(gameData, entry, i)) {
                parkResolution(gameData, entry, i);
                return;
            }
            simultaneousEvent.enter(entry, i);
            CardEffect effect = effects.get(i);
            CardEffect effectToResolve = effect;
            int effectOccurrence = 0;
            for (int previous = 0; previous < i; previous++) {
                if (TextChangedEffects.printed(effects.get(previous)) == TextChangedEffects.printed(effect)) {
                    effectOccurrence++;
                }
            }
            int resolvingTargetGroup = (entry.getCard() == null ? -1 : entry.getCard().getEffectTargetIndex(effect, effectOccurrence));
            entry.setResolvingEffectTargetGroup(resolvingTargetGroup >= 0 ? resolvingTargetGroup : null);
            if (entry.getCard() != null
                    && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                    && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY) {
                effect = readThroughGlobalWordChange(gameData, entry, effect);
                effectToResolve = effect;
            }

            // Resolution-time conditions that depend on the target (e.g. TargetPermanentMatches)
            // must see this effect's group target, not the raw entry.targetId — for a multi-target
            // spell the target lives in the flat targetIds list and is only remapped below. Build
            // the condition context against the group's chosen target up front.
            ConditionContext conditionContext = ConditionContext.forStackEntry(entry);
            if (entry.getCard() != null && entry.getCard().getEffectTargetIndex(effect) >= 0) {
                List<UUID> conditionTargets = entry.targetsForEffect(effect);
                if (!conditionTargets.isEmpty()) {
                    conditionContext = conditionContext.withTargetId(conditionTargets.getFirst());
                }
            }
            // "If that creature was a Villain" reads the card that triggered the ability; "if it shares a mana value" the
            // land a land-play event was about, which the entry keeps as its triggering card.
            if (conditionContext.triggeringCard() == null && readsTriggeringCard(effect)) {
                Card triggeringCard = entry.getTriggeringCardId() != null
                        ? gameQueryService.findCardById(gameData, entry.getTriggeringCardId())
                        : entry.triggeringSpellOrCard();
                if (triggeringCard != null) {
                    conditionContext = conditionContext.withTriggeringCard(triggeringCard);
                }
            }

            // "If that land is a Forest": a triggering permanent that has left the battlefield is read as it last
            // existed there (CR 608.2h).
            if (conditionContext.triggeringCard() == null && entry.getTriggeringPermanentId() != null
                    && readsTriggeringPermanentSubtype(effect)
                    && gameQueryService.findPermanentById(gameData, entry.getTriggeringPermanentId()) == null) {
                conditionContext = conditionContext.withTriggeringCard(entry.getTriggeringPermanentLastKnownCard());
            }

            // Conditional wrapper: its condition is judged as the effect resolves (an intervening "if" again, CR 603.4)
            if (effect instanceof ConditionalEffect conditional) {
                boolean evaluatedWhenEtbTriggered = entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && (conditional.condition() instanceof ColorSpentToCast
                        || conditional.condition() instanceof SnowManaSpentToCast);
                if (!evaluatedWhenEtbTriggered
                        && !isConditionMet(gameData, entry, conditional.condition(), conditionContext)) {
                    gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                            "'s " + conditional.conditionName() + " ability does nothing ("
                                    + conditional.conditionNotMetReason() + ")."));
                    log.info("Game {} - {} condition no longer met for {}", gameData.id,
                            conditional.conditionName(), entry.getCard().getName());
                    continue;
                }
                effectToResolve = conditional.wrapped();
            } else if (effect instanceof ConditionalReplacementEffect replacement) {
                effectToResolve = conditionEvaluationService.isMet(gameData, replacement.condition(),
                        conditionContext)
                        ? replacement.upgradedEffect()
                        : replacement.baseEffect();
                if (effectToResolve != null) {
                    entry.replaceEffectToResolve(i, effectToResolve);
                    effects = entry.getEffectsToResolve();
                }
            }

            // CR 603.4 — a "you may" around its ability's intervening "if" isn't asked once the "if" is false: the
            // ability does nothing. An "if" of the effect inside a "you may" is judged after the choice.
            if (effectToResolve instanceof MayEffect may
                    && may.wrapped() instanceof ConditionalEffect conditional
                    && isInterveningIfOf(gameData, entry, conditional.condition())
                    && !conditionEvaluationService.isMet(gameData, conditional.condition(), conditionContext,
                    entry.getEventValue())) {
                continue;
            }

            // A "you may" whose target group allows zero targets ("up to one target") still offers its
            // choice when no target was chosen; only the target-dependent part is then skipped.
            if (effectToResolve instanceof MayEffect may
                    && may.elseEffect() == null
                    && !entry.isNonTargeting()
                    && !may.resolvesWhenTargetIllegal()
                    && may.targetSpec().declaredTarget() != null
                    && resolvingTargetGroup >= 0
                    && entry.everyTargetForEffect(effect).isEmpty()
                    && entry.getTargetCardIds().isEmpty()
                    && !(resolvingTargetGroup < entry.getCard().getTargetGroups().size()
                    && entry.getCard().getTargetGroups().get(resolvingTargetGroup).getMinTargets() == 0)
                    && !(entry.getTargetId() != null && entry.getTargetIds().isEmpty()
                    && entry.getCard().getTargetGroups().size() == 1)) {
                continue;
            }

            if (effectToResolve instanceof MayEffect may
                    && shouldSkipAcceptedOncePerTurnMay(gameData, entry, may)) {
                log.info("Game {} - {}'s once-per-turn may ability already resolved", gameData.id,
                        entry.getCard().getName());
                continue;
            }

            // Fabricate (CR 702.123a): "you may put N +1/+1 counters on it. If you don't, create
            // Servos." With the permanent gone the counters can't be put on it, so you don't (CR 608.2d).
            if (effectToResolve instanceof MayEffect may && gameData.resolvedMayAccepted == null
                    && may.elseEffect() != null
                    && may.wrapped() instanceof PutCountersEffect counters
                    && counters.subject() instanceof PermanentSubject.Source
                    && entry.getSourcePermanentId() != null
                    && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) == null) {
                effectToResolve = may.elseEffect();
            }

            if (effectToResolve instanceof MayEffect may && gameData.resolvedMayAccepted != null) {
                boolean accepted = gameData.resolvedMayAccepted;
                gameData.resolvedMayAccepted = null;
                if (accepted) {
                    effectToResolve = may.wrapped();
                    log.info("Game {} - Player accepted may ability from {} — resolving inner effect",
                            gameData.id, entry.getCard().getName());
                } else if (may.elseEffect() != null) {
                    // "If you don't / Otherwise, [effect]" — the decline half of the choice.
                    effectToResolve = may.elseEffect();
                    log.info("Game {} - Player declined may ability from {} — resolving else effect",
                            gameData.id, entry.getCard().getName());
                } else {
                    log.info("Game {} - Player declined may ability from {} — skipping",
                            gameData.id, entry.getCard().getName());
                    continue;
                }
            }

            if (effectToResolve instanceof ConditionalEffect conditional) {
                boolean conditionMet = conditionEvaluationService.isMet(gameData, conditional.condition(),
                        conditionContext, entry.getEventValue());
                if (conditional.condition() instanceof OpponentAttacksWithAtLeastCreatures attacks) {
                    int departed = attacks.countsRemovedAttackers() ? (int) conditionEvaluationService
                            .countDepartedDeclaredAttackersAtController(gameData, conditionContext,
                                    attacks.includePlaneswalkers(), entry.getAttackingPermanentSnapshots()) : 0;
                    conditionMet = conditionEvaluationService.isMet(gameData, new OpponentAttacksWithAtLeastCreatures(
                            Math.max(0, attacks.minimum() - departed),
                            attacks.includePlaneswalkers(), attacks.countsRemovedAttackers()),
                            conditionContext, entry.getEventValue());
                }
                if (!conditionMet) {
                    continue;
                }
                effectToResolve = conditional.wrapped();
            }

            // A resolution-time may can contain a conditional replacement (for example, a
            // monarch-dependent choice whose accepted branch is selected only after the may
            // prompt). Resolve that wrapper after the player has answered it.
            if (effectToResolve instanceof ConditionalReplacementEffect replacement) {
                effectToResolve = conditionEvaluationService.isMet(gameData, replacement.condition(),
                        conditionContext)
                        ? replacement.upgradedEffect()
                        : replacement.baseEffect();
                if (effectToResolve != null) {
                    entry.replaceEffectToResolve(i, effectToResolve);
                    effects = entry.getEffectsToResolve();
                }
            }

            // A resolution-time may-pay/may wrapper can expose an intervening conditional only
            // after the re-entry branches above have unwrapped it. Apply the same condition logic
            // here before dispatching the now-unwrapped effect.
            if (effectToResolve != effect && effectToResolve instanceof ConditionalEffect conditional) {
                if (!conditionEvaluationService.isMet(gameData, conditional.condition(), conditionContext,
                        entry.getEventValue())) {
                    gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                            "'s " + conditional.conditionName() + " ability does nothing ("
                                    + conditional.conditionNotMetReason() + ")."));
                    log.info("Game {} - {} condition no longer met for {}", gameData.id,
                            conditional.conditionName(), entry.getCard().getName());
                    continue;
                }
                effectToResolve = conditional.wrapped();
            }

            // Sequence expansion: splice the steps into this entry's effect list so they resolve
            // in order through this same loop (pause/resume and nested wrappers work unchanged).
            if (effectToResolve instanceof SequenceEffect sequence) {
                entry.spliceSequenceSteps(i, sequence.steps(), sequence.simultaneous());
                effects = entry.getEffectsToResolve();
                continue;
            }

            // Multi-target support: set entry.targetId to this effect's group target based on
            // the Card's TargetGroup declarations (StackEntry.targetsForEffect slices the flat
            // target list by group). Single-target handlers read the remapped targetId; handlers
            // that support several targets per group consult targetsForEffect themselves.
            int targetIdx = resolvingTargetGroup;
            UUID savedTargetId = entry.getTargetId();
            if (targetIdx >= 0) {
                List<UUID> groupTargets = entry.targetsForEffect(effect);
                if (!groupTargets.isEmpty()) {
                    entry.setTargetIdForEffectResolution(groupTargets.getFirst());
                } else if (targetIdx > 0 && entry.getTargetIds().isEmpty()
                        && effect.targetSpec().declaredTarget() != null
                        && !choseGraveyardTargetsForTrigger(entry, effect)) {
                    continue;
                }
            }

            boolean skipEffect = false;
            if (effectToResolve instanceof MayEffect may
                    && may.choicePlayer() == MayChoicePlayer.TARGET_PLAYER
                    && may.wrapped() instanceof SacrificePermanentsEffect sacrifice
                    && sacrifice.player().declaresTarget()
                    && entry.getTargetId() != null
                    && !sacrificePermanentsEffectHandler.hasLegalSacrificeChoice(
                    gameData, entry, sacrifice, entry.getTargetId())) {
                if (may.elseEffect() == null) {
                    skipEffect = true;
                } else if (may.elseEffect() instanceof SequenceEffect sequence) {
                    entry.spliceSequenceSteps(i, sequence.steps(), sequence.simultaneous());
                    skipEffect = true;
                } else {
                    effectToResolve = may.elseEffect();
                }
            }

            // CR 118.12a — "[do X] unless [a player pays]": the payer's answer, kept on this entry so no other
            // question answered meanwhile can take it, or a payment they had no way to make (CR 118.3, 608.2d),
            // chooses the branch, which is put next as this resolution's next step: a wrapper in it (an "if" on the
            // "if you do", a "you may") is judged there as at the top level.
            boolean waitsForPayment = false;
            if (!skipEffect && effectToResolve instanceof UnlessPaysEffect unless && unlessPaysEffectHandler != null) {
                // Every payer the subject names is asked in turn (CR 101.4); the branch comes after the last answer.
                UnlessPaysEffectHandler.Step step = unlessPaysEffectHandler.nextStep(gameData, entry, unless, i);
                if (step == UnlessPaysEffectHandler.Step.NOTHING) {
                    // "For each [object] … unless" with every object paid for: only the payments made together.
                    List<CardEffect> payment = unlessPaysEffectHandler.paymentMadeTogether(gameData, entry, unless, i);
                    if (!payment.isEmpty()) {
                        entry.spliceSequenceSteps(i, payment, false);
                        effects = entry.getEffectsToResolve();
                    }
                    skipEffect = true;
                } else if (step == UnlessPaysEffectHandler.Step.PAYING) {
                    // A part of the payment asks a choice; this effect resumes once it is answered.
                    skipEffect = true;
                    waitsForPayment = true;
                } else if (step != UnlessPaysEffectHandler.Step.ASK) {
                    boolean paid = step == UnlessPaysEffectHandler.Step.PAID;
                    CardEffect branch = unlessPaysEffectHandler.branch(gameData, entry, unless, i, paid);
                    if (branch instanceof SequenceEffect sequence) {
                        entry.spliceSequenceSteps(i, sequence.steps(), sequence.simultaneous());
                    } else if (branch != null) {
                        entry.spliceSequenceSteps(i, List.of(branch), false);
                    }
                    // A ransom paid together: every chosen payment, one event, before the branch (CR 101.4, 608.2e);
                    // after "for each [object] … unless", those made for the objects that were paid for.
                    List<CardEffect> payment = unlessPaysEffectHandler.paymentMadeTogether(gameData, entry, unless, i);
                    if (!payment.isEmpty()) {
                        entry.spliceSequenceSteps(i, payment, false);
                    }
                    effects = entry.getEffectsToResolve();
                    skipEffect = true;
                }
            }

            if (!skipEffect) {
                entry.setResolvingEffectIndex(i);
                EffectHandler handler = registry.getHandler(effectToResolve);
                if (handler != null) {
                    beginCollectingSimultaneousDamage(gameData, entry, i);
                    damageJournalService.beginEffect(gameData, entry, i);
                    // CR 616.1: a creature this effect would kill may need its death replacement
                    // chosen before it leaves; a marked handler can then be stopped and run again. A
                    // handler nested inside another one closes the window, since the outer one has
                    // already begun.
                    boolean deathReplacementRerunWindow = gameData.effectResolutionDepth == 1
                            && handler instanceof AsksDeathReplacementsFirst marked
                            && marked.asksDeathReplacementsFirst(effectToResolve)
                            && (gameData.pendingEffectResolutionEntry == null
                            || gameData.pendingEffectResolutionEntry == entry);
                    gameData.deathReplacementsCanRerunEffect = deathReplacementRerunWindow;
                    // Krark's Thumb: the handler's first coin flip (or one after its last checkpoint) may stop
                    // it while its player chooses which results to ignore; it is then resolved again and reads
                    // those flips back. A wrapper that changes nothing before resolving its wrapped effect passes
                    // the window on to that effect's handler.
                    EffectHandler coinFlipHandler = handler;
                    CardEffect coinFlipEffect = effectToResolve;
                    while (coinFlipHandler instanceof ResolvesWrappedEffectFirst wrapper && coinFlipEffect != null) {
                        coinFlipEffect = wrapper.wrappedEffect(coinFlipEffect);
                        coinFlipHandler = coinFlipEffect == null ? null : registry.getHandler(coinFlipEffect);
                    }
                    boolean coinFlipRerunWindow = gameData.effectResolutionDepth == 1
                            && (coinFlipHandler instanceof ChoosesCoinFlipResultsFirst
                            || coinFlipHandler instanceof ChoosesCoinFlipResultsAtCheckpoints)
                            && (gameData.pendingEffectResolutionEntry == null
                            || gameData.pendingEffectResolutionEntry == entry);
                    gameData.coinFlipChoicesCanRerunEffect = coinFlipRerunWindow;
                    if (coinFlipRerunWindow) {
                        gameData.replayedCoinFlips = 0;
                    }
                    gameData.coinFlipCheckpointEffect = coinFlipRerunWindow
                            && coinFlipHandler instanceof ChoosesCoinFlipResultsAtCheckpoints ? coinFlipEffect : null;
                    // Only this step's own departure may end it on a pending question (CR 616.1): not one in a
                    // nested resolution, nor one a handler dispatches for another effect.
                    gameData.stepDepartureEffect = gameData.effectResolutionDepth == 1
                            && (gameData.pendingEffectResolutionEntry == null
                            || gameData.pendingEffectResolutionEntry == entry) ? effectToResolve : null;
                    boolean stoppedForDeathReplacement = false;
                    boolean stoppedForCoinFlipChoice = false;
                    // What one effect does is one event (CR 603.2c): the cards it moves together trigger "one or
                    // more" abilities once.
                    gameData.rulesEvents.beginBatch();
                    try {
                        handler.resolve(gameData, entry, effectToResolve);
                    } catch (DeathReplacementChoicePending pending) {
                        if (!deathReplacementRerunWindow) {
                            throw pending;
                        }
                        stoppedForDeathReplacement = true;
                    } catch (CoinFlipChoicePending pending) {
                        if (!coinFlipRerunWindow) {
                            throw pending;
                        }
                        stoppedForCoinFlipChoice = true;
                    } finally {
                        gameData.rulesEvents.endBatch();
                        gameData.deathReplacementsCanRerunEffect = false;
                        gameData.coinFlipChoicesCanRerunEffect = false;
                        gameData.coinFlipCheckpointEffect = null;
                        if (coinFlipRerunWindow && !stoppedForCoinFlipChoice) {
                            gameData.recordedCoinFlips.clear();
                            gameData.replayedCoinFlips = 0;
                            gameData.coinFlipResumePoint = 0;
                        }
                        gameData.stepDepartureEffect = null;
                        if (deathReplacementRerunWindow && !stoppedForDeathReplacement) {
                            gameData.chosenDeathReplacementsForRerun.clear();
                            DepartureService.discardAnsweredRerunBatch(gameData);
                        }
                        damageJournalService.endEffect(gameData);
                        gameData.collectingDamageEvent = null;
                    }
                } else {
                    log.warn("No handler for effect: {}", effectToResolve.getClass().getSimpleName());
                }
            }

            // Restore original targetId after multi-target override
            if (targetIdx >= 0) {
                entry.restoreTargetIdAfterEffectResolution(savedTargetId);
            }

            if (heldMoveService != null) heldMoveService.askNext(gameData);
            effects = entry.getEffectsToResolve();
            // A step that ended on a pending departure is done: the next step waits for the departure.
            boolean awaitsStepDeparture = DepartureService.awaitsStepDeparture(gameData, entry);
            // A mana ability resolves at once (CR 605.3b): a "you may" already waiting as it began, such as the payment
            // it was activated for, is asked once it has finished; it waits only for those it made.
            if (awaitsStepDeparture || gameData.waitingForSubgame || gameData.interaction.isAwaitingInput()
                    || gameData.pendingMayAbilities.size() > (entry.isManaAbility()
                    ? entry.getMayAbilitiesWaitingBefore() : 0)) {
                // Store state for resumption after async input completes.
                // X_VALUE_CHOICE and resolution-time MayEffect re-run the same effect on re-entry.
                boolean rerunCurrentEffect = !awaitsStepDeparture
                        && (gameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class) != null
                        || gameData.resolvingMayEffectFromStack
                        || gameData.rerunCurrentEffectAfterInteraction
                        || waitsForPayment);
                // A handler may replace the parent wrapper while resolving a nested effect (for
                // example Learn inside a conditional ETB or a declined may branch). Preserve that
                // handler replacement instead of restoring the transient unwrapped effect here.
                if (rerunCurrentEffect && effectToResolve != effect
                        && entry.getEffectsToResolve().get(i) == effect) {
                    entry.replaceEffectToResolve(i, effectToResolve);
                }
                GameData.ParkedResolution behindNested = gameData.parkedOuterResolutions.peek();
                if (behindNested != null && behindNested.entry() == entry
                        && behindNested.index() == RESUMES_AFTER_CURRENT_EFFECT
                        && gameData.pendingEffectResolutionEntry == behindNested.nested()) {
                    // A nested resolution this effect began stopped for an answer (resolveNestedInCurrentResolution):
                    // it goes on first, and this one after it with its next effect, this effect being done.
                    gameData.parkedOuterResolutions.pop();
                    gameData.parkedOuterResolutions.push(
                            new GameData.ParkedResolution(entry, i + 1, behindNested.nested()));
                    return;
                }
                gameData.pendingEffectResolutionEntry = entry;
                gameData.pendingEffectResolutionIndex = rerunCurrentEffect ? i : i + 1;
                return;
            }
        }
        gameData.endSimultaneousTokenEntryPausedIn(entry);
        if (!damageSupport.endOpenDamageEvent(gameData)) {
            parkResolution(gameData, entry, effects.size());
            return;
        }
        // The resolution this one was nested in is the pending one again (resolveNestedInParkedResolution).
        GameData.ParkedResolution outer = gameData.parkedOuterResolutions.peek();
        if (outer != null && outer.nested() == entry) {
            gameData.parkedOuterResolutions.pop();
            gameData.pendingEffectResolutionEntry = outer.entry();
            gameData.pendingEffectResolutionIndex = outer.index();
            gameData.rerunCurrentEffectAfterInteraction = outer.rerunsCurrentEffect();
            gameData.resolvingMayEffectFromStack = outer.resolvingMayEffectFromStack();
        } else {
            gameData.pendingEffectResolutionEntry = null;
            gameData.pendingEffectResolutionIndex = 0;
            if (gameData.effectResolutionDepth == 1) {
                // No resolution is left whose effect could run again: a flag still set here would make the next spell
                // or ability repeat the effect it stops at. One resolving inside a handler leaves that handler's alone.
                gameData.rerunCurrentEffectAfterInteraction = false;
            }
        }
        gameData.discardPaidAsCost = false;
        entry.setResolvingEffectIndex(-1);
        if (copySupport != null) copySupport.flushDeferredGraveyardCastCopies(gameData);
        entry.setResolvingEffectTargetGroup(null);
        // Cast-time mana snapshots (colors and kinds of mana spent) live until resolution truly finishes.
        // They must survive an async pause (e.g. a "you may" that re-runs a ColorSpentToCast
        // ConditionalEffect on resume, like Cankerous Thirst); StackResolutionService only clears
        // them when resolution is not paused, so clear here once the effect loop has fully drained.
        // A spell copy shares its original's card id, so its snapshots stay until the original resolves; the permanent a
        // spell becomes once its spliced text is followed still reads them.
        if (entry.getCard() != null && !entry.isCopy() && !entry.getEntryType().isPermanentSpell()
                && !isAbilityOfSpellStillOnStack(gameData, entry)) {
            gameData.clearSpellCastColorsSpent(entry.getCard().getId());
            gameData.clearSpellCastManaSpentByColor(entry.getCard().getId());
            gameData.clearSpellCastSnowManaSpent(entry.getCard().getId());
            gameData.clearSpellCastSnowManaSpentByColor(entry.getCard().getId());
            gameData.clearSpellCastTreasureManaSpent(entry.getCard().getId());
            gameData.clearSpellCastArtifactManaSpent(entry.getCard().getId());
            gameData.clearSpellCastCaveManaSpent(entry.getCard().getId());
            gameData.clearSpellCastDesertManaSpent(entry.getCard().getId());
            gameData.clearSpellCastManaSpentOnX(entry.getCard().getId());
        }
        // Lethally-damaged creatures die at the state-based action check that follows this
        // resolution (CR 704.5g/704.5h) — damage handlers only record marked damage.
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    /**
     * Holds one rules-event batch open across the steps of one simultaneous event ({@link StackEntry#damageEventAt}):
     * the steps of a {@code SequenceEffect.simultaneous} or the effects a card adds simultaneously. What they do
     * together is one event (CR 603.2c), so the cards they move are matched as one batch and a "one or more cards
     * leave your graveyard" ability triggers once. Permanents a step removes together join it rather than being an
     * isolated batch of their own ({@code PermanentRemovalService.beginPermanentLeaveBatch}), and the tokens the steps
     * create enter together ({@link GameData#beginSimultaneousTokenEntry}: The Pit's Angels and Demons), each step
     * starting with the earlier steps' tokens kept off the battlefield until the event ends. The batch
     * closes at the next event's first step, or when this resolution stops or ends; a step that waits for an answer
     * therefore splits its event's batch there, though not its token entry, which stays open across the answer and
     * holds its tokens' entry events back until it ends, so they are still matched as one batch.
     */
    private static final class SimultaneousEventBatch {

        private final GameData gameData;
        private boolean open;
        private int event;

        private SimultaneousEventBatch(GameData gameData) {
            this.gameData = gameData;
        }

        /** The effect at {@code index} of {@code entry} is about to resolve. */
        void enter(StackEntry entry, int index) {
            int stepEvent = entry.damageEventAt(index);
            if (open && stepEvent != event) {
                close();
            }
            if (!open && entry.isInSimultaneousDamageEvent(index)) {
                gameData.beginSimultaneousEventBatch();
                gameData.beginSimultaneousTokenEntry();
                open = true;
                event = stepEvent;
            }
            if (open) {
                gameData.hideSimultaneousTokenEntryTokens();
            }
        }

        void close() {
            if (open) {
                open = false;
                try {
                    gameData.endSimultaneousTokenEntry();
                } finally {
                    gameData.endSimultaneousEventBatch();
                }
            }
        }
    }

    private void parkResolution(GameData gameData, StackEntry entry, int resumeIndex) {
        gameData.pendingEffectResolutionEntry = entry;
        gameData.pendingEffectResolutionIndex = resumeIndex;
    }

    /**
     * A step of a simultaneous damage event holds the damage it starts until the event ends, so it
     * is dealt combined with the other steps' damage. A step resolved again replaces what it held.
     */
    private void beginCollectingSimultaneousDamage(GameData gameData, StackEntry entry, int index) {
        if (!entry.isInSimultaneousDamageEvent(index)) {
            return;
        }
        gameData.pendingSimultaneousDamage.removeIf(pending ->
                pending.event().equals(gameData.openDamageEvent) && pending.stepIndex() == index);
        gameData.collectingDamageEvent = gameData.openDamageEvent;
        gameData.collectingDamageStep = index;
    }

    private boolean shouldSkipAcceptedOncePerTurnMay(GameData gameData, StackEntry entry, MayEffect may) {
        if (entry.getSourcePermanentId() == null
                || !entry.marksOnceEachTurnAction()) {
            return false;
        }
        return gameData.resolvedMayAccepted == null
                && TriggeredAbilityStackService.actionTaken(gameData, entry);
    }

    /** Uses departure controller information for a creature referenced by a nontargeting trigger. */
    /**
     * Whether {@code effect} is an "if" on the triggering card ({@link TriggeringCardMatches},
     * {@link TriggeringCardManaValueIsUncrossedChosenDigit}), or a "you may" around one.
     */
    private static boolean readsTriggeringCard(CardEffect effect) {
        return switch (effect) {
            case ConditionalEffect conditional -> conditional.condition() instanceof TriggeringCardMatches
                    || conditional.condition() instanceof TriggeringCardManaValueIsUncrossedChosenDigit
                    || readsTriggeringCard(conditional.wrapped());
            case MayEffect may -> readsTriggeringCard(may.wrapped());
            default -> false;
        };
    }

    /**
     * Whether {@code effect} is an "if" or an "instead" on the triggering permanent's subtype
     * ({@link TriggeringPermanentHasSubtype}), or a "you may" around one.
     */
    private static boolean readsTriggeringPermanentSubtype(CardEffect effect) {
        return switch (effect) {
            case ConditionalEffect conditional -> conditional.condition() instanceof TriggeringPermanentHasSubtype
                    || readsTriggeringPermanentSubtype(conditional.wrapped());
            case ConditionalReplacementEffect replacement ->
                    replacement.condition() instanceof TriggeringPermanentHasSubtype;
            case MayEffect may -> readsTriggeringPermanentSubtype(may.wrapped());
            default -> false;
        };
    }

    private boolean isConditionMet(GameData gameData, StackEntry entry, Condition condition,
                                   ConditionContext context) {
        if (condition instanceof NotCondition not) {
            return !isConditionMet(gameData, entry, not.inner(), context);
        }
        // "If any of those cards shares a card type with that spell", "if it has the same mana value as the revealed
        // card": the triggering spell's types and mana value read as the ability resolves, the live spell or as it last
        // existed on the stack (CR 608.2h).
        if (condition instanceof HappenedThisWay happened && happened.cardFilter() != null) {
            condition = new HappenedThisWay(happened.kind(), happened.minimum(), null,
                    AmountEvaluationService.bindTriggeringSpellManaValue(gameData,
                            AmountEvaluationService.bindTriggeringSpellCardTypes(gameData, happened.cardFilter(),
                                    entry, gameQueryService), entry));
        }
        // "Copy that spell if it targets a permanent or player": the triggering spell as the ability resolves, the live
        // spell or as it last existed on the stack (CR 608.2h), judged from the ability's controller and source.
        if (condition instanceof TriggeringSpellMatches matches) {
            StackEntry spell = com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport
                    .triggeringSpell(gameData, entry);
            Permanent source = entry.getSourcePermanentId() == null ? null
                    : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            return spell != null && targetLegalityService.matchesStackEntryPredicate(gameData, spell, matches.filter(),
                    entry.getControllerId(), source != null ? source : entry.getSourcePermanentSnapshot());
        }
        // Declared attackers that left the battlefield are judged by who they were attacking before they
        // left; attackers still on the battlefield (or phased out) are judged by their current status.
        if (condition instanceof OpponentAttacksWithAtLeastCreatures attacks) {
            long departedAtController = attacks.countsRemovedAttackers()
                    ? conditionEvaluationService.countDepartedDeclaredAttackersAtController(
                    gameData, context, attacks.includePlaneswalkers(), entry.getAttackingPermanentSnapshots())
                    : 0;
            return conditionEvaluationService.isMet(gameData, new OpponentAttacksWithAtLeastCreatures(
                    Math.max(0, attacks.minimum() - (int) departedAtController), attacks.includePlaneswalkers(),
                    attacks.countsRemovedAttackers()), context, entry.getEventValue());
        }
        // "...if its power is less than or equal to the revealed card's power": the revealed card is
        // still in hand, so its (possibly characteristic-defined) power is read as the spell resolves.
        if (condition instanceof TargetPermanentMatches matches
                && matches.filter() instanceof com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostXPredicate
                && entry.getRevealedPowerCostCard() != null) {
            Card revealed = entry.getRevealedPowerCostCard();
            boolean remainsInHand = gameData.playerHands.values().stream()
                    .anyMatch(hand -> hand.stream().anyMatch(card -> card.getId().equals(revealed.getId())));
            if (remainsInHand) {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, revealed);
                context = context.withXValue(power == null ? 0 : Math.max(0, power));
            } else {
                context = context.withXValue(entry.getRevealedPowerCostCardLastKnownPower());
            }
        }
        if (entry.isNonTargeting()
                && condition instanceof TargetPermanentMatches matches
                && matches.filter() instanceof PermanentControlledBySourceControllerPredicate
                && context.targetId() != null
                && context.targetId().equals(entry.getTriggeringPermanentId())
                && gameQueryService.findPermanentById(gameData, context.targetId()) == null) {
            UUID lastController = entry.getRemovedPermanentControllers().get(context.targetId());
            if (lastController == null) {
                lastController = entry.getTriggeringPermanentControllerId();
            }
            return lastController != null && lastController.equals(context.controllerId());
        }
        // "If you controlled it" after an earlier step of this ability moved the target away judges
        // its last known controller (CR 608.2h).
        if (condition instanceof TargetPermanentMatches matches
                && matches.filter() instanceof PermanentControlledBySourceControllerPredicate
                && context.targetId() != null
                && gameQueryService.findPermanentById(gameData, context.targetId()) == null
                && entry.getRemovedPermanentControllers().containsKey(context.targetId())) {
            return entry.getRemovedPermanentControllers().get(context.targetId()).equals(context.controllerId());
        }
        return conditionEvaluationService.isMet(gameData, condition, context, entry.getEventValue());
    }

    /**
     * A triggered or activated ability that shares its card with a spell still on the stack (such as
     * a cast trigger) must not discard that spell's cast-time mana snapshots when it finishes.
     */
    private static boolean isAbilityOfSpellStillOnStack(GameData gameData, StackEntry entry) {
        if (entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY) {
            return false;
        }
        return gameData.stack.stream().anyMatch(other -> other != entry && !other.isCopy()
                && other.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                && other.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && other.getCard() != null && other.getCard().getId().equals(entry.getCard().getId()));
    }

    /**
     * Whether a triggered ability's graveyard-card choice went to this effect: a trigger whose graveyard
     * target was chosen on its own (Gale, Waterdeep Prodigy's second trigger binds group 1) keeps the cards
     * in the entry's target card list rather than in the per-group target list.
     */
    private static boolean choseGraveyardTargetsForTrigger(StackEntry entry, CardEffect effect) {
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                && effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)
                && !entry.getTargetCardIds().isEmpty();
    }

    /**
     * Whether {@code condition} is the intervening "if" of one of the triggered abilities of {@code entry}'s source
     * card: the readers wrap an ability's effects in its {@code TriggerOptions.interveningIf()} itself, so the same
     * object marks it, where an "if" a card writes around an effect is an object of its own. One a text-changing
     * effect changed is a new object each time it is read, so it is marked by what it says.
     */
    private static boolean isInterveningIfOf(GameData gameData, StackEntry entry, Condition condition) {
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY && entry.getCard() != null
                && entry.getCard().getTriggeredAbilities().stream()
                .anyMatch(ability -> {
                    Condition printed = ability.options().interveningIf();
                    if (printed == null || printed == condition || entry.getSourcePermanentId() == null) {
                        return printed != null && printed == condition;
                    }
                    Condition read = TextChangeTransformer.transformTriggeredAbility(ability,
                            gameData.textReplacements(entry.getSourcePermanentId()),
                            TextChangeTransformer.globalColorWordReplacements(gameData)).options().interveningIf();
                    return read != printed && condition.equals(read);
                });
    }
}
