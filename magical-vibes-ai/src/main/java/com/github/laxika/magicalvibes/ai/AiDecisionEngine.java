package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;

import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.ai.cost.AiCostPlanner;
import com.github.laxika.magicalvibes.ai.cost.CastCostChoice;
import com.github.laxika.magicalvibes.ai.cost.CostValuation;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CombatAttackTarget;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CastTimeCreatureTypeChoiceEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.networking.message.KeepHandRequest;
import com.github.laxika.magicalvibes.networking.message.MulliganRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.TapPermanentRequest;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.combat.CombatHelper;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityContext;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.IntStream;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Abstract base class for all AI difficulty levels. Provides message dispatch,
 * mulligan handling, land playing, and shared utility. Delegates interactive
 * choices to {@link AiChoiceHandler}, mana management to {@link AiManaManager},
 * and targeting to {@link AiTargetSelector}.
 *
 * <p>Subclasses must implement:
 * <ul>
 *   <li>{@link #handleGameState} — priority and spell-casting strategy</li>
 *   <li>{@link #handleAttackers} — attacker declaration strategy</li>
 *   <li>{@link #handleBlockers} — blocker declaration strategy</li>
 * </ul>
 */
@Slf4j
public abstract class AiDecisionEngine {

    /**
     * How often {@link #legalizeAttackerDeclaration} reapplies conditional attack requirements to a trimmed
     * declaration. Every board reaches a stable declaration within a couple of passes; the bound only guards against
     * two steps that undo each other forever.
     */
    private static final int MAX_ATTACKER_DECLARATION_PASSES = 8;
    /** A cost paid while a spell or ability resolves. */
    protected static final ManaPaidFor RESOLUTION_COST = new ManaPaidFor.ResolutionCost();

    protected final UUID gameId;
    protected final Player aiPlayer;
    protected final GameRegistry gameRegistry;
    protected final AiGameActions gameActions;
    protected final GameQueryService gameQueryService;
    protected final BlockLegalityService blockLegalityService;
    protected final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService costAmountEvaluator;
    protected final CombatAttackService combatAttackService;
    protected final GameActionAvailabilityService actionAvailabilityService;
    protected final CastingCostService castingCostService;
    protected final CastingPermissionService castingPermissionService;

    protected final AiManaManager manaManager;
    protected final AiTargetSelector targetSelector;
    protected final AiChoiceHandler choiceHandler;
    private final AiCastPayment castPayment;
    /** Whether this AI casts a card from a hand or its command zone, and the cost it pays. */
    protected final CastCostChoice castCosts;
    protected final CastCostChoice hypotheticalCastCosts;
    /** The default {@link CostValuation}: hand cards valued by a spell evaluator of this AI's own. */
    private final CostValuation valuationByValue;

    private final ZoneCastValuation zoneCastValuation;
    /** The cast of its own this AI is making step by step, or {@code null}. */
    private CastInProgress castInProgress;
    /** The payment step of a cast left open while a mana ability activated for it asks a question of its own. */
    private PendingInteraction.ColorChoice interruptedPayment;
    /** The casts this AI gave up in the step {@link #givenUpIn} names, not begun again while the board is the same. */
    private final Set<CastKey> givenUpCasts = new HashSet<>();
    private StepOfTurn givenUpIn;

    /** A cast the engine lists from a graveyard, exile, outside the game or the top of a library, and its spell. */
    protected record ZoneCast(CastOption option, Card spell) {
    }

    /** What {@code option} casts and how, wherever in its zone the card now is. */
    private record CastKey(UUID cardId, CastOption.Face face, CastOption.Route route) {
        private static CastKey of(CastOption option) {
            return new CastKey(option.cardId(), option.face(), option.route());
        }
    }

    /** A step of a turn, as long as {@code permanents} are what is on the battlefield. */
    private record StepOfTurn(int turn, TurnStep step, Set<UUID> permanents) {
    }

    /**
     * {@code line}: the answers to its steps the search settled on, in the order the steps are asked;
     * {@code announced}: what it announces, {@code null} for a cast whose steps decide that as they are asked, as they
     * do once the line answered one otherwise than planned;
     * {@code stackSize}: how many objects were on the stack before it.
     */
    private record CastInProgress(CastOption option, Deque<SimulationAction.AnswerCastStep> line,
                                  CastAnnouncement announced, int stackSize) {
        private CastInProgress unplanned() {
            return new CastInProgress(option, line, null, stackSize);
        }
    }

    /**
     * Convenience variant for callers holding a {@link GameService} rather than a ready-made
     * {@link AiGameActions}; it builds the latter and defers to the primary constructor.
     */
    public AiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
                            GameService gameService, GameQueryService gameQueryService,
                            BlockLegalityService blockLegalityService,
                            CombatAttackService combatAttackService,
                            GameActionAvailabilityService actionAvailabilityService,
                            CastingCostService castingCostService,
                            CastingPermissionService castingPermissionService,
                            TargetValidationService targetValidationService,
                            TargetLegalityService targetLegalityService) {
        this(gameId, aiPlayer, gameRegistry,
                new AiGameActions(gameId, aiPlayer, gameService, gameRegistry),
                gameQueryService, blockLegalityService, combatAttackService,
                actionAvailabilityService, castingCostService, castingPermissionService,
                targetValidationService, targetLegalityService);
    }

    public AiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
                            AiGameActions gameActions, GameQueryService gameQueryService,
                            BlockLegalityService blockLegalityService,
                            CombatAttackService combatAttackService,
                            GameActionAvailabilityService actionAvailabilityService,
                            CastingCostService castingCostService,
                            CastingPermissionService castingPermissionService,
                            TargetValidationService targetValidationService,
                            TargetLegalityService targetLegalityService) {
        this.gameId = gameId;
        this.aiPlayer = aiPlayer;
        this.gameRegistry = gameRegistry;
        this.gameActions = gameActions;
        this.gameQueryService = gameQueryService;
        this.blockLegalityService = blockLegalityService;
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.costAmountEvaluator = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        this.combatAttackService = combatAttackService;
        this.actionAvailabilityService = actionAvailabilityService;
        this.castingCostService = castingCostService;
        this.castingPermissionService = castingPermissionService;

        this.manaManager = new AiManaManager(gameQueryService, actionAvailabilityService.potentialManaService(),
                actionAvailabilityService.manaSpendRules());
        BoardEvaluator boardEvaluator = new BoardEvaluator(gameQueryService);
        this.targetSelector = new AiTargetSelector(gameQueryService, targetValidationService,
                targetLegalityService, boardEvaluator);
        this.choiceHandler = new AiChoiceHandler(gameId, aiPlayer.getId(), gameQueryService, gameActions);
        this.castPayment = new AiCastPayment(manaManager, gameQueryService, castingCostService);
        SpellEvaluator spellEvaluator = new SpellEvaluator(gameQueryService, boardEvaluator,
                actionAvailabilityService.manaSpendRules(), targetSelector.validTargetService());
        this.zoneCastValuation = new ZoneCastValuation(actionAvailabilityService.castLegality(),
                castingPermissionService, predicateEvaluationService, gameQueryService, spellEvaluator);
        this.valuationByValue = CostValuation.byValue(spellEvaluator);
        AiCostPlanner costPlanner = new AiCostPlanner(gameQueryService, castingCostService, manaManager,
                valuationByValue);
        this.castCosts = new CastCostChoice(gameQueryService, actionAvailabilityService, castingCostService, costPlanner,
                false);
        this.hypotheticalCastCosts = new CastCostChoice(gameQueryService, actionAvailabilityService,
                castingCostService, costPlanner, true);
    }

    /**
     * How this AI judges what its casts' costs give up ({@link #costPlanner}): a hand card is worth its spell value,
     * and a cost the AI may decline is paid when {@link CostValuation#byValue} pays it, or when it is an optional
     * counter its modal spell needs to choose every mode ({@link #declinesOptionalCostForSingleModalMode}).
     */
    protected CostValuation costValuation() {
        CostValuation byValue = valuationByValue;
        return new CostValuation() {
            @Override
            public double handCardValue(GameData gameData, UUID playerId, Card card) {
                return byValue.handCardValue(gameData, playerId, card);
            }

            @Override
            public boolean worthPaying(GameData gameData, UUID playerId, Card spell, CostCandidates part,
                                       Object cost) {
                return byValue.worthPaying(gameData, playerId, spell, part, cost)
                        || cost instanceof PutCounterOnControlledCreatureCost counters && counters.optional()
                        && !declinesOptionalCostForSingleModalMode(spell, counters);
            }
        };
    }

    /** The planner that picks the objects this AI's casts pay their costs with, judged by {@link #costValuation}. */
    protected AiCostPlanner costPlanner() {
        return new AiCostPlanner(gameQueryService, castingCostService, manaManager, costValuation());
    }

    // ===== Internal Decision Dispatch =====

    public void handleEvent(AiDecisionKind kind) {
        GameData current = gameRegistry.getActive(gameId);
        if (current == null) return;
        var session = current.session;
        session.lock.lock();
        try {
            gameActions.beginDecision(session.context());
            handleCurrentEvent(kind);
        } finally {
            gameActions.endDecision();
            session.lock.unlock();
        }
    }

    private void handleCurrentEvent(AiDecisionKind kind) {
        GameData gameData = gameRegistry.getActive(gameId);
        if (gameData == null || gameData.status == GameStatus.FINISHED) {
            return;
        }

        switch (kind) {
            case GAME_STATE -> {
                settleCast(gameData);
                if (passPriorityForControlledPlayer(gameData)) return;
                if (!tryPayDelayedTriggerCosts(gameData) && !tryCastCommander(gameData)
                        && !tryPlayFromOpponentHand(gameData)) handleGameState(gameData);
            }
            case MULLIGAN -> handleInitialMulligan();
            case CARDS_TO_BOTTOM -> choiceHandler.handleBottomCards(gameData);
            case ATTACKER_DECLARATION -> {
                PendingInteraction active = gameData.interaction.activeInteraction();
                if (active instanceof PendingInteraction.AttackerDeclaration
                        && isAuthorizedFor(gameData, active)) {
                    handleAttackers(gameData);
                }
            }
            case BLOCKER_DECLARATION -> {
                PendingInteraction active = gameData.interaction.activeInteraction();
                if (active instanceof PendingInteraction.BlockerDeclaration
                        && isAuthorizedFor(gameData, active)) {
                    handleBlockers(gameData);
                }
            }
            case INTERACTION -> handleInteractionPrompt(gameData);
            case COMBAT_DAMAGE_ASSIGNMENT -> choiceHandler.handleCombatDamageAssignment(gameData);
        }
    }

    // ===== Abstract Methods =====

    /**
     * Pays the AI's "unless [that player] pays [cost] before that step" obligations (Quenchable Fire,
     * Sabertooth Cobra, Nafs Asp; a CR 116.2c special action) when doing so is worth the mana. The
     * payment keeps priority (CR 116.3), so the decision carries on afterwards.
     *
     * @return true when tapping mana opened a pending decision, so this decision must stop
     */
    protected boolean tryPayDelayedTriggerCosts(GameData gameData) {
        UUID playerId = aiPlayer.getId();
        for (int attempt = 0; attempt < 16; attempt++) {
            if (!hasPriority(gameData)) return false;
            GameActionAvailabilityService.DelayedTriggerPayment payment = actionAvailabilityService
                    .getAvailableDelayedTriggerPayments(gameData, playerId).stream()
                    .filter(p -> isDelayedTriggerPaymentWorthIt(gameData, p))
                    .findFirst().orElse(null);
            if (payment == null) return false;
            ManaCost cost = new ManaCost(payment.manaCost());
            ManaPaidFor paidFor = new ManaPaidFor.SpecialAction();
            if (!cost.canPayForSpecialAction(gameData.playerManaPools.get(playerId),
                    manaManager.contextFor(gameData, playerId, paidFor))) {
                manaManager.tapSourcesForCost(gameData, playerId, payment.manaCost(), 0, manaTapAction(), paidFor);
                if (gameData.interaction.isAwaitingInput()) return true;
                if (!cost.canPayForSpecialAction(gameData.playerManaPools.get(playerId),
                        manaManager.contextFor(gameData, playerId, paidFor))) return false;
            }
            int obligationsBefore = gameData.temporaryGlobalTriggeredAbilities.size();
            log.info("AI: Paying {} for {}'s delayed ability in game {}", payment.manaCost(),
                    payment.sourceCard().getName(), gameId);
            send(() -> gameActions.handlePayDelayedTriggerCost(payment.sourceCard().getId(), payment.affectedId()));
            if (gameData.temporaryGlobalTriggeredAbilities.size() >= obligationsBefore) return false;
        }
        return false;
    }

    /**
     * Whether paying {@code payment} now beats letting its delayed ability trigger. Every such ability
     * only hurts the AI (damage, poison, life loss), so the question is what the mana costs: in an
     * end step with nothing on the stack the mana would otherwise sit idle, and an end step almost
     * always comes before the obligation's step, so that is where the AI pays. Mana in its own
     * upkeep is worth more than a point of life, so Nafs Asp's draw-step life loss is paid there
     * (its last window, reached when the obligation arose after the last end step or the AI had no
     * mana then) only when the pending loss would be lethal.
     */
    protected boolean isDelayedTriggerPaymentWorthIt(GameData gameData,
                                                     GameActionAvailabilityService.DelayedTriggerPayment payment) {
        if (!gameData.stack.isEmpty()) return false;
        if (gameData.currentStep == TurnStep.END_STEP) return true;
        UUID playerId = aiPlayer.getId();
        if (gameData.currentStep != TurnStep.UPKEEP || !playerId.equals(gameData.activePlayerId)
                || !triggersAtDrawStep(payment.obligation())) {
            return false;
        }
        int pendingLoss = gameData.temporaryGlobalTriggeredAbilities.stream()
                .filter(delayed -> delayed.payToPrevent() != null && triggersAtDrawStep(delayed)
                        && playerId.equals(delayed.watchedPlayerId()))
                .flatMap(delayed -> delayed.ability().effects().stream())
                .map(registration -> registration.effect())
                .filter(LoseLifeEffect.class::isInstance)
                .map(LoseLifeEffect.class::cast)
                .filter(loss -> loss.amount() instanceof Fixed)
                .mapToInt(loss -> ((Fixed) loss.amount()).value()).sum();
        return pendingLoss >= gameData.getLife(playerId);
    }

    private static boolean triggersAtDrawStep(TemporaryGlobalTriggeredAbility delayed) {
        return delayed.ability().conditions().stream().anyMatch(condition ->
                condition.trigger() instanceof StepTrigger step && step.moment() == StepTrigger.Moment.DRAW_STEP);
    }

    /**
     * Casts the first commander in this AI's command zone that it can cast and pay for, commander tax included, through
     * the shared cast plan ({@link #buildCommanderCastingPlan}, {@link #executeSpellCast}).
     * Returns true when the cast was made or is still being made.
     */
    protected boolean tryCastCommander(GameData gameData) {
        UUID playerId = aiPlayer.getId();
        if (!hasPriority(gameData) || gameData.interaction.isAwaitingInput()) return false;
        for (Card card : List.copyOf(gameData.playerCommandZones.getOrDefault(playerId, List.of()))) {
            boolean playable = gameData.isCommander(card.getId()) && !wasGivenUp(gameData, card)
                    && gameQueryService.canCastSpellFromZone(gameData, card, Zone.COMMAND, playerId)
                    && castCosts.beforeChoices(gameData, new CastCandidate(playerId, card, Zone.COMMAND),
                            manaManager.buildVirtualManaPoolForCast(gameData, playerId), 0).isPresent();
            if (!playable) continue;
            SpellCastingPlan plan = buildCommanderCastingPlan(gameData, card);
            if (plan == null) continue;
            log.info("AI: Casting commander {} in game {}", card.getName(), gameId);
            if (executeSpellCast(gameData, plan, "AI (commander)")) return true;
        }
        return false;
    }

    /**
     * While Sen Triplets lets this AI play lands and cast spells from an opponent's hand, plays the first card it
     * can from there (that opponent's cards are spent before the AI's own): a land play, or a cast through the shared
     * cast plan ({@link #buildSpellCastingPlan}, {@link #executeSpellCast}).
     */
    protected boolean tryPlayFromOpponentHand(GameData gameData) {
        UUID playerId = aiPlayer.getId();
        UUID ownerId = gameData.handPlayableBy(playerId);
        if (!gameData.canPlayFromHandOf(playerId, ownerId) || !hasPriority(gameData)
                || gameData.interaction.isAwaitingInput()) return false;
        List<Card> ownerHand = gameData.playerHands.getOrDefault(ownerId, List.of());
        for (int index : actionAvailabilityService.getPotentialPlayableIndicesFromHandOf(gameData, playerId, ownerId)) {
            if (index >= ownerHand.size()) continue;
            Card card = ownerHand.get(index);
            if (card.hasType(CardType.LAND)) {
                if (playLand(gameData, handOption(card, index, ownerId, true))) return true;
                continue;
            }
            if (wasGivenUp(gameData, card) || !isCastableFromHandOf(gameData, card, ownerId)) continue;
            SpellCastingPlan plan = buildSpellCastingPlan(gameData, ownerId, index, null, false);
            if (plan == null) continue;
            log.info("AI: Playing {} from an opponent's hand in game {}", card.getName(), gameId);
            if (executeSpellCast(gameData, plan, "AI (opponent's hand)")) return true;
        }
        return false;
    }

    /** Whether this AI could cast {@code card} from {@code ownerId}'s hand now ({@link CastCostChoice#beforeChoices}). */
    protected boolean isCastableFromHandOf(GameData gameData, Card card, UUID ownerId) {
        return castCosts.beforeChoices(gameData, new CastCandidate(aiPlayer.getId(), card, Zone.HAND, ownerId),
                manaManager.buildVirtualManaPoolForCast(gameData, aiPlayer.getId()), 0).isPresent();
    }

    protected abstract void handleGameState(GameData gameData);

    protected abstract void handleAttackers(GameData gameData);

    protected abstract void handleBlockers(GameData gameData);

    /**
     * The player whose current interaction this AI is authorized to answer.
     *
     * <p>Normally this is the AI seat itself. During a controlled turn, canonical decision facts
     * are addressed to the controller while the interaction remains owned by the controlled
     * player, so combat evaluation must inspect that player's board and legal choices.
     */
    protected UUID activeDecisionPlayerId(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active != null
                && AiUtils.isRespondingFor(
                        gameData, aiPlayer.getId(), active.decidingPlayerId())) {
            return active.decidingPlayerId();
        }
        return aiPlayer.getId();
    }

    /**
     * Uses the legal attacker snapshot that opened the pending combat prompt. The game is paused
     * while that prompt is active, so recomputing the same legality query only adds work and can
     * make a delayed AI decision look stuck. Hand-built test prompts may omit the snapshot; those
     * still fall back to the live combat service.
     */
    protected List<Integer> getAttackableIndicesForDecision(GameData gameData, UUID playerId) {
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration != null && playerId.equals(declaration.activePlayerId())
                && !declaration.attackerIndices().isEmpty()) {
            return declaration.attackerIndices();
        }
        return combatAttackService.getAttackableCreatureIndices(gameData, playerId);
    }

    protected List<Integer> getMustAttackIndicesForDecision(
            GameData gameData, UUID playerId, List<Integer> attackableIndices) {
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration != null && playerId.equals(declaration.activePlayerId())
                && declaration.attackerIndices().equals(attackableIndices)) {
            return declaration.mustAttackIndices();
        }
        return combatAttackService.getMustAttackIndices(gameData, playerId, attackableIndices);
    }

    private boolean isAuthorizedFor(GameData gameData, PendingInteraction interaction) {
        return AiUtils.isRespondingFor(gameData, aiPlayer.getId(), interaction.decidingPlayerId());
    }

    // ===== Overridable Choice Handlers =====

    protected void handleCardChoice(GameData gameData) {
        choiceHandler.handleCardChoice(gameData);
    }

    /**
     * Whether the "any player may pay" mana payment this AI is asked about was already made by an earlier player:
     * paying it again changes nothing.
     */
    protected boolean anyPlayerManaPaymentAlreadyMade(GameData gameData) {
        PendingInteraction.MayAbilityChoice mayChoice =
                gameData.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        return mayChoice != null && aiPlayer.getId().equals(mayChoice.playerId())
                && com.github.laxika.magicalvibes.service.effect.normalfx.UnlessPaysEffectHandler
                .anotherPlayerAlreadyPaid(gameData);
    }

    protected void handleMayAbilityChoice(GameData gameData) {
        if (anyPlayerManaPaymentAlreadyMade(gameData)) {
            log.info("AI: Declining a payment another player already made in game {}", gameId);
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.MayAbilityChosen(false)));
            return;
        }
        if (!floatManaForMayCost(gameData)) {
            // Accepting would fizzle on the payment — decline outright.
            log.info("AI: Declining may ability (cannot float its mana cost) in game {}", gameId);
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.MayAbilityChosen(false)));
            return;
        }
        if (!gameData.pendingMayAbilities.isEmpty()
                && affordsTheLifeLoss(gameData, gameData.pendingMayAbilities.getFirst())) {
            log.info("AI: Losing the life rather than paying in game {}", gameId);
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.MayAbilityChosen(false)));
            return;
        }
        choiceHandler.handleMayAbilityChoice(gameData);
    }

    /** The life this AI keeps by paying rather than losing it ({@link #affordsTheLifeLoss}). */
    private static final int LIFE_WORTH_PAYING_FOR = 3;

    /**
     * Whether not paying the sacrifice or discard {@code question} asks for only costs this AI life it can spare
     * ("you lose 3 life unless you sacrifice a permanent or discard a card"), so it keeps its permanents and cards
     * however often it is asked.
     */
    private boolean affordsTheLifeLoss(GameData gameData, PendingMayAbility question) {
        return question.effects().size() == 1 && question.effects().getFirst() instanceof UnlessPaysEffect unless
                && question.manaCost() == null && question.additionalLifeCost() == 0
                && unless.ifNotPaid() instanceof LoseLifeEffect lose && lose.amount() instanceof Fixed(int life)
                && unless.payer().equals(lose.player())
                && gameData.getLife(aiPlayer.getId()) - life > LIFE_WORTH_PAYING_FOR;
    }

    /**
     * Answers a pay-{X} amount prompt. For mana payments belonging to this AI, spare mana
     * is floated first (CR 605.3a opens the tap window during the prompt); the strategy
     * then pays what is actually floating. An X only one color of mana may pay taps only for that color. Other number picks, such as how often a cast pays a
     * multikicker, which is only announced here and paid at its payment step, go straight to the
     * strategy default.
     */
    protected void handleXValueChoice(GameData gameData) {
        PendingInteraction.XValueChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        if (choice != null && answerPhyrexianLife(gameData, choice)) {
            return;
        }
        boolean announcesRepeats = choice != null && choice.castStep() != null
                && choice.castStep().step() == CastStep.REPEATS;
        if (choice != null && choice.manaPayment() && !announcesRepeats
                && aiPlayer.getId().equals(choice.playerId())) {
            int spare = spareManaForPayment(gameData);
            if (choice.xColor() != null) {
                manaManager.tapSourcesForColoredX(gameData, aiPlayer.getId(), new ManaCost(choice.manaCost()),
                        Math.min(spare, choice.maxValue()), choice.xColor(), manaTapAction(), RESOLUTION_COST);
            } else if (spare > 0) {
                manaManager.tapLandsForCost(gameData, aiPlayer.getId(), "{" + spare + "}", 0,
                        manaTapAction(), true, RESOLUTION_COST);
            }
        }
        choiceHandler.handleActiveInteraction(gameData);
    }

    /**
     * Answers the Phyrexian mana step of this AI's cast
     * ({@link CastStep#PHYREXIAN}, CR 601.2b): as many symbols paid with 2 life
     * as its mana sources couldn't pay beside the rest of the spell's mana cost and X, as an automatic payment would
     * (CR 107.4f), within what the step allows. Returns false, answering nothing, for any other number choice.
     */
    protected boolean answerPhyrexianLife(GameData gameData, PendingInteraction.XValueChoice choice) {
        if (choice.castStep() == null
                || choice.castStep().step() != CastStep.PHYREXIAN
                || !aiPlayer.getId().equals(choice.playerId())) {
            return false;
        }
        Card face = choice.castStep().face();
        int answer = castPayment.phyrexianLifeSymbols(gameData, aiPlayer.getId(), choice);
        log.info("AI: Paying {} Phyrexian mana of {} with life in game {}", answer, face == null ? "?" : face.getName(),
                gameId);
        send(() -> gameActions.answerInteraction(new InteractionAnswer.NumberChosen(answer)));
        return true;
    }

    /** Floats the full variable face-up cost before the strategy chooses a payable X. */
    protected void handleTurnFaceUpXValueChoice(GameData gameData) {
        PendingInteraction.TurnFaceUpXValueChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.TurnFaceUpXValueChoice.class);
        if (choice != null && aiPlayer.getId().equals(choice.playerId())) {
            ManaCost cost = new ManaCost(choice.manaCost());
            ManaPaidFor paidFor = new ManaPaidFor.SpecialAction(ManaPaidFor.SpecialActionKind.TURN_FACE_UP,
                    gameQueryService.findPermanentById(gameData, choice.permanentId()), null);
            int maxX = cost.calculateMaxX(gameData.playerManaPools.get(aiPlayer.getId()),
                    manaManager.contextFor(gameData, aiPlayer.getId(), paidFor), 0);
            if (maxX < choice.maxValue()) {
                manaManager.tapLandsForCost(gameData, aiPlayer.getId(), choice.manaCost(),
                        choice.maxValue(), manaTapAction(), true, paidFor);
            }
        }
        choiceHandler.handleActiveInteraction(gameData);
    }

    /**
     * Floats mana for the active may-pay prompt when the choice is this AI's and carries a
     * mana cost — the engine pays may-costs from the actual pool, so the mana must be
     * floating before answering yes (CR 605.3a opens the tap window during the prompt).
     * X costs are paid with everything floating, so only spare mana is floated for them.
     * Returns false when the cost could not be floated and accepting would fizzle.
     */
    protected boolean floatManaForMayCost(GameData gameData) {
        PendingInteraction.MayAbilityChoice mayChoice =
                gameData.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        if (mayChoice == null || !aiPlayer.getId().equals(mayChoice.playerId())
                || mayChoice.manaCost() == null || mayChoice.manaCost().isEmpty()) {
            return true;
        }
        ManaPaidFor paidFor = mayCostPaidFor(gameData);
        if (new ManaCost(mayChoice.manaCost()).hasX()) {
            int spare = spareManaForPayment(gameData);
            if (spare > 0) {
                manaManager.tapLandsForCost(gameData, aiPlayer.getId(), "{" + spare + "}", 0,
                        manaTapAction(), true, paidFor);
            }
            return gameData.playerManaPools.get(aiPlayer.getId()).getTotal() > 0;
        }
        return floatMana(gameData, mayChoice.manaCost(), paidFor);
    }

    /** Taps this AI's mana sources for {@code manaCost}, a cost with no {X}; whether its pool can pay it then. */
    private boolean floatMana(GameData gameData, String manaCost, ManaPaidFor paidFor) {
        manaManager.tapLandsForCost(gameData, aiPlayer.getId(), manaCost, 0, manaTapAction(), true, paidFor);
        return new ManaCost(manaCost).canPay(gameData.playerManaPools.get(aiPlayer.getId()),
                manaManager.contextFor(gameData, aiPlayer.getId(), paidFor), 0);
    }

    /**
     * What this AI's mana pays for when it accepts the may-pay question it is asked, as the engine pays it
     * ({@link MayAbilityHandlerService#paidFor}): a cast for a madness or miracle cost, a free cast's mana, or a cost
     * paid while a spell or ability resolves.
     */
    protected ManaPaidFor mayCostPaidFor(GameData gameData) {
        return gameData.pendingMayAbilities.isEmpty() ? RESOLUTION_COST
                : MayAbilityHandlerService.paidFor(gameData, aiPlayer.getId(), gameData.pendingMayAbilities.getFirst());
    }

    /**
     * Largest mana payment the AI can make right now without denying a spell it could
     * otherwise cast this turn; 0 when every point of mana is spoken for.
     */
    protected int spareManaForPayment(GameData gameData) {
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        for (int amount = virtualPool.getTotal(); amount >= 1; amount--) {
            if (!manaPaymentDeniesACast(gameData, amount, virtualPool)) {
                return amount;
            }
        }
        return 0;
    }

    /**
     * True when reserving the given amount of mana for a payment would deny a spell the AI
     * can otherwise cast this turn — some castable card in hand would no longer be
     * affordable. Held instants count (they are castable off-turn), so counterspell and
     * combat-trick mana stays protected.
     */
    protected boolean manaPaymentDeniesACast(GameData gameData, int reservedManaValue, ManaPool virtualPool) {
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        for (Card card : hand) {
            if (card.hasType(CardType.LAND)) continue;
            if (isSpellCastable(gameData, card, virtualPool)
                    && castCosts.beforeChoices(gameData, handCandidate(card), virtualPool, reservedManaValue).isEmpty()) {
                return true;
            }
        }
        // While a trigger resolves the stack is never empty, so sorcery-speed cards in
        // hand always fail the castable-now check above. On the AI's own turn with a
        // main phase still ongoing or ahead, reserve their mana by raw totals instead.
        if (aiPlayer.getId().equals(gameData.activePlayerId)
                && gameData.currentStep != null
                && gameData.currentStep.ordinal() <= TurnStep.POSTCOMBAT_MAIN.ordinal()) {
            int available = virtualPool.getTotal();
            for (Card card : hand) {
                if (card.hasType(CardType.LAND) || gameData.baseManaCostOf(card) == null) continue;
                int manaValue = gameData.manaValueOf(card);
                if (manaValue <= available && manaValue + reservedManaValue > available) {
                    return true;
                }
            }
        }
        return false;
    }

    protected void handleScry(GameData gameData) {
        choiceHandler.handleScry(gameData);
    }

    protected void handleListChoice(GameData gameData) {
        PendingInteraction.ColorChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (choice != null && choice.context() instanceof ChoiceContext.RansomChoice ransom
                && aiPlayer.getId().equals(choice.playerId())) {
            answerRansomChoice(gameData, ransom);
            return;
        }
        choiceHandler.handleColorChoice(gameData);
    }

    /**
     * Answers which way to pay an "unless" payment ({@link ChoiceContext.RansomChoice}): the first of
     * {@link #waysWorthPaying} whose mana, if it takes any, could be floated (CR 605.3a), else none; none when another
     * player already paid it.
     */
    private void answerRansomChoice(GameData gameData, ChoiceContext.RansomChoice ransom) {
        List<ChoiceContext.RansomChoice.Alternative> ways =
                com.github.laxika.magicalvibes.service.effect.normalfx.UnlessPaysEffectHandler
                        .anotherPlayerAlreadyPaid(gameData) ? List.of() : waysWorthPaying(gameData, ransom);
        String answer = ways.stream()
                .filter(way -> way.question().manaCost() == null
                        || floatMana(gameData, way.question().manaCost(), RESOLUTION_COST))
                .findFirst()
                .map(ChoiceContext.RansomChoice.Alternative::key)
                .orElse(ChoiceContext.RansomChoice.DECLINE);
        log.info("AI: Answering {} to an unless payment in game {}", answer, gameId);
        send(() -> gameActions.answerInteraction(new InteractionAnswer.ListOptionChosen(answer)));
    }

    /**
     * The ways to pay {@code ransom} this AI would take, the best first: every one in the order it is offered, as this
     * AI accepts any "may", but a card before a permanent, and none for life it can spare.
     */
    protected List<ChoiceContext.RansomChoice.Alternative> waysWorthPaying(GameData gameData,
                                                                           ChoiceContext.RansomChoice ransom) {
        return ransom.alternatives().stream()
                .filter(way -> !affordsTheLifeLoss(gameData, way.question()))
                .sorted(Comparator.comparing(way -> way.cost() instanceof SacrificePermanentCost))
                .toList();
    }

    /**
     * Answers the payment step of this AI's cast ({@link CastStep#PAYMENT}), which
     * asks it to activate mana abilities before paying the cast's total cost (CR 601.2g): when the cast is worth its
     * mana, as one it chose to begin is ({@link #castPaymentWorthIt} judges any other), it taps mana sources for that
     * cost and pays if they cover it; else it doesn't cast it. A cast it must make if able offers no "Don't cast it",
     * so it pays. A mana ability that asks a question of its own leaves the step to be answered after that one.
     * Returns false, answering nothing, for any other list choice.
     */
    protected boolean answerCastPayment(GameData gameData, PendingInteraction.ColorChoice choice) {
        if (!(choice.context() instanceof ChoiceContext.CastStepChoice step)
                || step.step() != CastStep.PAYMENT
                || !aiPlayer.getId().equals(choice.playerId())) {
            return false;
        }
        boolean chosen = asksOwnCast(gameData);
        String answer = castPayment.answerPayment(gameData, aiPlayer.getId(), choice, choice == interruptedPayment,
                () -> chosen || castPaymentWorthIt(gameData, step.face()), manaTapAction());
        interruptedPayment = answer == null ? choice : null;
        if (answer == null) {
            return true;
        }
        log.info("AI: Answering \"{}\" to the payment step of {} in game {}", answer, step.face().getName(), gameId);
        send(() -> gameActions.answerInteraction(new InteractionAnswer.ListOptionChosen(answer)));
        return true;
    }

    /**
     * Whether this AI's cast of {@code face}, stopped at its payment step, is worth paying for: a cast it made or
     * accepted is, unless a difficulty weighs the spell itself.
     */
    protected boolean castPaymentWorthIt(GameData gameData, Card face) {
        return true;
    }

    /**
     * Answers the active interaction prompt: the questions of the cast this AI is making, one after the other
     * ({@link #answerCastSteps}), or else like any other prompt ({@link #answerPrompt}). A cast given up here leaves
     * the AI with priority and no event to follow, so it goes on to its next decision.
     */
    protected void handleInteractionPrompt(GameData gameData) {
        if (castInProgress == null || !answerCastSteps(gameData)) {
            answerPrompt(gameData);
        }
        if (!settleCast(gameData)) {
            handleCurrentEvent(AiDecisionKind.GAME_STATE);
        }
    }

    /**
     * Routes the generic interaction prompt by the active interaction kind, preserving the
     * per-difficulty overridable routes (hand picks, color/list picks, may abilities, scry);
     * every other kind is answered by the strategy registry via
     * {@code AiChoiceHandler.handleActiveInteraction}.
     */
    private void answerPrompt(GameData gameData) {
        if (answerCastCost(gameData)) {
            return;
        }
        switch (gameData.interaction.activeInteraction()) {
            case PendingInteraction.HandCardPick pick when !pick.isFromOwnHand() ->
                    choiceHandler.handleActiveInteraction(gameData);
            case PendingInteraction.HandChoice ignored -> handleCardChoice(gameData);
            case PendingInteraction.ColorChoice choice -> {
                if (!answerCastPayment(gameData, choice)) {
                    handleListChoice(gameData);
                }
            }
            case PendingInteraction.MayAbilityChoice ignored -> handleMayAbilityChoice(gameData);
            case PendingInteraction.XValueChoice ignored -> handleXValueChoice(gameData);
            case PendingInteraction.TurnFaceUpXValueChoice ignored ->
                    handleTurnFaceUpXValueChoice(gameData);
            case PendingInteraction.Scry ignored -> handleScry(gameData);
            case null -> { }
            default -> {
                if (!answerEtbTargetPrompt(gameData, gameData.interaction.activeInteraction())) {
                    choiceHandler.handleActiveInteraction(gameData);
                }
            }
        }
    }

    /**
     * Answers a prompt for a cost of a cast this AI, or a player it controls, is making — a cast session's cost, convoke
     * or delve step, or the object a stopped cast's unnamed cost takes (CR 601.2b, 601.2h) — with what its
     * {@link #costPlanner} picks from the objects the prompt offers. Returns false, answering nothing, for any other
     * prompt or one the planner can't answer.
     */
    protected boolean answerCastCost(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active == null || !isAuthorizedFor(gameData, active)) {
            return false;
        }
        InteractionAnswer answer = costPlanner().answer(gameData, active.decidingPlayerId(),
                StoppedCastQuestion.of(gameData), active);
        if (answer == null) {
            return false;
        }
        log.info("AI: Answering a cast cost prompt with {} in game {}", answer, gameId);
        send(() -> gameActions.answerInteraction(answer));
        return true;
    }

    /**
     * Answers an ETB ability's target prompt with the same judgement the AI uses for a spell's
     * targets, so a beneficial ability is aimed at its own side and a harmful one at the opponent's;
     * a single target of another triggered ability is judged by that ability's own effects.
     * ETB abilities choose their targets as they are put on the stack (CR 603.3d), so this is where
     * a permanent spell's targets are picked. Returns {@code false} to leave the prompt to the
     * generic permanent-choice strategy.
     */
    private boolean answerEtbTargetPrompt(GameData gameData, PendingInteraction active) {
        UUID aiPlayerId = aiPlayer.getId();
        if (active instanceof PendingInteraction.PermanentChoice choice && aiPlayerId.equals(choice.playerId())) {
            if (choice.context() instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)) {
                List<UUID> planned = TriggerTargetLegality.instructionsOf(trigger).size() == 1 ? null
                        : targetSelector.chooseTriggeredAbilityTargets(gameData, trigger, choice.validIds(), 1, 1,
                                aiPlayerId);
                UUID target = planned != null ? planned.getFirst()
                        : targetSelector.chooseTriggeredAbilityTarget(gameData, trigger.getCard(),
                                trigger.getEffectsToResolve(), choice.validIds(), aiPlayerId);
                if (target == null || !choice.validIds().contains(target)) {
                    return false;
                }
                send(() -> gameActions.answerInteraction(new InteractionAnswer.PermanentChosen(target)));
                return true;
            }
            return false;
        }
        if (active instanceof PendingInteraction.MultiGraveyardChoice choice && aiPlayerId.equals(choice.playerId())
                && choice.triggerRecord() != null) {
            List<UUID> chosen = targetSelector.chooseTriggeredAbilityTargets(gameData, choice.triggerRecord(),
                    choice.validCardIds(), choice.minCount(), choice.maxCount(), aiPlayerId);
            if (chosen == null) {
                return false;
            }
            send(() -> gameActions.answerInteraction(new InteractionAnswer.CardsChosen(chosen)));
            return true;
        }
        if (active instanceof PendingInteraction.MultiPermanentChoice choice && aiPlayerId.equals(choice.playerId())
                && choice.context() instanceof MultiPermanentChoiceContext.TriggerTargets group) {
            StackEntry trigger = group.pending().triggerRecord();
            List<UUID> validIds = new ArrayList<>(choice.validIds());
            validIds.addAll(choice.validPlayerIds());
            validIds.addAll(choice.validCardIds());
            // "Up to one target", or the targets of an ability with several (Expedition Raptor's support 2).
            List<UUID> chosen = choice.maxCount() == 1 && group.minTargets() == 0
                    && TriggerTargetLegality.instructionsOf(trigger).size() == 1
                    ? targetSelector.chooseOptionalTriggeredAbilityTarget(gameData, trigger.getCard(),
                            trigger.getEffectsToResolve(), validIds, aiPlayerId)
                    : targetSelector.chooseTriggeredAbilityTargets(gameData, trigger, validIds, group.minTargets(),
                            choice.maxCount(), aiPlayerId);
            if (chosen == null) {
                return false;
            }
            send(() -> gameActions.answerInteraction(new InteractionAnswer.PermanentsChosen(chosen)));
            return true;
        }
        return false;
    }

    // ===== Mulligan =====

    public void handleInitialMulligan() {
        GameData gameData = gameRegistry.getActive(gameId);
        if (gameData == null) return;
        if (shouldKeepHand(gameData)) {
            log.info("AI: Keeping hand in game {}", gameId);
            send(() -> gameActions.handleKeepHand(new KeepHandRequest()));
        } else {
            log.info("AI: Taking mulligan in game {}", gameId);
            send(() -> gameActions.handleMulligan(new MulliganRequest()));
        }
    }

    protected boolean shouldKeepHand(GameData gameData) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null || hand.isEmpty()) {
            return true;
        }

        int mulliganCount = gameData.mulliganCounts.getOrDefault(aiPlayer.getId(), 0);
        if (mulliganCount >= 3) {
            return true;
        }

        long landCount = hand.stream().filter(c -> c.hasType(CardType.LAND)).count();

        if (mulliganCount >= 2) {
            return landCount >= 1;
        }
        if (mulliganCount >= 1) {
            return landCount >= 1 && landCount <= 5;
        }

        return landCount >= 2 && landCount <= 5;
    }

    // ===== Land Playing =====

    /**
     * Plays the first of the lands the engine lets the AI play now ({@link #legalLandPlays}).
     *
     * @return true when the land was played
     */
    protected boolean tryPlayLand(GameData gameData) {
        List<CastOption> landPlays = legalLandPlays(gameData);
        return !landPlays.isEmpty() && playLand(gameData, landPlays.getFirst());
    }

    /**
     * The lands the AI may play now, as the engine lists them, empty once the turn's land plays are used: those from
     * its graveyard, exile, outside the game and the top of a library it can see
     * ({@link GameActionAvailabilityService#visibleZoneCasts}), then those in its hand ({@link #legalHandCasts}), since
     * a land from elsewhere keeps a card in hand. The first are the ones whose permission ends this turn, then the tops
     * of libraries, which make room for the next card, then the graveyard. A modal double-faced card in hand has its
     * land face played as a mode of its cast; one in another zone is played as a land only when there is no other land
     * to play, as that gives up its spell.
     */
    protected List<CastOption> legalLandPlays(GameData gameData) {
        if (gameData.landDropsUsedThisTurn(aiPlayer.getId())
                >= gameQueryService.getMaxLandsThisTurn(gameData, aiPlayer.getId())) {
            return List.of();
        }
        ManaPool pool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        List<CastOption> fromZones = visibleZoneCasts(gameData, pool).stream()
                .filter(CastOption::landPlay)
                .sorted(Comparator.comparing((CastOption option) -> !zoneCastValuation.endsThisTurn(gameData, option))
                        .thenComparing(option -> option.zone() != Zone.LIBRARY)
                        .thenComparing(option -> option.zone() != Zone.GRAVEYARD))
                .toList();
        List<CastOption> lands = Stream.concat(fromZones.stream(), legalHandCasts(gameData, pool).stream())
                .filter(option -> option.landPlay() && option.face() == CastOption.Face.FRONT)
                .toList();
        return lands.isEmpty() ? fromZones : lands;
    }

    /** The land {@code landPlay} plays, with the characteristics of its face; empty when it is no longer there. */
    protected Optional<Card> landOf(GameData gameData, CastOption landPlay) {
        if (landPlay.zone() != Zone.HAND) {
            return actionAvailabilityService.castLegality().characteristicsOf(gameData, landPlay);
        }
        List<Card> hand = gameData.playerHands.getOrDefault(landPlay.zoneOwnerId(), List.of());
        return landPlay.index() < 0 || landPlay.index() >= hand.size() ? Optional.empty()
                : Optional.of(hand.get(landPlay.index()));
    }

    /**
     * Plays the land {@code landPlay} names and checks that it left its zone; a refusal can only be a race with the
     * state the play was chosen from, and is logged.
     *
     * @return true when the land was played
     */
    protected boolean playLand(GameData gameData, CastOption landPlay) {
        Card land = landOf(gameData, landPlay).orElse(null);
        if (land == null) {
            return false;
        }
        log.info("AI: Playing land {} from {} in game {}", land.getName(), landPlay.zone(), gameId);
        send(() -> gameActions.playLand(landPlay));
        if (isStillIn(gameData, landPlay)) {
            log.warn("AI: Land play failed silently in game {}", gameId);
            return false;
        }
        return true;
    }

    /**
     * Every way the AI could cast a card or play a land from its own hand now with {@code pool} paying for it, as the
     * engine lists them ({@link GameActionAvailabilityService#legalHandCasts}); empty when it doesn't hold priority.
     */
    protected List<CastOption> legalHandCasts(GameData gameData, ManaPool pool) {
        List<CastOption> options = actionAvailabilityService.legalHandCasts(gameData, aiPlayer.getId(),
                aiPlayer.getId(), pool);
        return options != null ? options : List.of();
    }

    private List<CastOption> visibleZoneCasts(GameData gameData, ManaPool pool) {
        List<CastOption> options = actionAvailabilityService.visibleZoneCasts(gameData, aiPlayer.getId(), pool);
        return options != null ? options : List.of();
    }

    /**
     * The ids of the cards in the AI's hand the engine lets it cast now with {@code pool} paying
     * ({@link #legalHandCasts}), as a cast that names no face casts them ({@link CastLegality#isCastAsItself}), the only
     * way the AI does.
     */
    protected Set<UUID> legalHandCastIds(GameData gameData, ManaPool pool) {
        Set<UUID> ids = new HashSet<>();
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        for (CastOption option : legalHandCasts(gameData, pool)) {
            if (CastLegality.isCastAsItself(hand.get(option.index()), option.face())) {
                ids.add(option.cardId());
            }
        }
        return ids;
    }

    /**
     * The spells the AI could cast now, with {@code pool} paying, from its graveyard, exile, outside the game or the top
     * of a library it can see, as the engine lists them ({@link GameActionAvailabilityService#visibleZoneCasts}): only
     * instants when {@code instants}, else every other spell. Left out are a cast it gave up in this step, one of a
     * card face down, which has no step-by-step cast, and one without targets worth choosing
     * ({@link #hasTargetsWorthChoosing}). Those whose permission ends this turn come first, then the tops of libraries.
     */
    protected List<ZoneCast> castableZoneCasts(GameData gameData, ManaPool pool, boolean instants) {
        List<ZoneCast> casts = new ArrayList<>();
        for (CastOption option : visibleZoneCasts(gameData, pool)) {
            if (option.landPlay() || option.face() == CastOption.Face.FACE_DOWN || wasGivenUp(gameData, option)) {
                continue;
            }
            actionAvailabilityService.castLegality().characteristicsOf(gameData, option)
                    .filter(spell -> spell.hasType(CardType.INSTANT) == instants)
                    .filter(spell -> hasTargetsWorthChoosing(gameData, spell))
                    .ifPresent(spell -> casts.add(new ZoneCast(option, spell)));
        }
        casts.sort(Comparator.comparing((ZoneCast cast) -> !endsThisTurn(gameData, cast))
                .thenComparing(cast -> cast.option().zone() != Zone.LIBRARY));
        return casts;
    }

    /**
     * Whether {@code cast} goes before an equally valued cast from hand: its permission ends this turn, or it is the top
     * card of a library, which makes room for the next one.
     */
    protected boolean goesBeforeHand(GameData gameData, ZoneCast cast) {
        return cast.option().zone() == Zone.LIBRARY || endsThisTurn(gameData, cast);
    }

    /** Whether the permission {@code cast} is made through ends with this turn. */
    protected boolean endsThisTurn(GameData gameData, ZoneCast cast) {
        return zoneCastValuation.endsThisTurn(gameData, cast.option());
    }

    /** Whether this is the AI's last main phase before the permission {@code cast} is made through ends. */
    protected boolean isLastWindow(GameData gameData, ZoneCast cast) {
        return aiPlayer.getId().equals(gameData.activePlayerId) && gameData.currentStep == TurnStep.POSTCOMBAT_MAIN
                && endsThisTurn(gameData, cast);
    }

    /**
     * What {@code cast} is worth, given that its spell is worth {@code spellValue}: less what its permission takes
     * beside mana ({@link ZoneCastValuation#value}).
     */
    protected double zoneCastValue(GameData gameData, ZoneCast cast, double spellValue) {
        return zoneCastValuation.value(gameData, aiPlayer.getId(), cast.option(), cast.spell(), spellValue,
                costValuation());
    }

    /** The mana {@code cast} takes, its cost changes included. */
    protected int zoneCastMana(GameData gameData, ZoneCast cast) {
        int mana = zoneCastValuation.manaValue(gameData, aiPlayer.getId(), cast.option(), cast.spell());
        return Math.max(0, mana + castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), cast.spell(), 0,
                cast.option().zone()));
    }

    /**
     * Whether {@code spell}, cast step by step, has targets this AI would choose, or needs none, by the same choices
     * the plan of a cast from hand makes ({@link #buildSpellCastingPlan}); a spell that targets a spell never has.
     */
    private boolean hasTargetsWorthChoosing(GameData gameData, Card spell) {
        UUID playerId = aiPlayer.getId();
        if (findChooseOneEffect(spell) != null) {
            return hasValidModalMode(gameData, spell);
        }
        if (EffectResolution.needsSpellTarget(spell)) {
            return false;
        }
        boolean chosen;
        if (EffectResolution.needsDamageDistribution(spell)) {
            chosen = targetSelector.buildDamageAssignments(gameData, spell, playerId) != null;
        } else if (targetSelector.hasUngroupedGraveyardTarget(spell)) {
            chosen = targetSelector.chooseUngroupedGraveyardTarget(gameData, spell, playerId) != null;
        } else if (targetSelector.needsMultiTargetSelection(spell)) {
            chosen = targetSelector.chooseMultiTargets(gameData, spell, playerId) != null;
        } else {
            chosen = !EffectResolution.needsTarget(spell) && !spell.isAura()
                    || targetSelector.needsXScaledTargetSelection(gameData, spell)
                    || hasPermanentManaValueXTarget(spell)
                    || targetSelector.chooseTarget(gameData, spell, playerId) != null;
        }
        return chosen && targetSelector.hasWorthwhileEtbTargets(gameData, spell, playerId);
    }

    /**
     * Begins {@code cast}: {@code line} answers the steps the search decided, as far as they offer its answers, and
     * this AI's own judgement the others ({@link #answerCastStep}).
     *
     * @return true when the cast was made or is still being made; false when it was given up for this step
     */
    protected boolean beginZoneCast(GameData gameData, ZoneCast cast, List<SimulationAction.AnswerCastStep> line) {
        return beginCast(gameData, new CastInProgress(cast.option(), new ArrayDeque<>(line), null,
                gameData.stack.size()), () -> gameActions.beginCast(cast.option(), null));
    }

    /**
     * Begins the cast {@code plan} describes, naming only the card, its zone and face and the alternative cost it pays,
     * and answers its steps with what the plan announces. The engine offers a kicker, a buyback or a repeated cost by
     * all the mana its caster could make, some of it by abilities this AI doesn't use to pay, so a cast given up with
     * one of them is begun again without.
     *
     * @return true when the cast was made or is still being made; false when it was given up for this step
     */
    protected boolean beginPlannedCast(GameData gameData, SpellCastingPlan plan) {
        CastAnnouncement announced = announcementOf(gameData, plan);
        if (beginPlannedCast(gameData, plan, announced)) {
            return true;
        }
        CastAnnouncement cheaper = announced.withoutOptionalCosts();
        return cheaper != null && hasOptionalManaCost(gameData, plan.card())
                && beginPlannedCast(gameData, plan, cheaper);
    }

    private boolean beginPlannedCast(GameData gameData, SpellCastingPlan plan, CastAnnouncement announced) {
        return beginCast(gameData, new CastInProgress(plan.option(), new ArrayDeque<>(), announced,
                gameData.stack.size()), () -> gameActions.beginCast(plan.option(), plan.alternativeCostId()));
    }

    /**
     * Begins the cast of {@code plan}'s card as the search began it, naming its alternative cost and no face, and
     * answers its steps with the {@code line} the search settled on. The plan answers the steps the line doesn't, until
     * the line departs from it.
     *
     * @return true when the cast was made or is still being made; false when it was given up, or the line is empty
     */
    protected boolean beginSearchedCast(GameData gameData, SpellCastingPlan plan, String alternativeCostId,
                                        List<SimulationAction.AnswerCastStep> line) {
        return !line.isEmpty() && beginCast(gameData, new CastInProgress(plan.option(), new ArrayDeque<>(line),
                        announcementOf(gameData, plan), gameData.stack.size()),
                () -> gameActions.beginCastAskingFace(plan.option(), alternativeCostId));
    }

    private CastAnnouncement announcementOf(GameData gameData, SpellCastingPlan plan) {
        ChooseOneEffect modal = findChooseOneEffect(plan.card());
        boolean chosenModes = modal != null && plan.xValue() != null;
        List<UUID> targets = new ArrayList<>(plan.multiTargetIds() == null ? List.of() : plan.multiTargetIds());
        if (plan.targetId() != null && !targets.contains(plan.targetId())) {
            targets.addFirst(plan.targetId());
        }
        leaveOutTargetsBeyondEvidence(gameData, plan.card(), targets);
        return new CastAnnouncement(
                chosenModes ? modal.decodeModeIndices(plan.xValue()) : null,
                chosenModes ? plan.modalXValue() : plan.xValue(), targets,
                plan.damageAssignments(), chooseCastTimeCreatureType(gameData, plan.card(), targets));
    }

    private static boolean hasOptionalManaCost(GameData gameData, Card spell) {
        return gameData.kickerOf(spell) != null || CastCosts.buybackOf(spell) != null
                || spell.getCastingCosts().stream().anyMatch(RepeatableAdditionalManaCost.class::isInstance);
    }

    /**
     * Leaves out of {@code targets} the last ones of a spell that may have fewer and collects evidence equal to their
     * total mana value, until its caster's graveyard reaches that (CR 701.59a).
     */
    private void leaveOutTargetsBeyondEvidence(GameData gameData, Card spell, List<UUID> targets) {
        CollectEvidenceCost cost = spell.getCastingCosts().stream().filter(CollectEvidenceCost.class::isInstance)
                .map(CollectEvidenceCost.class::cast).filter(evidence -> !evidence.optional()).findFirst().orElse(null);
        if (cost == null || !cost.usesTargetManaValue() || spell.getMinTargets() > 0 || spell.isAura()) {
            return;
        }
        int evidence = gameData.playerGraveyards.getOrDefault(aiPlayer.getId(), List.of()).stream()
                .mapToInt(gameData::manaValueOf).sum();
        while (!targets.isEmpty() && castingCostService.resolveCollectEvidenceMinimumManaValue(gameData, cost, null,
                targets) > evidence) {
            targets.removeLast();
        }
    }

    /**
     * Makes {@code cast}, begun by {@code begin}, whose choices the engine asks one by one (CR 601.2b-601.2h), and
     * answers its questions until it is made, given up or waits for another player.
     */
    private boolean beginCast(GameData gameData, CastInProgress cast, MessageHandlerAction begin) {
        castInProgress = cast;
        send(begin);
        answerCastSteps(gameData);
        return settleCast(gameData);
    }

    /**
     * Answers the questions of the cast this AI is making, one after the other, and those its mana abilities ask while
     * it is paid for. An answer the engine refuses leaves its question asked: the cast is then cancelled, so it is
     * neither asked again nor left waiting.
     *
     * @return false, answering nothing, when the active prompt is none of those
     */
    private boolean answerCastSteps(GameData gameData) {
        boolean answered = false;
        while (asksOwnCast(gameData) || asksManaColorForOwnCast(gameData)) {
            PendingInteraction asked = gameData.interaction.activeInteraction();
            answered = true;
            if (!asksOwnCast(gameData) || !answerCastStep(gameData)) {
                answerPrompt(gameData);
            }
            if (gameData.interaction.activeInteraction() == asked) {
                log.warn("AI: Cancelling a cast whose question {} it could not answer in game {}",
                        asked.getClass().getSimpleName(), gameId);
                send(gameActions::cancelCast);
                break;
            }
        }
        return answered;
    }

    /**
     * Ends the cast in progress once it was made, or is back where it was with nothing asked any more: given up, and
     * not begun again in this step.
     *
     * @return false when it was given up
     */
    private boolean settleCast(GameData gameData) {
        if (castInProgress == null || asksOwnCast(gameData)) {
            return true;
        }
        CastOption option = castInProgress.option();
        // A copy of the card may be what is cast, the card staying where it is (a prepared spell).
        boolean copyCast = option.zone() != Zone.HAND && option.zone() != Zone.COMMAND
                && gameData.stack.size() > castInProgress.stackSize();
        if (copyCast || !isStillIn(gameData, option)) {
            castInProgress = null;
            return true;
        }
        if (gameData.interaction.isAwaitingInput()) {
            return true;
        }
        castInProgress = null;
        StepOfTurn now = stepOfTurn(gameData);
        if (!now.equals(givenUpIn)) {
            givenUpCasts.clear();
            givenUpIn = now;
        }
        givenUpCasts.add(CastKey.of(option));
        log.info("AI: Gave up a cast from {} in game {}", option.zone(), gameId);
        return false;
    }

    /** Whether the card {@code option} names is still in the zone it would be cast or played from. */
    private static boolean isStillIn(GameData gameData, CastOption option) {
        List<Card> cards = switch (option.zone()) {
            case COMMAND -> gameData.playerCommandZones.getOrDefault(option.zoneOwnerId(), List.of());
            case GRAVEYARD -> gameData.playerGraveyards.getOrDefault(option.zoneOwnerId(), List.of());
            case LIBRARY -> gameData.playerDecks.getOrDefault(option.zoneOwnerId(), List.of());
            case EXILE -> gameData.getPlayerExiledCards(option.zoneOwnerId());
            case OUTSIDE_GAME -> OutsideGameCards.view(gameData, option.zoneOwnerId());
            default -> gameData.playerHands.getOrDefault(option.zoneOwnerId(), List.of());
        };
        return cards.stream().anyMatch(card -> card.getId().equals(option.cardId()));
    }

    /** Whether this AI gave up the cast {@code option} names in the current step. */
    protected boolean wasGivenUp(GameData gameData, CastOption option) {
        return givenUpCasts.contains(CastKey.of(option)) && stepOfTurn(gameData).equals(givenUpIn);
    }

    /** Whether this AI gave up a cast of {@code card}, whichever its face, in the current step. */
    protected boolean wasGivenUp(GameData gameData, Card card) {
        return givenUpCasts.stream().anyMatch(cast -> cast.cardId().equals(card.getId()))
                && stepOfTurn(gameData).equals(givenUpIn);
    }

    private static StepOfTurn stepOfTurn(GameData gameData) {
        Set<UUID> permanents = new HashSet<>();
        gameData.forEachPermanent((controllerId, permanent) -> permanents.add(permanent.getId()));
        return new StepOfTurn(gameData.turnNumber, gameData.currentStep, permanents);
    }

    /** Whether the active interaction asks this AI a question of the cast it is making. */
    private boolean asksOwnCast(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (castInProgress == null || active == null || !isAuthorizedFor(gameData, active)) {
            return false;
        }
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        return question != null && castInProgress.option().cardId().equals(question.cast().castCardId());
    }

    /** Whether a mana ability this AI activated to pay for the cast it is making asks it for a color. */
    private boolean asksManaColorForOwnCast(GameData gameData) {
        return castInProgress != null
                && gameData.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice choice
                && aiPlayer.getId().equals(choice.playerId())
                && choice.context() instanceof ChoiceContext.ManaColorChoice;
    }

    /**
     * Answers a question of the cast this AI is making about the spell itself: with the search's next answer when it is
     * one for this step that the step offers, else with what the cast announces, decided now when it wasn't as the cast
     * began ({@link #announcementOf}). Returns false, answering nothing, for a question neither answers.
     */
    private boolean answerCastStep(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        CastAnnouncement planned = castInProgress.announced();
        InteractionAnswer plannedAnswer = planned == null ? null : planned.answer(question, active);
        InteractionAnswer answer = nextSearchedAnswer(question.step(), active);
        if (answer != null) {
            if (question.step().equals(CastStep.FACE.name())
                    || plannedAnswer != null && !answer.equals(plannedAnswer)) {
                castInProgress = castInProgress.unplanned();
            }
        } else if (planned == null) {
            CastAnnouncement announced = announcementOf(gameData, question.spell(gameData), active);
            answer = announced == null ? null : announced.answer(question, active);
        } else if (planned.missesTarget(question, active)) {
            log.info("AI: Giving up a cast in game {}: its targets can't be chosen", gameId);
            send(gameActions::cancelCast);
            return true;
        } else {
            answer = plannedAnswer;
        }
        if (answer == null) {
            return false;
        }
        InteractionAnswer chosen = answer;
        log.info("AI: Answering the {} step of a cast with {} in game {}", question.step(), chosen, gameId);
        send(() -> gameActions.answerInteraction(chosen));
        return true;
    }

    /**
     * The search's next answer when it answers {@code step} and {@code asked} offers it. One it doesn't offer ends the
     * searched line, as its later answers assume it.
     */
    private InteractionAnswer nextSearchedAnswer(String step, PendingInteraction asked) {
        Deque<SimulationAction.AnswerCastStep> line = castInProgress.line();
        if (line.isEmpty() || !line.peekFirst().step().name().equals(step)) {
            return null;
        }
        SimulationAction.AnswerCastStep next = line.pollFirst();
        if (!next.isOfferedBy(asked)) {
            line.clear();
            return null;
        }
        return next.answer();
    }

    /**
     * The modes, or the targets, a cast of {@code spell} from hand would plan, as {@code asked} asks the one or the
     * other; {@code null} when it asks neither.
     */
    private CastAnnouncement announcementOf(GameData gameData, Card spell, PendingInteraction asked) {
        if (spell == null) {
            return null;
        }
        if (asked instanceof PendingInteraction.ColorChoice choice) {
            ModalCastPlan plan = choice.context() instanceof ChoiceContext.CastStepChoice step
                    && step.step() == CastStep.MODES ? prepareModalSpellCast(gameData, spell) : null;
            return plan == null ? null : new CastAnnouncement(
                    findChooseOneEffect(spell).decodeModeIndices(plan.modeIndex()), null, null, null, null);
        }
        if (asked instanceof PendingInteraction.PermanentChoice
                || asked instanceof PendingInteraction.MultiPermanentChoice choice
                && choice.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup) {
            List<UUID> targets = plannedTargets(gameData, spell);
            return targets.isEmpty() ? null : new CastAnnouncement(null, null, targets, null, null);
        }
        return null;
    }

    /** The targets a cast of {@code spell} from hand would plan, best first; empty when it would plan none. */
    private List<UUID> plannedTargets(GameData gameData, Card spell) {
        ModalCastPlan modal = prepareModalSpellCast(gameData, spell);
        if (modal != null) {
            return modal.targetId() == null || modal.targetIds().contains(modal.targetId()) ? modal.targetIds()
                    : Stream.concat(Stream.of(modal.targetId()),
                            modal.targetIds().stream()).toList();
        }
        if (targetSelector.needsMultiTargetSelection(spell)) {
            List<UUID> targets = targetSelector.chooseMultiTargets(gameData, spell, aiPlayer.getId());
            return targets == null ? List.of() : targets;
        }
        UUID target = targetSelector.chooseTarget(gameData, spell, aiPlayer.getId());
        return target == null ? List.of() : List.of(target);
    }

    // ===== Utility =====

    /**
     * Whether this AI seat may act on its priority now. A seat whose turn another player controls
     * never may: that player makes all of its decisions, including what it plays (CR 724.5), and
     * the engine rejects the controlled seat's own casts.
     */
    protected boolean hasPriority(GameData gameData) {
        if (gameData.status != GameStatus.RUNNING) {
            return false;
        }
        synchronized (gameData) {
            if (gameData.interaction.isAwaitingInput()
                    || ActingSeat.controllerOf(gameData, aiPlayer.getId()) != null) {
                return false;
            }
            UUID priorityHolder = getPriorityPlayerId(gameData);
            return priorityHolder != null && priorityHolder.equals(aiPlayer.getId());
        }
    }

    /**
     * Makes the controlled player's priority decision when this AI seat controls that player
     * (CR 724.5). The controlled seat cannot act for itself, so without this answer nobody would.
     * The AI passes: playing the controlled player's cards would need every cast, target and mana
     * choice made from that player's zones, which the decision code here does not model. The
     * engine translates the controller's pass into the controlled player's
     * ({@code ActingSeat}, in {@code GameService.act}).
     *
     * @return true when the controlled player held priority and this AI passed it
     */
    private boolean passPriorityForControlledPlayer(GameData gameData) {
        if (gameData.status != GameStatus.RUNNING) {
            return false;
        }
        UUID controlledId;
        synchronized (gameData) {
            controlledId = ActingSeat.controlledPlayer(gameData);
            if (controlledId == null || !aiPlayer.getId().equals(ActingSeat.controllerOf(gameData, controlledId))
                    || gameData.interaction.isAwaitingInput()
                    || !controlledId.equals(getPriorityPlayerId(gameData))) {
                return false;
            }
        }
        log.info("AI: Passing priority for the controlled player {} in game {}",
                gameData.playerIdToName.get(controlledId), gameId);
        send(() -> gameActions.handlePassPriority(new PassPriorityRequest()));
        return true;
    }

    protected UUID getPriorityPlayerId(GameData gameData) {
        return gameData.currentPriorityPlayerId();
    }

    /**
     * Merges must-attack indices into an attacker list, ensuring all creatures
     * with "attacks each combat if able" are included.
     */
    protected List<Integer> enforceMustAttack(List<Integer> attackerIndices, List<Integer> mustAttackIndices) {
        if (mustAttackIndices.isEmpty()) return attackerIndices;
        LinkedHashSet<Integer> merged = new LinkedHashSet<>(attackerIndices);
        merged.addAll(mustAttackIndices);
        return new ArrayList<>(merged);
    }

    /**
     * Ensures the attacker list is non-empty when an opponent's effect forces
     * the player to attack with at least one creature (e.g. Trove of Temptation).
     * If the list is empty and the player is forced, picks the first available attacker.
     */
    protected List<Integer> enforceMustAttackWithAtLeastOne(GameData gameData, List<Integer> attackerIndices,
                                                            List<Integer> availableIndices) {
        if (!attackerIndices.isEmpty() || availableIndices.isEmpty()) return attackerIndices;
        if (!combatAttackService.isOpponentForcedToAttack(
                gameData, activeDecisionPlayerId(gameData))) {
            return attackerIndices;
        }
        List<Integer> legalAvailableIndices = removeUnmetAttackRestrictions(gameData, availableIndices);
        if (legalAvailableIndices.isEmpty()) {
            return attackerIndices;
        }
        List<Integer> forced = new ArrayList<>(attackerIndices);
        forced.add(legalAvailableIndices.getFirst());
        return forced;
    }

    /**
     * Returns the maximum number of attackers the AI can afford given the current
     * attack taxes (e.g. Windborn Muse / Ghostly Prison / Norn's Annex). The AI
     * never treats its last life point as spendable, so it cannot choose an attack
     * declaration that immediately loses the game. Returns {@link Integer#MAX_VALUE}
     * if there is no attack tax.
     */
    protected int getMaxAffordableAttackers(GameData gameData) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        int taxPerCreature = castingCostService.getAttackPaymentPerCreature(gameData, actingPlayerId);
        List<ManaColor> phyrexianPayments = castingCostService.getPhyrexianAttackPaymentsPerCreature(
                gameData, actingPlayerId);
        if (taxPerCreature <= 0 && phyrexianPayments.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        // Use safe pool that excludes mana sources requiring a color choice
        // (e.g. Birds of Paradise) to avoid overwriting the ATTACKER_DECLARATION state.
        VirtualManaPool virtualPool = manaManager.buildSafeVirtualManaPool(gameData, actingPlayerId);
        int totalMana = virtualPool.getTotal();
        int lifePaymentUnits = gameQueryService.canPlayerLoseLife(gameData, actingPlayerId)
                ? Math.max(0, gameData.getLife(actingPlayerId) - 1) / 2
                : 0;

        int upperBound = Integer.MAX_VALUE;
        if (taxPerCreature > 0) {
            upperBound = totalMana / taxPerCreature;
        }
        if (!phyrexianPayments.isEmpty()) {
            long phyrexianUpperBound = ((long) totalMana + lifePaymentUnits) / phyrexianPayments.size();
            upperBound = (int) Math.min(upperBound, Math.min(Integer.MAX_VALUE, phyrexianUpperBound));
        }

        int low = 0;
        int high = upperBound;
        while (low < high) {
            int candidate = low + (high - low + 1) / 2;
            if (canAffordAttackTax(candidate, (long) taxPerCreature * candidate, phyrexianPayments,
                    virtualPool, totalMana, lifePaymentUnits)) {
                low = candidate;
            } else {
                high = candidate - 1;
            }
        }
        return low;
    }

    private boolean canAffordAttackTax(int attackerCount, long genericRequired,
                                       List<ManaColor> phyrexianPayments, VirtualManaPool virtualPool,
                                       int totalMana, int lifePaymentUnits) {
        if (genericRequired > totalMana) {
            return false;
        }

        return phyrexianLifePaymentUnits(attackerCount, genericRequired,
                phyrexianPayments, virtualPool, totalMana) <= lifePaymentUnits;
    }

    private long phyrexianLifePaymentUnits(int attackerCount, long genericRequired,
                                            List<ManaColor> phyrexianPayments,
                                            VirtualManaPool virtualPool, int totalMana) {
        long phyrexianRequired = (long) phyrexianPayments.size() * attackerCount;
        if (phyrexianRequired == 0) {
            return 0;
        }

        long matchingColoredMana = 0;
        for (ManaColor color : ManaColor.values()) {
            long symbolsOfColor = phyrexianPayments.stream().filter(color::equals).count();
            if (symbolsOfColor == 0) {
                continue;
            }
            int available = virtualPool.get(color);
            matchingColoredMana += Math.min((long) available, symbolsOfColor * attackerCount);
        }

        long manaLeftAfterGenericTax = Math.max(0, totalMana - genericRequired);
        long phyrexianPaidWithMana = Math.min(matchingColoredMana, manaLeftAfterGenericTax);
        return phyrexianRequired - phyrexianPaidWithMana;
    }

    /**
     * Caps the attacker list to the maximum affordable given the attack tax,
     * then taps lands to pay the tax before the declaration is sent.
     * Uses only mana sources that won't trigger interactive choices (e.g. skips
     * Birds of Paradise) to avoid corrupting the ATTACKER_DECLARATION interaction state.
     *
     * <p>Also enforces CR 508.1c: if the final list is a single attacker with
     * "can't attack alone" (Jackal Familiar, etc.), drops it. Adding another
     * attacker isn't safe once tax has been paid, so we just clear the list —
     * AIs that want to keep Jackal attacking should pair it before calling this.
     */
    protected List<Integer> prepareAttackersForTax(GameData gameData, List<Integer> attackerIndices) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        attackerIndices = enforceCanOnlyAttackAlone(gameData, actingPlayerId, attackerIndices);
        attackerIndices = removeUnmetAttackRestrictions(gameData, attackerIndices);
        attackerIndices = capAttackersToCombatMaximum(gameData, attackerIndices);
        List<ManaColor> phyrexianPayments = castingCostService.getPhyrexianAttackPaymentsPerCreature(
                gameData, actingPlayerId);
        if (attackerIndices.isEmpty()) {
            return dropLoneCantAttackAlone(gameData, attackerIndices);
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        boolean hasGenericTax = battlefield != null && attackerIndices.stream()
                .filter(index -> index >= 0 && index < battlefield.size())
                .anyMatch(index -> genericAttackTax(gameData, actingPlayerId, battlefield.get(index)) > 0);
        if (phyrexianPayments.isEmpty() && !hasGenericTax) {
            return dropLoneCantAttackAlone(gameData, attackerIndices);
        }
        if (battlefield == null) {
            return List.of();
        }

        VirtualManaPool virtualPool = manaManager.buildSafeVirtualManaPool(gameData, actingPlayerId);
        int totalMana = virtualPool.getTotal();
        int lifePaymentUnits = gameQueryService.canPlayerLoseLife(gameData, actingPlayerId)
                ? Math.max(0, gameData.getLife(actingPlayerId) - 1) / 2
                : 0;
        List<Integer> capped = new ArrayList<>();
        long totalGenericTax = 0;
        for (int attackerIndex : attackerIndices) {
            if (attackerIndex < 0 || attackerIndex >= battlefield.size()) {
                continue;
            }
            long candidateGenericTax = totalGenericTax
                    + genericAttackTax(gameData, actingPlayerId, battlefield.get(attackerIndex));
            int candidateCount = capped.size() + 1;
            if (canAffordAttackTax(candidateCount, candidateGenericTax, phyrexianPayments,
                    virtualPool, totalMana, lifePaymentUnits)) {
                capped.add(attackerIndex);
                totalGenericTax = candidateGenericTax;
            }
        }
        capped = removeUnmetAttackRestrictions(gameData, capped);
        totalGenericTax = capped.stream()
                .mapToLong(index -> genericAttackTax(gameData, actingPlayerId, battlefield.get(index)))
                .sum();
        if (capped.isEmpty()) {
            return List.of();
        }
        if (!phyrexianPayments.isEmpty() && !isPhyrexianLifePaymentWorthwhile(
                gameData, capped, totalGenericTax, phyrexianPayments)) {
            return List.of();
        }
        // Tap lands to put enough mana in the pool to pay the tax.
        // skipChoiceSources=true avoids mana abilities like Birds of Paradise that
        // require a color choice, which would overwrite the ATTACKER_DECLARATION state.
        StringBuilder taxCost = new StringBuilder();
        if (totalGenericTax > 0) {
            taxCost.append('{').append(totalGenericTax).append('}');
        }
        for (int i = 0; i < capped.size(); i++) {
            for (ManaColor color : phyrexianPayments) {
                taxCost.append('{').append(color.getCode()).append('}');
            }
        }
        String taxCostStr = taxCost.toString();
        manaManager.tapLandsForCost(gameData, actingPlayerId, taxCostStr, 0, manaTapAction(), true,
                new ManaPaidFor.CombatCost());
        // A mana source used to pay the tax may have been one of the selected attackers
        // (e.g. Leaden Myr tapped for mana). Remove any attackers that are now tapped.
        capped = capped.stream()
                .filter(idx -> idx < battlefield.size() && !battlefield.get(idx).isTapped())
                .toList();
        return removeUnmetAttackRestrictions(gameData, capped);
    }

    /**
     * Generic mana the engine charges for {@code attacker} to attack the opponent, the target the AI attacks by
     * default: the defender's taxes, which may depend on the attacker (Nils, Discipline Enforcer), plus those on the
     * attacker itself.
     */
    private long genericAttackTax(GameData gameData, UUID attackingPlayerId, Permanent attacker) {
        return (long) castingCostService.getAttackPaymentPerCreature(gameData, attackingPlayerId,
                AiUtils.getOpponentId(gameData, attackingPlayerId), attacker)
                + gameQueryService.getCreatureAttackTax(gameData, attacker);
    }

    /**
     * Removes creatures that can only attack alone when the AI selected a larger attacking group.
     * If every selected creature has that restriction, keeps one legal singleton declaration.
     */
    private List<Integer> enforceCanOnlyAttackAlone(GameData gameData, UUID actingPlayerId,
                                                    List<Integer> attackerIndices) {
        if (attackerIndices.size() <= 1) {
            return attackerIndices;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        if (battlefield == null) {
            return attackerIndices;
        }
        Integer requiredLoneAttacker = findRequiredLoneAttacker(gameData, battlefield, attackerIndices);
        if (requiredLoneAttacker != null) {
            return List.of(requiredLoneAttacker);
        }
        List<Integer> unrestricted = attackerIndices.stream()
                .filter(index -> index >= 0 && index < battlefield.size())
                .filter(index -> !combatAttackService.canOnlyAttackAlone(gameData, battlefield.get(index)))
                .toList();
        return unrestricted.isEmpty() ? List.of(attackerIndices.getFirst()) : unrestricted;
    }

    /**
     * The selected creature that both can only attack alone and must attack in the declaration
     * obeying the most attack requirements (a goaded creature enchanted by Errantry, say), or
     * {@code null}. The engine's requirement-maximizing declaration only lists such a creature
     * when attacking with it alone obeys the most requirements possible, so CR 508.1d makes that
     * singleton the declaration to send — dropping it instead to keep its companions disobeys a
     * requirement that a restriction-legal declaration could have obeyed.
     */
    private Integer findRequiredLoneAttacker(GameData gameData, List<Permanent> battlefield,
                                             List<Integer> attackerIndices) {
        if (attackerIndices.size() <= 1) {
            return null;
        }
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration == null) {
            return null;
        }
        return declaration.mustAttackIndices().stream()
                .filter(attackerIndices::contains)
                .filter(index -> index >= 0 && index < battlefield.size())
                .filter(index -> combatAttackService.canOnlyAttackAlone(gameData, battlefield.get(index)))
                .findFirst()
                .orElse(null);
    }

    private boolean isPhyrexianLifePaymentWorthwhile(GameData gameData, List<Integer> attackerIndices,
                                                      long genericTax,
                                                      List<ManaColor> phyrexianPayments) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        VirtualManaPool virtualPool = manaManager.buildSafeVirtualManaPool(gameData, actingPlayerId);
        long lifeCost = 2L * phyrexianLifePaymentUnits(attackerIndices.size(), genericTax,
                phyrexianPayments, virtualPool, virtualPool.getTotal());
        if (lifeCost == 0) {
            return true;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        if (battlefield == null) {
            return false;
        }
        long totalPower = attackerIndices.stream()
                .filter(index -> index >= 0 && index < battlefield.size())
                .mapToLong(index -> Math.max(0, gameQueryService.getEffectivePower(gameData, battlefield.get(index))))
                .sum();
        UUID opponentId = gameQueryService.getOpponentId(gameData, actingPlayerId);
        boolean potentiallyLethal = totalPower >= gameData.getLife(opponentId);
        return potentiallyLethal || totalPower >= lifeCost;
    }

    /**
     * CR 508.1c: if the only remaining attacker has "can't attack alone",
     * return an empty list. Used as the final legality gate before declaration.
     */
    private List<Integer> dropLoneCantAttackAlone(GameData gameData, List<Integer> attackerIndices) {
        if (attackerIndices.size() != 1) {
            return attackerIndices;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(activeDecisionPlayerId(gameData));
        if (battlefield == null) {
            return attackerIndices;
        }
        Permanent sole = battlefield.get(attackerIndices.getFirst());
        return combatAttackService.hasUnmetCompanionRestriction(gameData, sole, true, List.of(sole))
                ? List.of() : attackerIndices;
    }

    /**
     * Trims a blocker declaration to the blocks whose additional costs the defending player can
     * actually pay, and floats the mana those costs need.
     *
     * <p>CR 509.1d locks in the total cost of every declared block, CR 509.1e then gives the
     * defending player a window to activate mana abilities, and CR 509.1f requires the whole cost
     * to be paid at once — so the engine validates the declaration as a unit and rejects all of it
     * when the pool or life total falls short, costing the AI every block instead of the one it
     * couldn't pay for. Paying is never mandatory (CR 509.1c), so giving up the unaffordable
     * blocks is the legal way out: attackers are considered in order of damage prevented per mana
     * spent, so the biggest threats keep their blockers.
     */
    protected List<BlockerAssignment> prepareBlockersForTax(GameData gameData,
                                                            List<BlockerAssignment> assignments) {
        if (assignments.isEmpty()) {
            return assignments;
        }
        UUID defenderId = gameQueryService.getOpponentId(gameData, gameData.activePlayerId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
        if (defenderBattlefield == null || attackerBattlefield == null
                || !indicesInRange(assignments, defenderBattlefield, attackerBattlefield)) {
            return assignments;
        }
        assignments = dropIncompleteAllDefendingCreatureBlocks(
                gameData, defenderBattlefield, attackerBattlefield, assignments);
        if (assignments.isEmpty()) {
            return assignments;
        }
        BlockTax tax = new BlockTax(gameData, defenderBattlefield, attackerBattlefield);
        if (tax.mana(assignments) == 0 && tax.life(assignments) == 0) {
            return assignments;
        }

        // Only the defending player can pay, so their own mana sources are tappable only when
        // this AI holds that seat (Melee hands the declaration to the attacking player instead).
        boolean canTapForTax = defenderId.equals(aiPlayer.getId());
        int manaBudget = canTapForTax
                ? manaManager.buildSafeVirtualManaPool(gameData, defenderId).getTotal()
                : gameData.playerManaPools.get(defenderId).getTotal();
        int lifeBudget = gameQueryService.canPlayerLoseLife(gameData, defenderId)
                ? gameData.getLife(defenderId)
                : 0;

        List<BlockerAssignment> affordable = tax.affordableBlocks(assignments, manaBudget, lifeBudget);
        int manaOwed = tax.mana(affordable);
        if (canTapForTax && manaOwed > 0) {
            manaManager.tapLandsForCost(gameData, defenderId, "{" + manaOwed + "}", 0,
                    manaTapAction(), true, new ManaPaidFor.CombatCost());
            // A mana source tapped for the cost may have been one of the blockers (Llanowar Elves),
            // and a source can still refuse to tap — re-fit against what actually happened.
            affordable = affordable.stream()
                    .filter(a -> !defenderBattlefield.get(a.blockerIndex()).isTapped())
                    .toList();
            affordable = tax.affordableBlocks(affordable,
                    gameData.playerManaPools.get(defenderId).getTotal(), lifeBudget);
        }
        if (affordable.size() != assignments.size()) {
            log.info("AI: Dropping {} of {} blocks in game {} whose block cost can't be paid",
                    assignments.size() - affordable.size(), assignments.size(), gameId);
        }
        List<BlockerAssignment> legal = dropBlocksLeftUnderfilled(
                gameData, defenderBattlefield, attackerBattlefield, affordable);
        return dropIncompleteAllDefendingCreatureBlocks(
                gameData, defenderBattlefield, attackerBattlefield, legal);
    }

    private boolean indicesInRange(List<BlockerAssignment> assignments, List<Permanent> defenderBattlefield,
                                   List<Permanent> attackerBattlefield) {
        return assignments.stream().allMatch(a ->
                a.blockerIndex() >= 0 && a.blockerIndex() < defenderBattlefield.size()
                        && a.attackerIndex() >= 0 && a.attackerIndex() < attackerBattlefield.size());
    }

    /**
     * Drops blocks left illegal after unaffordable ones were removed: an attacker whose remaining
     * blockers no longer meet its minimum (menace), and a lone blocker that can't block alone
     * (CR 509.1a — an unmet blocking restriction makes the whole declaration illegal).
     */
    private List<BlockerAssignment> dropBlocksLeftUnderfilled(GameData gameData, List<Permanent> defenderBattlefield,
                                                             List<Permanent> attackerBattlefield,
                                                             List<BlockerAssignment> assignments) {
        Map<Integer, Long> blockersPerAttacker = assignments.stream()
                .collect(Collectors.groupingBy(BlockerAssignment::attackerIndex, Collectors.counting()));
        List<BlockerAssignment> kept = assignments.stream()
                .filter(a -> blockersPerAttacker.get(a.attackerIndex()) >= AiUtils.minimumBlockersRequiredToBlock(
                        gameData, gameQueryService, attackerBattlefield.get(a.attackerIndex())))
                .toList();

        Set<Integer> uniqueBlockers = kept.stream()
                .map(BlockerAssignment::blockerIndex)
                .collect(Collectors.toSet());
        if (uniqueBlockers.size() == 1) {
            Permanent sole = defenderBattlefield.get(uniqueBlockers.iterator().next());
            if (combatAttackService.hasUnmetCompanionRestriction(gameData, sole, false, List.of(sole))) {
                return List.of();
            }
        }
        return kept;
    }

    private List<BlockerAssignment> dropIncompleteAllDefendingCreatureBlocks(
            GameData gameData, List<Permanent> defenderBattlefield, List<Permanent> attackerBattlefield,
            List<BlockerAssignment> assignments) {
        if (assignments.isEmpty()) {
            return assignments;
        }
        BlockLegalityContext blockContext =
                blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);
        Set<Integer> incompleteAttackers = assignments.stream()
                .map(BlockerAssignment::attackerIndex)
                .filter(attackerIdx -> isIndexInRange(attackerIdx, attackerBattlefield))
                .filter(attackerIdx -> blockLegalityService.requiresAllDefendingCreaturesToBlock(
                        blockContext, attackerBattlefield.get(attackerIdx)))
                .filter(attackerIdx -> !hasCompleteAllDefendingCreatureBlock(
                        gameData, blockContext, defenderBattlefield, attackerBattlefield, assignments, attackerIdx))
                .collect(Collectors.toSet());
        if (incompleteAttackers.isEmpty()) {
            return assignments;
        }
        return assignments.stream()
                .filter(assignment -> !incompleteAttackers.contains(assignment.attackerIndex()))
                .toList();
    }

    private boolean hasCompleteAllDefendingCreatureBlock(
            GameData gameData, BlockLegalityContext blockContext, List<Permanent> defenderBattlefield,
            List<Permanent> attackerBattlefield, List<BlockerAssignment> assignments, int attackerIdx) {
        Permanent attacker = attackerBattlefield.get(attackerIdx);
        List<Integer> defendingCreatureIndices = defendingCreatureIndices(gameData, defenderBattlefield);
        if (!canAllDefendingCreaturesBlock(
                gameData, blockContext, defenderBattlefield, attacker, defendingCreatureIndices)) {
            return false;
        }
        Set<Integer> assignedBlockers = assignments.stream()
                .filter(assignment -> assignment.attackerIndex() == attackerIdx)
                .map(BlockerAssignment::blockerIndex)
                .collect(Collectors.toSet());
        long assignedBlockCount = assignments.stream()
                .filter(assignment -> assignment.attackerIndex() == attackerIdx)
                .count();
        return assignedBlockCount == defendingCreatureIndices.size()
                && assignedBlockers.equals(new HashSet<>(defendingCreatureIndices));
    }

    /**
     * The additional cost of a set of declared blocks, computed the way
     * {@code CombatBlockService.declareBlockers} computes it: pair-specific mana is summed per
     * blocker-attacker pair, while board-wide mana and life are charged once per blocker; life
     * uses the highest applicable rate (CR 509.1d — one locked-in total).
     */
    private final class BlockTax {

        private final GameData gameData;
        private final List<Permanent> defenderBattlefield;
        private final List<Permanent> attackerBattlefield;

        private BlockTax(GameData gameData, List<Permanent> defenderBattlefield,
                         List<Permanent> attackerBattlefield) {
            this.gameData = gameData;
            this.defenderBattlefield = defenderBattlefield;
            this.attackerBattlefield = attackerBattlefield;
        }

        private int mana(List<BlockerAssignment> assignments) {
            return mana(assignments, Map.of());
        }

        private int mana(List<BlockerAssignment> assignments, Map<UUID, Integer> alreadyCharged) {
            int pairTax = assignments.stream().mapToInt(this::pairMana).sum();
            Map<UUID, Integer> charged = globalManaByBlocker(assignments, alreadyCharged);
            int globalTax = charged.entrySet().stream()
                    .mapToInt(entry -> entry.getValue() - alreadyCharged.getOrDefault(entry.getKey(), 0))
                    .sum();
            return pairTax + globalTax;
        }

        private int pairMana(BlockerAssignment assignment) {
            return gameQueryService.getBlockManaTax(gameData, blocker(assignment), attacker(assignment));
        }

        private Map<UUID, Integer> globalManaByBlocker(List<BlockerAssignment> assignments,
                                                        Map<UUID, Integer> alreadyCharged) {
            Map<UUID, Integer> charged = new HashMap<>(alreadyCharged);
            for (BlockerAssignment assignment : assignments) {
                int manaTax = gameQueryService.getGlobalBlockManaTax(gameData, blocker(assignment));
                if (manaTax > 0) {
                    charged.merge(blocker(assignment).getId(), manaTax, Math::max);
                }
            }
            return charged;
        }

        private int life(List<BlockerAssignment> assignments) {
            return lifeByBlocker(assignments, new HashMap<>()).values().stream()
                    .mapToInt(Integer::intValue)
                    .sum();
        }

        private Map<UUID, Integer> lifeByBlocker(List<BlockerAssignment> assignments,
                                                 Map<UUID, Integer> alreadyCharged) {
            Map<UUID, Integer> charged = new HashMap<>(alreadyCharged);
            for (BlockerAssignment assignment : assignments) {
                int lifeTax = gameQueryService.getGlobalBlockLifeTax(
                        gameData, blocker(assignment), attacker(assignment));
                if (lifeTax > 0) {
                    charged.merge(blocker(assignment).getId(), lifeTax, Math::max);
                }
            }
            return charged;
        }

        /**
         * The largest subset of {@code assignments} the budgets cover, decided one attacker at a
         * time so no attacker is left blocked by fewer creatures than it may legally be blocked by.
         * Blocks preventing the most damage per mana are considered first, free ones before all of
         * them.
         */
        private List<BlockerAssignment> affordableBlocks(List<BlockerAssignment> assignments,
                                                         int manaBudget, int lifeBudget) {
            Map<Integer, List<BlockerAssignment>> byAttacker = assignments.stream()
                    .collect(Collectors.groupingBy(BlockerAssignment::attackerIndex,
                            LinkedHashMap::new, Collectors.toList()));
            List<List<BlockerAssignment>> ranked = new ArrayList<>(byAttacker.values());
            ranked.sort(Comparator.comparingDouble(group -> -damagePreventedPerMana(group)));

            Set<BlockerAssignment> kept = new LinkedHashSet<>();
            Map<UUID, Integer> lifeCharged = new HashMap<>();
            Map<UUID, Integer> manaCharged = new HashMap<>();
            int manaSpent = 0;
            for (List<BlockerAssignment> group : ranked) {
                List<BlockerAssignment> fitted = fitToBudget(
                        group, manaBudget - manaSpent, lifeBudget, lifeCharged, manaCharged);
                if (fitted.isEmpty()) {
                    continue;
                }
                manaSpent += mana(fitted, manaCharged);
                lifeCharged = lifeByBlocker(fitted, lifeCharged);
                manaCharged = globalManaByBlocker(fitted, manaCharged);
                kept.addAll(fitted);
            }
            return assignments.stream().filter(kept::contains).toList();
        }

        /**
         * The blockers of one attacker that still fit the remaining budgets, cheapest first.
         * Empty when what fits is fewer than the attacker may legally be blocked by (menace), since
         * an underfilled block is an illegal declaration rather than a cheaper one.
         */
        private List<BlockerAssignment> fitToBudget(List<BlockerAssignment> group, int manaLeft,
                                                    int lifeBudget, Map<UUID, Integer> lifeCharged,
                                                    Map<UUID, Integer> manaCharged) {
            Permanent groupAttacker = attacker(group.getFirst());
            if (requiresAllDefendingCreaturesToBlock(groupAttacker)) {
                int groupMana = mana(group, manaCharged);
                int groupLife = lifeByBlocker(group, lifeCharged).values().stream()
                        .mapToInt(Integer::intValue)
                        .sum();
                return groupMana <= manaLeft && groupLife <= lifeBudget ? group : List.of();
            }

            List<BlockerAssignment> fitted = new ArrayList<>();
            Map<UUID, Integer> life = lifeCharged;
            Map<UUID, Integer> globalMana = new HashMap<>(manaCharged);
            int manaSpent = 0;
            for (BlockerAssignment assignment : group.stream()
                    .sorted(Comparator.comparingInt(this::pairMana))
                    .toList()) {
                int manaTax = mana(List.of(assignment), globalMana);
                Map<UUID, Integer> withAssignment = lifeByBlocker(List.of(assignment), life);
                int lifeSpent = withAssignment.values().stream().mapToInt(Integer::intValue).sum();
                if (manaSpent + manaTax > manaLeft || lifeSpent > lifeBudget) {
                    continue;
                }
                manaSpent += manaTax;
                globalMana = globalManaByBlocker(List.of(assignment), globalMana);
                life = withAssignment;
                fitted.add(assignment);
            }
            int minimumBlockers = AiUtils.minimumBlockersRequiredToBlock(
                    gameData, gameQueryService, groupAttacker);
            return fitted.size() >= minimumBlockers ? fitted : List.of();
        }

        private boolean requiresAllDefendingCreaturesToBlock(Permanent attacker) {
            BlockLegalityContext context =
                    blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);
            return blockLegalityService.requiresAllDefendingCreaturesToBlock(context, attacker);
        }

        private double damagePreventedPerMana(List<BlockerAssignment> group) {
            int damagePrevented = gameQueryService.getEffectivePower(gameData, attacker(group.getFirst()));
            int manaTax = mana(group);
            return manaTax == 0 ? Double.MAX_VALUE : (double) damagePrevented / manaTax;
        }

        private Permanent blocker(BlockerAssignment assignment) {
            return defenderBattlefield.get(assignment.blockerIndex());
        }

        private Permanent attacker(BlockerAssignment assignment) {
            return attackerBattlefield.get(assignment.attackerIndex());
        }
    }

    /**
     * Declares attackers, recovering from an engine rejection so a legality disagreement can
     * never leave the declare-attackers step waiting forever.
     *
     * <p>The engine validates a declaration as a unit, so a rejection leaves the step still
     * awaiting one — and unlike a rejected cast, there is no later priority pass to try again
     * from. The two families of rejection want opposite fallbacks: restrictions (CR 508.1c —
     * "can't attack alone", "can't attack unless …") are never disobeyed by attacking with
     * nothing, and requirements (CR 508.1d — "attacks each combat if able") are all obeyed by
     * attacking with everything able. Requirements are only enforced when attacking is free
     * ({@code CombatAttackService.getMustAttackIndices} yields nothing under an attack tax), so
     * the all-in fallback never has a cost left to float.
     */
    protected void sendAttackerDeclaration(DeclareAttackersRequest request) {
        GameData gameData = gameRegistry.getActive(gameId);
        DeclareAttackersRequest combatLimitLegalRequest = gameData == null
                ? request
                : gameQueryService.withQueryScope(
                        gameData, () -> normalizeAttackerDeclaration(gameData, request));
        String rejection = attemptAttackerDeclaration(combatLimitLegalRequest);
        if (rejection == null) {
            return;
        }
        log.warn("AI: Attacker declaration rejected in game {}: {}; falling back to a legal declaration.",
                gameId, rejection);

        if (!request.attackerIndices().isEmpty()) {
            rejection = attemptAttackerDeclaration(new DeclareAttackersRequest(List.of(), null));
            if (rejection == null) {
                return;
            }
        }

        if (gameData == null) {
            return;
        }
        DeclareAttackersRequest fallback = gameQueryService.withQueryScope(
                gameData, () -> findLegalFallbackAttackerDeclaration(gameData));
        if (!fallback.attackerIndices().isEmpty()) {
            rejection = attemptAttackerDeclaration(fallback);
            if (rejection == null) {
                return;
            }
        }
        log.error("AI: No legal attacker declaration found in game {}; last rejection: {}", gameId, rejection);
    }

    private DeclareAttackersRequest normalizeAttackerDeclaration(
            GameData gameData, DeclareAttackersRequest request) {
        DeclareAttackersRequest combatLimitLegalRequest = legalizeAttackerDeclaration(gameData, request);
        if (combatLimitLegalRequest.attackerIndices().isEmpty()
                && combatAttackService.isOpponentForcedToAttack(
                        gameData, activeDecisionPlayerId(gameData))) {
            DeclareAttackersRequest forcedFallback = findLegalFallbackAttackerDeclaration(gameData);
            if (!forcedFallback.attackerIndices().isEmpty()) {
                combatLimitLegalRequest = forcedFallback;
            }
        }
        return combatLimitLegalRequest;
    }

    private DeclareAttackersRequest findLegalFallbackAttackerDeclaration(GameData gameData) {
        UUID attackingPlayerId = activeDecisionPlayerId(gameData);
        List<Integer> allAttackable = combatAttackService.getAttackableCreatureIndices(gameData, attackingPlayerId);
        if (allAttackable == null || allAttackable.isEmpty()) {
            return new DeclareAttackersRequest(List.of(), null);
        }

        return legalizeAttackerDeclaration(gameData, new DeclareAttackersRequest(allAttackable, null));
    }

    /**
     * Fits a candidate declaration to the engine's legality check: adds the required attackers, keeps only attack
     * targets each attacker may attack, then drops attackers that break a restriction (CR 508.1c), exceed a limit on
     * how many creatures attack, or whose non-mana attack costs can't be paid.
     *
     * <p>Whether a conditional "also attacks if able" requirement is obeyable depends on the final attackers, and
     * dropping attackers can make room for a creature the requirement names — a creature that can only attack alone
     * leaves, and the Ekundu Cyclops it was keeping out may now join. CR 508.1d would make the smaller declaration
     * illegal without that creature, so the requirements are applied again to every trimmed declaration until it no
     * longer changes.
     */
    private DeclareAttackersRequest legalizeAttackerDeclaration(
            GameData gameData, DeclareAttackersRequest request) {
        DeclareAttackersRequest legal = enforceAttackerDeclarationRequirements(gameData, request);
        for (int pass = 0; pass < MAX_ATTACKER_DECLARATION_PASSES; pass++) {
            DeclareAttackersRequest next = enforceConditionalAttackRequirements(gameData, legal);
            next = assignRequiredAttackTargets(gameData, removeAttackersThatCannotAttackDefaultTarget(gameData, next));
            next = removeUnmetAttackRestrictions(gameData, next);
            next = capAttackersToCombatMaximum(gameData, next);
            next = removeUnmetAttackRestrictions(gameData, next);
            next = fitAttackersToNonManaCosts(gameData, next);
            if (next.equals(legal)) {
                break;
            }
            legal = next;
        }
        return legal;
    }

    /**
     * Keeps an ordered subset whose declaration-wide non-mana attack costs (creatures to tap, permanents to
     * return or sacrifice, including those another permanent charges, Flooded Woodlands) can be paid.
     * Required attackers are considered first so an optional attacker cannot consume the creature
     * needed to pay a required attacker's cost.
     */
    private DeclareAttackersRequest fitAttackersToNonManaCosts(
            GameData gameData, DeclareAttackersRequest request) {
        if (request.attackerIndices().isEmpty()) {
            return request;
        }

        UUID attackingPlayerId = activeDecisionPlayerId(gameData);
        List<Permanent> battlefield = gameData.playerBattlefields.get(attackingPlayerId);
        if (battlefield == null
                || combatAttackService.canPayNonManaAttackCosts(gameData, attackingPlayerId, request.attackerIndices())) {
            return request;
        }

        Set<Integer> requested = new HashSet<>(request.attackerIndices());
        LinkedHashSet<Integer> ordered = new LinkedHashSet<>();
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration != null) {
            declaration.mustAttackIndices().stream()
                    .filter(requested::contains)
                    .forEach(ordered::add);
        }
        ordered.addAll(request.attackerIndices());

        List<Integer> fitted = new ArrayList<>(ordered.size());
        for (int attackerIndex : ordered) {
            List<Integer> candidate = new ArrayList<>(fitted);
            candidate.add(attackerIndex);
            if (combatAttackService.canPayNonManaAttackCosts(gameData, attackingPlayerId, candidate)) {
                fitted.add(attackerIndex);
            }
        }
        if (fitted.equals(request.attackerIndices())) {
            return request;
        }
        return new DeclareAttackersRequest(fitted, request.attackTargets(), request.bands());
    }

    private DeclareAttackersRequest enforceAttackerDeclarationRequirements(
            GameData gameData, DeclareAttackersRequest request) {
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration == null || declaration.mustAttackIndices().isEmpty()
                || request.attackerIndices().containsAll(declaration.mustAttackIndices())) {
            return request;
        }

        LinkedHashSet<Integer> mergedIndices = new LinkedHashSet<>(request.attackerIndices());
        mergedIndices.addAll(declaration.mustAttackIndices());
        return new DeclareAttackersRequest(new ArrayList<>(mergedIndices),
                request.attackTargets(), request.bands());
    }

    /**
     * Adds conditional "also attacks if able" requirements for the candidate declaration before
     * the request reaches the engine. These requirements cannot be represented by the ordinary
     * must-attack list because whether they apply depends on the other attackers selected.
     */
    private DeclareAttackersRequest enforceConditionalAttackRequirements(
            GameData gameData, DeclareAttackersRequest request) {
        if (request.attackerIndices().isEmpty()) {
            return request;
        }

        UUID attackingPlayerId = activeDecisionPlayerId(gameData);
        List<Integer> attackableIndices = combatAttackService.getAttackableCreatureIndices(
                gameData, attackingPlayerId);
        Map<Integer, UUID> attackTargets = new HashMap<>();
        if (request.attackTargets() != null) {
            request.attackTargets().forEach((index, targetId) -> attackTargets.put(index, UUID.fromString(targetId)));
        }
        Map<Integer, UUID> required = combatAttackService.getMustAttackAlongsideTargets(
                gameData, attackingPlayerId, attackableIndices, request.attackerIndices(), attackTargets);
        if (required.isEmpty()) {
            return request;
        }

        LinkedHashSet<Integer> mergedIndices = new LinkedHashSet<>(request.attackerIndices());
        mergedIndices.addAll(required.keySet());
        // An added creature attacks what the engine found it can attack without a cost; the defending player is the
        // default and needs no entry.
        UUID defaultTarget = AiUtils.getOpponentId(gameData, attackingPlayerId);
        Map<Integer, String> targets = request.attackTargets() == null
                ? new LinkedHashMap<>() : new LinkedHashMap<>(request.attackTargets());
        required.forEach((index, targetId) -> {
            if (!targetId.equals(defaultTarget)) {
                targets.put(index, targetId.toString());
            }
        });
        return removeAttackersThatCannotAttackDefaultTarget(gameData,
                new DeclareAttackersRequest(new ArrayList<>(mergedIndices),
                        targets.isEmpty() ? null : targets, request.bands()),
                required.keySet());
    }

    /**
     * The combat service exposes target-independent attackers for the declaration prompt, while
     * the AI's default request attacks the opponent. Remove optional creatures barred by a
     * defender-scoped restriction, while assigning a required creature to another legal target
     * when the defending player is unavailable. Attackers the request already points at a target
     * keep it; only those left attacking the opponent by default are checked, so a creature a
     * conditional requirement adds beside redirected attackers is checked too.
     */
    private DeclareAttackersRequest removeAttackersThatCannotAttackDefaultTarget(
            GameData gameData, DeclareAttackersRequest request) {
        return removeAttackersThatCannotAttackDefaultTarget(gameData, request, Set.of());
    }

    private DeclareAttackersRequest removeAttackersThatCannotAttackDefaultTarget(
            GameData gameData, DeclareAttackersRequest request, Set<Integer> additionalRequiredIndices) {
        Map<Integer, String> assignedTargets = request.attackTargets() == null ? Map.of() : request.attackTargets();
        if (request.attackerIndices().stream().allMatch(assignedTargets::containsKey)) {
            return request;
        }

        UUID attackingPlayerId = activeDecisionPlayerId(gameData);
        UUID defaultTarget = AiUtils.getOpponentId(gameData, attackingPlayerId);
        List<Integer> targetLegal = combatAttackService.getAttackableCreatureIndicesForTarget(
                gameData, attackingPlayerId, defaultTarget);
        if (targetLegal == null) {
            return request;
        }

        Set<Integer> requiredIndices = new HashSet<>(additionalRequiredIndices);
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration != null) {
            requiredIndices.addAll(declaration.mustAttackIndices());
        }

        List<CombatAttackTarget> availableTargets = declaration == null
                ? List.of()
                : declaration.availableTargets();
        List<Integer> filtered = new ArrayList<>();
        Map<Integer, String> redirectedTargets = new LinkedHashMap<>();
        for (int attackerIndex : request.attackerIndices()) {
            if (assignedTargets.containsKey(attackerIndex) || targetLegal.contains(attackerIndex)) {
                filtered.add(attackerIndex);
                continue;
            }

            if (!requiredIndices.contains(attackerIndex)) {
                continue;
            }

            UUID alternateTarget = findAlternateAttackTarget(
                    gameData, attackingPlayerId, defaultTarget, attackerIndex, availableTargets);
            if (alternateTarget != null) {
                filtered.add(attackerIndex);
                redirectedTargets.put(attackerIndex, alternateTarget.toString());
            }
        }

        if (filtered.equals(request.attackerIndices()) && redirectedTargets.isEmpty()) {
            return request;
        }
        Map<Integer, String> targets = new LinkedHashMap<>(assignedTargets);
        targets.keySet().retainAll(filtered);
        targets.putAll(redirectedTargets);
        return new DeclareAttackersRequest(filtered, targets.isEmpty() ? null : targets, request.bands());
    }

    /**
     * Points each required attacker at what its attack requirements name. The AI's declarations
     * attack the defending player by default, but a requirement such as Gideon Jura's "attack
     * Gideon Jura if able" is only obeyed by attacking that planeswalker, and CR 508.1d makes a
     * declaration obeying fewer requirements than possible illegal. Targets come from the engine's
     * own requirement-maximizing declaration, which only uses targets attackable without a cost.
     */
    private DeclareAttackersRequest assignRequiredAttackTargets(
            GameData gameData, DeclareAttackersRequest request) {
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (request.attackerIndices().isEmpty() || declaration == null
                || declaration.mustAttackIndices().stream().noneMatch(request.attackerIndices()::contains)) {
            return request;
        }

        UUID attackingPlayerId = activeDecisionPlayerId(gameData);
        List<Integer> attackableIndices =
                combatAttackService.getAttackableCreatureIndices(gameData, attackingPlayerId);
        if (attackableIndices == null || attackableIndices.isEmpty()) {
            return request;
        }
        Map<Integer, UUID> requiredTargets = combatAttackService.getRequiredAttackTargets(
                gameData, attackingPlayerId, attackableIndices);
        if (requiredTargets == null || requiredTargets.isEmpty()) {
            return request;
        }

        UUID defaultTarget = AiUtils.getOpponentId(gameData, attackingPlayerId);
        Map<Integer, String> attackTargets = request.attackTargets() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(request.attackTargets());
        boolean changed = false;
        for (int attackerIndex : request.attackerIndices()) {
            UUID requiredTarget = requiredTargets.get(attackerIndex);
            if (requiredTarget == null) {
                continue;
            }
            String assigned = attackTargets.get(attackerIndex);
            UUID currentTarget = assigned == null ? defaultTarget : UUID.fromString(assigned);
            if (!requiredTarget.equals(currentTarget)) {
                attackTargets.put(attackerIndex, requiredTarget.toString());
                changed = true;
            }
        }
        if (!changed) {
            return request;
        }
        return new DeclareAttackersRequest(request.attackerIndices(), attackTargets, request.bands());
    }

    private UUID findAlternateAttackTarget(GameData gameData, UUID attackingPlayerId,
                                            UUID defaultTarget, int attackerIndex,
                                            List<CombatAttackTarget> availableTargets) {
        for (CombatAttackTarget target : availableTargets) {
            if (target.id() == null || target.id().equals(defaultTarget)) {
                continue;
            }
            List<Integer> targetLegal = combatAttackService.getAttackableCreatureIndicesForTarget(
                    gameData, attackingPlayerId, target.id());
            if (targetLegal != null && targetLegal.contains(attackerIndex)) {
                return target.id();
            }
        }
        return null;
    }

    private List<Integer> removeUnmetAttackRestrictions(GameData gameData, List<Integer> attackerIndices) {
        if (attackerIndices.isEmpty()) {
            return attackerIndices;
        }

        UUID attackingPlayerId = activeDecisionPlayerId(gameData);
        List<Permanent> battlefield = gameData.playerBattlefields.get(attackingPlayerId);
        if (battlefield == null) {
            return attackerIndices;
        }

        Integer requiredLoneAttacker = findRequiredLoneAttacker(gameData, battlefield, attackerIndices);
        List<Integer> legalAttackers = requiredLoneAttacker != null
                ? new ArrayList<>(List.of(requiredLoneAttacker))
                : new ArrayList<>(attackerIndices);
        boolean changed;
        do {
            Set<Integer> invalid = new HashSet<>();
            for (int attackerIndex : legalAttackers) {
                if (attackerIndex < 0 || attackerIndex >= battlefield.size()
                        || hasUnmetAttackRestriction(gameData, battlefield, legalAttackers, attackerIndex)) {
                    invalid.add(attackerIndex);
                }
            }
            changed = legalAttackers.removeIf(invalid::contains);
        } while (changed);
        return legalAttackers;
    }

    private DeclareAttackersRequest removeUnmetAttackRestrictions(
            GameData gameData, DeclareAttackersRequest request) {
        List<Integer> legalAttackers = removeUnmetAttackRestrictions(gameData, request.attackerIndices());
        if (legalAttackers.equals(request.attackerIndices())) {
            return request;
        }
        return new DeclareAttackersRequest(legalAttackers, request.attackTargets(), request.bands());
    }

    /**
     * Applies battlefield-wide limits on the number of attackers before an AI declaration is
     * submitted. If the limit forces a choice, keep required attackers from the active combat
     * prompt ahead of optional attackers.
     */
    private List<Integer> capAttackersToCombatMaximum(GameData gameData, List<Integer> attackerIndices) {
        UUID defaultTarget = AiUtils.getOpponentId(gameData, activeDecisionPlayerId(gameData));
        return capAttackersToCombatMaximum(gameData, attackerIndices, Map.of(), defaultTarget);
    }

    private List<Integer> capAttackersToCombatMaximum(GameData gameData, List<Integer> attackerIndices,
                                                       Map<Integer, UUID> attackTargets, UUID defaultTarget) {
        if (attackerIndices.isEmpty()) {
            return attackerIndices;
        }

        Set<Integer> requested = new HashSet<>(attackerIndices);
        LinkedHashSet<Integer> ordered = new LinkedHashSet<>();
        PendingInteraction.AttackerDeclaration declaration =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (declaration != null) {
            for (int requiredIndex : declaration.mustAttackIndices()) {
                if (requested.contains(requiredIndex)) {
                    ordered.add(requiredIndex);
                }
            }
        }
        ordered.addAll(attackerIndices);

        List<Integer> capped = new ArrayList<>(attackerIndices.size());
        for (int attackerIndex : ordered) {
            List<Integer> candidate = new ArrayList<>(capped);
            candidate.add(attackerIndex);
            Map<Integer, UUID> candidateTargets = new HashMap<>();
            for (int index : candidate) {
                candidateTargets.put(index, attackTargets.getOrDefault(index, defaultTarget));
            }
            if (CombatHelper.checkMaximumAttackers(gameData, candidate, candidateTargets,
                    gameQueryService).isEmpty()) {
                capped.add(attackerIndex);
            }
        }
        return capped;
    }

    private DeclareAttackersRequest capAttackersToCombatMaximum(
            GameData gameData, DeclareAttackersRequest request) {
        UUID defaultTarget = AiUtils.getOpponentId(gameData, activeDecisionPlayerId(gameData));
        Map<Integer, UUID> attackTargets = new HashMap<>();
        if (request.attackTargets() != null) {
            request.attackTargets().forEach((index, targetId) ->
                    attackTargets.put(index, UUID.fromString(targetId)));
        }
        List<Integer> capped = capAttackersToCombatMaximum(
                gameData, request.attackerIndices(), attackTargets, defaultTarget);
        if (capped.equals(request.attackerIndices())) {
            return request;
        }
        return new DeclareAttackersRequest(capped, request.attackTargets(), request.bands());
    }

    private boolean hasUnmetAttackRestriction(GameData gameData, List<Permanent> battlefield,
                                              List<Integer> attackerIndices, int attackerIndex) {
        Permanent attacker = battlefield.get(attackerIndex);
        if (attackerIndices.size() > 1 && combatAttackService.canOnlyAttackAlone(gameData, attacker)) {
            return true;
        }
        return combatAttackService.hasUnmetCompanionRestriction(gameData, attacker, true,
                attackerIndices.stream().map(battlefield::get).toList());
    }

    /** Returns the rejection reason, or null when the declaration was accepted or the game is over. */
    private String attemptAttackerDeclaration(DeclareAttackersRequest request) {
        GameData gameData = gameRegistry.getActive(gameId);
        if (gameData == null || gameData.status == GameStatus.FINISHED) {
            return null;
        }
        try {
            return gameActions.handleDeclareAttackers(request);
        } catch (Exception e) {
            log.warn("AI: Attacker declaration threw in game {}: {}", gameId, e.getMessage(), e);
            return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
    }

    /**
     * Sends a blocker declaration with automatic fallback to a legal declaration if the original
     * declaration fails server-side validation. Blocks the defending player can't pay the
     * additional cost for are dropped, and their mana floated, before sending.
     */
    protected void sendBlockerDeclaration(DeclareBlockersRequest request) {
        GameData gameData = gameRegistry.getActive(gameId);
        DeclareBlockersRequest requirementLegal = gameData == null
                ? request
                : new DeclareBlockersRequest(enforceBlockRequirements(gameData, request.blockerAssignments()));
        if (gameData != null) {
            requirementLegal = new DeclareBlockersRequest(
                    capBlockersToLegalMaximum(gameData, requirementLegal.blockerAssignments()));
            requirementLegal = new DeclareBlockersRequest(
                    normalizeBlockerAssignments(gameData, requirementLegal.blockerAssignments()));
            requirementLegal = new DeclareBlockersRequest(
                    fitBlockersToNonManaCosts(gameData, requirementLegal.blockerAssignments()));
            requirementLegal = new DeclareBlockersRequest(
                    normalizeBlockerAssignments(gameData, requirementLegal.blockerAssignments()));
        }
        DeclareBlockersRequest affordable = gameData == null
                ? requirementLegal
                : new DeclareBlockersRequest(prepareBlockersForTax(gameData, requirementLegal.blockerAssignments()));
        if (gameData != null) {
            affordable = new DeclareBlockersRequest(
                    fitBlockersToNonManaCosts(gameData, affordable.blockerAssignments()));
            affordable = new DeclareBlockersRequest(
                    normalizeBlockerAssignments(gameData, affordable.blockerAssignments()));
        }

        String rejection;
        try {
            rejection = gameActions.handleDeclareBlockers(affordable);
        } catch (Exception e) {
            log.warn("AI: Blocker declaration threw in game {}: {}. Falling back to a legal declaration.",
                    gameId, e.getMessage(), e);
            sendBlockerFallback();
            return;
        }

        // The engine validates the whole declaration and rejects it as a unit, so a rejection
        // leaves the game still awaiting blockers — fall back to a repaired declaration, also
        // for a refused empty one (a requirement enforceBlockRequirements doesn't model).
        if (rejection != null) {
            log.warn("AI: Blocker declaration rejected in game {}: {}; falling back to a legal declaration.",
                    gameId, rejection);
            sendBlockerFallback();
        }
    }

    private void sendBlockerFallback() {
        GameData gameData = gameRegistry.getActive(gameId);
        List<BlockerAssignment> fallbackAssignments = gameData == null
                ? List.of()
                : enforceBlockRequirements(gameData, List.of());
        if (gameData != null) {
            fallbackAssignments = capBlockersToLegalMaximum(gameData, fallbackAssignments);
            fallbackAssignments = fitBlockersToNonManaCosts(gameData, fallbackAssignments);
            fallbackAssignments = normalizeBlockerAssignments(gameData, fallbackAssignments);
            fallbackAssignments = prepareBlockersForTax(gameData, fallbackAssignments);
            fallbackAssignments = fitBlockersToNonManaCosts(gameData, fallbackAssignments);
            fallbackAssignments = normalizeBlockerAssignments(gameData, fallbackAssignments);
            fallbackAssignments = gameActions.requirementObeyingBlockers(fallbackAssignments);
        }
        try {
            String rejection = gameActions.handleDeclareBlockers(new DeclareBlockersRequest(fallbackAssignments));
            if (rejection != null) {
                log.error("AI: Fallback blocker declaration rejected in game {}: {}", gameId, rejection);
            }
        } catch (Exception e) {
            log.error("AI: Fallback blocker declaration also failed in game {}", gameId, e);
        }
    }

    private List<BlockerAssignment> capBlockersToLegalMaximum(
            GameData gameData, List<BlockerAssignment> assignments) {
        if (assignments.isEmpty() || gameData.activePlayerId == null) {
            return assignments;
        }
        UUID defenderId = gameQueryService.getOpponentId(gameData, gameData.activePlayerId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
        if (defenderBattlefield == null || attackerBattlefield == null
                || !indicesInRange(assignments, defenderBattlefield, attackerBattlefield)) {
            return assignments;
        }

        Map<Integer, List<BlockerAssignment>> assignmentsByAttacker = assignments.stream()
                .collect(Collectors.groupingBy(BlockerAssignment::attackerIndex,
                        LinkedHashMap::new, Collectors.toList()));
        Set<BlockerAssignment> kept = new LinkedHashSet<>();
        for (Map.Entry<Integer, List<BlockerAssignment>> entry : assignmentsByAttacker.entrySet()) {
            int attackerIdx = entry.getKey();
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            int maximumBlockers = maximumLegalBlockersForAttacker(gameData, attacker);
            List<BlockerAssignment> group = entry.getValue();
            if (group.size() <= maximumBlockers) {
                kept.addAll(group);
                continue;
            }

            List<BlockerAssignment> lureBlocks = group.stream()
                    .filter(assignment -> gameQueryService.isRequiredToBlockByLure(
                            gameData, attacker, defenderBattlefield.get(assignment.blockerIndex())))
                    .toList();
            lureBlocks.stream().limit(maximumBlockers).forEach(kept::add);
            if (kept.stream().filter(group::contains).count() < maximumBlockers) {
                group.stream()
                        .filter(assignment -> !kept.contains(assignment))
                        .limit(maximumBlockers - kept.stream().filter(group::contains).count())
                        .forEach(kept::add);
            }
        }
        return capDistinctBlockers(gameData, defenderId, attackerBattlefield,
                assignments.stream().filter(kept::contains).toList());
    }

    /**
     * Trims a declaration to the number of different creatures the defending player may block with this
     * combat (Mirri, Weatherlight Duelist; Dueling Grounds), counted across all attackers. The attackers
     * with the most power keep their blockers first, and one whose minimum no longer fits is left unblocked.
     *
     * <p>Which creatures may still block decides which requirements can be obeyed (CR 509.1c), so the engine
     * replaces the trimmed blocks when others would obey more of them.
     */
    private List<BlockerAssignment> capDistinctBlockers(
            GameData gameData, UUID defenderId, List<Permanent> attackerBattlefield,
            List<BlockerAssignment> assignments) {
        int maximumBlockers = CombatHelper.getMaximumBlockers(gameQueryService, gameData, defenderId);
        if (assignments.stream().map(BlockerAssignment::blockerIndex).distinct().count() <= maximumBlockers) {
            return assignments;
        }

        List<List<BlockerAssignment>> ranked = new ArrayList<>(assignments.stream()
                .collect(Collectors.groupingBy(BlockerAssignment::attackerIndex,
                        LinkedHashMap::new, Collectors.toList())).values());
        ranked.sort(Comparator.comparingInt(group -> -gameQueryService.getEffectivePower(
                gameData, attackerBattlefield.get(group.getFirst().attackerIndex()))));

        Set<Integer> blockers = new HashSet<>();
        Set<BlockerAssignment> kept = new HashSet<>();
        for (List<BlockerAssignment> group : ranked) {
            Set<Integer> blockersWithGroup = new HashSet<>(blockers);
            List<BlockerAssignment> fitted = new ArrayList<>();
            for (BlockerAssignment assignment : group) {
                if (blockersWithGroup.contains(assignment.blockerIndex())
                        || blockersWithGroup.size() < maximumBlockers) {
                    blockersWithGroup.add(assignment.blockerIndex());
                    fitted.add(assignment);
                }
            }
            if (fitted.size() >= AiUtils.minimumBlockersRequiredToBlock(gameData, gameQueryService,
                    attackerBattlefield.get(group.getFirst().attackerIndex()))) {
                blockers = blockersWithGroup;
                kept.addAll(fitted);
            }
        }
        List<BlockerAssignment> capped = assignments.stream().filter(kept::contains).toList();
        return gameActions.requirementObeyingBlockers(normalizeBlockerAssignments(gameData, capped));
    }

    /**
     * Keeps an ordered subset of blocker groups whose declaration-wide creature-tap costs can be
     * paid. Every assignment for one blocker is considered together because a creature that can
     * block multiple attackers pays its combat cost only once.
     */
    private List<BlockerAssignment> fitBlockersToNonManaCosts(
            GameData gameData, List<BlockerAssignment> assignments) {
        if (assignments.isEmpty() || gameData.activePlayerId == null) {
            return assignments;
        }
        PendingInteraction.BlockerDeclaration pending =
                gameData.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class);
        UUID defenderId = pending == null
                ? gameQueryService.getOpponentId(gameData, gameData.activePlayerId)
                : pending.defenderId();
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        if (defenderBattlefield == null || assignments.stream().anyMatch(assignment ->
                !isIndexInRange(assignment.blockerIndex(), defenderBattlefield))) {
            return assignments;
        }

        LinkedHashSet<Integer> blockerIndices = assignments.stream()
                .map(BlockerAssignment::blockerIndex)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        boolean hasTapCost = blockerIndices.stream()
                .map(defenderBattlefield::get)
                .flatMap(blocker -> blocker.getCard().getStaticEffects().stream())
                .anyMatch(effect -> effect instanceof CantAttackOrBlockUnlessPaysEffect unlessPays
                        && unlessPays.nonManaCostOf(false));
        if (!hasTapCost) {
            return assignments;
        }

        List<BlockerAssignment> fitted = new ArrayList<>();
        for (int blockerIndex : blockerIndices) {
            List<BlockerAssignment> candidate = new ArrayList<>(fitted);
            assignments.stream()
                    .filter(assignment -> assignment.blockerIndex() == blockerIndex)
                    .forEach(candidate::add);
            List<Permanent> candidateBlockers = candidate.stream()
                    .map(BlockerAssignment::blockerIndex)
                    .distinct()
                    .map(defenderBattlefield::get)
                    .toList();
            if (blockLegalityService.canPayNonManaBlockCosts(gameData, defenderId, candidateBlockers)) {
                fitted = candidate;
            }
        }
        return fitted;
    }

    private int maximumLegalBlockersForAttacker(GameData gameData, Permanent attacker) {
        return Math.min(gameQueryService.getMaxBlockersAllowed(gameData, attacker),
                CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                        gameQueryService.getOpponentId(gameData, gameData.activePlayerId)));
    }

    /**
     * Removes blockers whose own "also blocks" restriction became unsatisfied after another
     * blocker was removed by a later legality or affordability pass. Repeats the dependent
     * cleanup because removing one blocker can invalidate another block or its minimum size.
     */
    private List<BlockerAssignment> normalizeBlockerAssignments(
            GameData gameData, List<BlockerAssignment> assignments) {
        if (assignments.isEmpty() || gameData.activePlayerId == null) {
            return assignments;
        }
        UUID defenderId = gameQueryService.getOpponentId(gameData, gameData.activePlayerId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
        if (defenderBattlefield == null || attackerBattlefield == null
                || !indicesInRange(assignments, defenderBattlefield, attackerBattlefield)) {
            return assignments;
        }

        List<BlockerAssignment> normalized = new ArrayList<>(assignments);
        boolean changed;
        do {
            List<BlockerAssignment> previous = new ArrayList<>(normalized);
            Set<Integer> selectedBlockers = normalized.stream()
                    .map(BlockerAssignment::blockerIndex)
                    .collect(Collectors.toSet());
            Set<Integer> invalidRestrictedBlockers = selectedBlockers.stream()
                    .filter(blockerIdx -> hasUnmetBlockPartnerRequirement(
                            gameData, defenderBattlefield, selectedBlockers, blockerIdx))
                    .collect(Collectors.toSet());
            normalized.removeIf(assignment -> invalidRestrictedBlockers.contains(assignment.blockerIndex()));
            normalized = new ArrayList<>(dropBlocksLeftUnderfilled(
                    gameData, defenderBattlefield, attackerBattlefield, normalized));
            normalized = new ArrayList<>(dropIncompleteAllDefendingCreatureBlocks(
                    gameData, defenderBattlefield, attackerBattlefield, normalized));
            changed = !normalized.equals(previous);
        } while (changed);
        return normalized;
    }

    private boolean hasUnmetBlockPartnerRequirement(
            GameData gameData, List<Permanent> battlefield, Set<Integer> selectedBlockers, int blockerIdx) {
        Permanent blocker = battlefield.get(blockerIdx);
        return combatAttackService.hasUnmetCompanionRestriction(gameData, blocker, false,
                selectedBlockers.stream().map(battlefield::get).toList());
    }

    /**
     * Repairs a declaration that omitted a blocker-side requirement. The combat strategies choose
     * among profitable blocks, but a declaration must also obey requirements attached to the
     * defending creature itself, such as a one-shot "blocks if able" effect or a targeted
     * "must block that creature" effect.
     *
     * <p>The repair is deliberately done at the shared send boundary so every AI strategy,
     * including random and simulation-backed strategies, gets the same legality safeguard. A
     * required blocker is assigned only to a pair the engine's block-legality service accepts,
     * and menace/minimum-blocker requirements are completed before the repaired declaration is
     * returned.
     */
    private List<BlockerAssignment> enforceBlockRequirements(
            GameData gameData, List<BlockerAssignment> assignments) {
        PendingInteraction.BlockerDeclaration pending =
                gameData.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class);
        if (pending == null || gameData.activePlayerId == null) {
            return assignments;
        }

        UUID defenderId = pending.defenderId();
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
        if (defenderBattlefield == null || attackerBattlefield == null) {
            return assignments;
        }

        List<Integer> attackerIndices = pending.attackerIndices().isEmpty()
                ? attackingCreatureIndices(attackerBattlefield)
                : pending.attackerIndices();
        List<Integer> blockerIndices = pending.blockerIndices().isEmpty()
                ? availableBlockerIndices(gameData, defenderBattlefield)
                : pending.blockerIndices();
        if (attackerIndices.isEmpty() || blockerIndices.isEmpty()) {
            return assignments;
        }

        List<BlockerAssignment> repaired = new ArrayList<>(assignments);
        for (int blockerIdx : blockerIndices) {
            if (!isIndexInRange(blockerIdx, defenderBattlefield)) {
                continue;
            }
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            List<Integer> targetedRequirements = requiredAttackerIndices(
                    pending, blockerIdx, blocker, attackerIndices, attackerBattlefield, gameData, defenderBattlefield);
            if (!targetedRequirements.isEmpty()
                    && !hasAssignmentToAny(repaired, blockerIdx, targetedRequirements)) {
                addRequiredBlock(gameData, repaired, blockerIdx, targetedRequirements,
                        blockerIndices, defenderBattlefield, attackerBattlefield);
            }

            if (gameQueryService.mustBlockRequirementCount(gameData, blocker) > 0
                    && !hasAssignmentForBlocker(repaired, blockerIdx)) {
                List<Integer> legalAttackers = attackerIndices.stream()
                        .filter(attackerIdx -> isIndexInRange(attackerIdx, attackerBattlefield))
                        .filter(attackerIdx -> canBlockPair(gameData, blocker,
                                attackerBattlefield.get(attackerIdx), defenderBattlefield))
                        .toList();
                addRequiredBlock(gameData, repaired, blockerIdx, legalAttackers,
                        blockerIndices, defenderBattlefield, attackerBattlefield);
            }
        }
        enforceLureRequirements(gameData, repaired, attackerIndices, blockerIndices,
                defenderBattlefield, attackerBattlefield);
        return repaired;
    }

    private void enforceLureRequirements(
            GameData gameData,
            List<BlockerAssignment> assignments,
            List<Integer> attackerIndices,
            List<Integer> blockerIndices,
            List<Permanent> defenderBattlefield,
            List<Permanent> attackerBattlefield) {
        for (int attackerIdx : attackerIndices) {
            if (!isIndexInRange(attackerIdx, attackerBattlefield)
                    || !attackerBattlefield.get(attackerIdx).isAttacking()) {
                continue;
            }
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            List<Integer> lureBlockers = blockerIndices.stream()
                    .filter(blockerIdx -> isIndexInRange(blockerIdx, defenderBattlefield))
                    .filter(blockerIdx -> canBlockPair(gameData, defenderBattlefield.get(blockerIdx), attacker,
                            defenderBattlefield))
                    .filter(blockerIdx -> gameQueryService.isRequiredToBlockByLure(
                            gameData, attacker, defenderBattlefield.get(blockerIdx)))
                    .toList();
            int target = Math.min(lureBlockers.size(),
                    maximumLegalBlockersForAttacker(gameData, attacker));
            while (countLureBlocks(assignments, attackerIdx, lureBlockers) < target) {
                int blockerIdx = lureBlockers.stream()
                        .filter(candidate -> !hasAssignmentForBlocker(assignments, candidate))
                        .findFirst()
                        .orElse(-1);
                if (blockerIdx < 0) {
                    blockerIdx = lureBlockers.stream()
                            .filter(candidate -> !hasAssignmentToAny(
                                    assignments, candidate, List.of(attackerIdx)))
                            .findFirst()
                            .orElse(-1);
                }
                if (blockerIdx < 0) {
                    return;
                }
                int previousCount = countLureBlocks(assignments, attackerIdx, lureBlockers);
                addRequiredBlock(gameData, assignments, blockerIdx, List.of(attackerIdx), blockerIndices,
                        defenderBattlefield, attackerBattlefield);
                if (countLureBlocks(assignments, attackerIdx, lureBlockers) == previousCount) {
                    return;
                }
            }
        }
    }

    private int countLureBlocks(
            List<BlockerAssignment> assignments, int attackerIdx, List<Integer> lureBlockers) {
        return (int) assignments.stream()
                .filter(assignment -> assignment.attackerIndex() == attackerIdx
                        && lureBlockers.contains(assignment.blockerIndex()))
                .count();
    }

    private List<Integer> defendingCreatureIndices(GameData gameData, List<Permanent> defenderBattlefield) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < defenderBattlefield.size(); i++) {
            if (gameQueryService.isCreature(gameData, defenderBattlefield.get(i))) {
                indices.add(i);
            }
        }
        return indices;
    }

    private boolean canAllDefendingCreaturesBlock(
            GameData gameData, BlockLegalityContext blockContext, List<Permanent> defenderBattlefield,
            Permanent attacker, List<Integer> defenderIndices) {
        if (defenderIndices.isEmpty()
                || !blockLegalityService.canBeBlockedByAllDefendingCreatures(blockContext, attacker)) {
            return false;
        }
        int maximumBlockers = Math.min(
                gameQueryService.getMaxBlockersAllowed(gameData, attacker),
                CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                        gameQueryService.getOpponentId(gameData, gameData.activePlayerId)));
        if (defenderIndices.size() > maximumBlockers
                || defenderIndices.size() < AiUtils.minimumBlockersRequiredToBlock(
                        gameData, gameQueryService, attacker)) {
            return false;
        }
        return defenderIndices.stream().allMatch(blockerIdx -> {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            return blockLegalityService.canBlock(blockContext, blocker)
                    && blockLegalityService.canBlockAttacker(blockContext, blocker, attacker);
        });
    }

    private List<Integer> attackingCreatureIndices(List<Permanent> battlefield) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (battlefield.get(i).isAttacking()) {
                indices.add(i);
            }
        }
        return indices;
    }

    private List<Integer> availableBlockerIndices(GameData gameData, List<Permanent> battlefield) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (blockLegalityService.canBlock(gameData, battlefield.get(i))) {
                indices.add(i);
            }
        }
        return indices;
    }

    private List<Integer> requiredAttackerIndices(
            PendingInteraction.BlockerDeclaration pending,
            int blockerIdx,
            Permanent blocker,
            List<Integer> attackerIndices,
            List<Permanent> attackerBattlefield,
            GameData gameData,
            List<Permanent> defenderBattlefield) {
        Set<Integer> required = new LinkedHashSet<>();
        List<Integer> promptedRequirements = pending.mustBlockRequirements().getOrDefault(
                blockerIdx, List.of());
        required.addAll(promptedRequirements);
            for (UUID mustBlockId : gameData.requiredBlockSourceIds(blocker.getId())) {
            for (int attackerIdx : attackerIndices) {
                if (isIndexInRange(attackerIdx, attackerBattlefield)
                        && attackerBattlefield.get(attackerIdx).getId().equals(mustBlockId)
                        && canBlockPair(gameData, blocker, attackerBattlefield.get(attackerIdx), defenderBattlefield)) {
                    required.add(attackerIdx);
                }
            }
        }
        return required.stream()
                .filter(attackerIndices::contains)
                .filter(attackerIdx -> isIndexInRange(attackerIdx, attackerBattlefield))
                .filter(attackerIdx -> canBlockPair(
                        gameData, blocker, attackerBattlefield.get(attackerIdx), defenderBattlefield))
                .toList();
    }

    private void addRequiredBlock(
            GameData gameData,
            List<BlockerAssignment> assignments,
            int blockerIdx,
            List<Integer> candidateAttackerIndices,
            List<Integer> blockerIndices,
            List<Permanent> defenderBattlefield,
            List<Permanent> attackerBattlefield) {
        if (candidateAttackerIndices.isEmpty()) {
            return;
        }

        List<BlockerAssignment> original = new ArrayList<>(assignments);
        assignments.removeIf(assignment -> assignment.blockerIndex() == blockerIdx);
        for (int attackerIdx : candidateAttackerIndices) {
            if (!isIndexInRange(attackerIdx, attackerBattlefield)) {
                continue;
            }
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            if (!canBlockPair(gameData, blocker, attacker, defenderBattlefield)
                    || !hasBlockCapacity(gameData, assignments, attackerIdx, blockerIdx, attacker)) {
                continue;
            }

            assignments.add(new BlockerAssignment(blockerIdx, attackerIdx));
            if (completeMinimumBlockers(gameData, assignments, blockerIndices,
                    attackerIdx, defenderBattlefield, attackerBattlefield)) {
                return;
            }
            assignments.clear();
            assignments.addAll(original);
        }
        assignments.clear();
        assignments.addAll(original);
    }

    private boolean completeMinimumBlockers(
            GameData gameData,
            List<BlockerAssignment> assignments,
            List<Integer> blockerIndices,
            int attackerIdx,
            List<Permanent> defenderBattlefield,
            List<Permanent> attackerBattlefield) {
        Permanent attacker = attackerBattlefield.get(attackerIdx);
        int minimum = AiUtils.minimumBlockersRequiredToBlock(gameData, gameQueryService, attacker);
        while (countBlocksForAttacker(assignments, attackerIdx) < minimum) {
            int additionalBlockerIdx = blockerIndices.stream()
                    .filter(candidate -> isIndexInRange(candidate, defenderBattlefield))
                    .filter(candidate -> !hasAssignmentForBlocker(assignments, candidate))
                    .filter(candidate -> blockLegalityService.canBlock(gameData, defenderBattlefield.get(candidate)))
                    .filter(candidate -> canBlockPair(gameData, defenderBattlefield.get(candidate), attacker,
                            defenderBattlefield))
                    .filter(candidate -> hasBlockCapacity(gameData, assignments, attackerIdx, candidate, attacker))
                    .findFirst()
                    .orElse(-1);
            if (additionalBlockerIdx < 0) {
                return false;
            }
            assignments.add(new BlockerAssignment(additionalBlockerIdx, attackerIdx));
        }
        return true;
    }

    private boolean hasBlockCapacity(GameData gameData, List<BlockerAssignment> assignments,
                                     int attackerIdx, int blockerIdx, Permanent attacker) {
        int maxBlockers = gameQueryService.getMaxBlockersAllowed(gameData, attacker);
        if (maxBlockers <= 0) {
            return false;
        }
        long current = assignments.stream()
                .filter(assignment -> assignment.attackerIndex() == attackerIdx
                        && assignment.blockerIndex() != blockerIdx)
                .count();
        return current < maxBlockers;
    }

    private boolean canBlockPair(GameData gameData, Permanent blocker, Permanent attacker,
                                 List<Permanent> defenderBattlefield) {
        return blockLegalityService.canBlock(gameData, blocker)
                && blockLegalityService.canBlockAttacker(gameData, blocker, attacker, defenderBattlefield);
    }

    private boolean hasAssignmentForBlocker(List<BlockerAssignment> assignments, int blockerIdx) {
        return assignments.stream().anyMatch(assignment -> assignment.blockerIndex() == blockerIdx);
    }

    private boolean hasAssignmentToAny(List<BlockerAssignment> assignments, int blockerIdx,
                                       List<Integer> attackerIndices) {
        return assignments.stream().anyMatch(assignment -> assignment.blockerIndex() == blockerIdx
                && attackerIndices.contains(assignment.attackerIndex()));
    }

    private int countBlocksForAttacker(List<BlockerAssignment> assignments, int attackerIdx) {
        return (int) assignments.stream()
                .filter(assignment -> assignment.attackerIndex() == attackerIdx)
                .count();
    }

    private boolean isIndexInRange(int index, List<?> values) {
        return index >= 0 && index < values.size();
    }

    /**
     * Whether this AI could cast {@code card} from its hand now with {@code virtualPool} paying: legal and paid for as
     * the engine judges it ({@link CastCostChoice#beforeChoices}), and worth casting ({@link #meetsCastPolicy}).
     */
    protected boolean isSpellCastable(GameData gameData, Card card, ManaPool virtualPool) {
        return castCosts.beforeChoices(gameData, handCandidate(card), virtualPool, 0).isPresent()
                && meetsCastPolicy(gameData, card);
    }

    /**
     * {@link #isSpellCastable(GameData, Card, ManaPool)} for a hand card, while the AI holds priority, with the
     * engine's own legality taken from {@code legalCastIds} ({@link #legalHandCastIds} for the same pool) instead of
     * asking it card by card. Only an X spell (worth casting at X of at least 1) still asks for the higher price.
     */
    protected boolean isSpellCastable(GameData gameData, Card card, ManaPool virtualPool, Set<UUID> legalCastIds) {
        if (!legalCastIds.contains(card.getId())) {
            return false;
        }
        CastCandidate candidate = handCandidate(card);
        return (gameData.manaCostOf(card).hasX() ? castCosts.beforeChoices(gameData, candidate, virtualPool, 0)
                : castCosts.ofPlayable(gameData, candidate, virtualPool, 0)).isPresent()
                && meetsCastPolicy(gameData, card);
    }

    /**
     * {@link #isSpellCastable(GameData, Card, ManaPool)} with {@code hypotheticalPool}, which holds mana of sources
     * that aren't on the battlefield yet, so which permanents pay isn't judged.
     */
    protected boolean isSpellCastableWithHypotheticalPool(GameData gameData, Card card, ManaPool hypotheticalPool) {
        return hypotheticalCastCosts.beforeChoices(gameData, handCandidate(card), hypotheticalPool, 0).isPresent()
                && meetsCastPolicy(gameData, card);
    }

    private CastCandidate handCandidate(Card card) {
        return new CastCandidate(aiPlayer.getId(), card, Zone.HAND);
    }

    /**
     * The AI's checks on a cast the engine allows: not one given up in this step, an X of at least 1 whatever it costs,
     * and for a modal spell a mode it would choose.
     */
    private boolean meetsCastPolicy(GameData gameData, Card card) {
        if (wasGivenUp(gameData, card)) {
            return false;
        }
        if (findChooseOneEffect(card) != null) {
            return hasValidModalMode(gameData, card);
        }
        return !gameData.manaCostOf(card).hasX() || castingCostService.greatestX(gameData, aiPlayer.getId(), card,
                Zone.HAND, CastRequest.builder().build(), null).orElse(0) > 0;
    }

    /** The mana a cast of {@code card} from hand takes for what is spent beside it: its mana value with its cost changes. */
    protected int handCastMana(GameData gameData, Card card) {
        return Math.max(0, gameData.manaValueOf(card)
                + castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card));
    }

    /**
     * What an AI decided before it begins a cast from a hand or its command zone: the card and how it is cast, its
     * targets, X (or the mode selection of a modal spell, whose own X is {@code modalXValue}), divided damage and the
     * alternative cost it pays instead of the mana cost ({@code null} for none). The objects its costs take are chosen
     * as the cast asks for them. Built by {@link #buildSpellCastingPlan} / {@link #buildCommanderCastingPlan}; made by
     * {@link #executeSpellCast}.
     */
    protected record SpellCastingPlan(CastOption option, Card card, UUID targetId, List<UUID> multiTargetIds,
                                      Integer xValue, Integer modalXValue, Map<UUID, Integer> damageAssignments,
                                      String alternativeCostId) {

        /**
         * A modal double-faced card's face is planned as a mode ({@link CastAnnouncer#selectsFace}), but the engine
         * asks no mode for it, so the cast names the back face when that mode was picked (CR 712.8b).
         */
        protected SpellCastingPlan {
            if (CastAnnouncer.selectsFace(card) && xValue != null && xValue == 1) {
                option = new CastOption(option.zone(), option.zoneOwnerId(), option.cardId(), option.index(),
                        CastOption.Face.BACK, option.route(), option.landPlay());
            }
        }
    }

    /**
     * The plan of a cast with these choices, naming the cost it pays, or {@code null} when the AI's mana sources can't
     * pay for it with them or it isn't willing to pay what could ({@link CastCostChoice#ofAnnounced}).
     */
    protected SpellCastingPlan payablePlan(GameData gameData, CastOption option, Card card, UUID targetId,
                                           List<UUID> targetIds, Integer xValue, Integer modalXValue,
                                           Map<UUID, Integer> damageAssignments) {
        return castCosts.ofAnnounced(gameData,
                        new CastCandidate(aiPlayer.getId(), card, option.zone(), option.zoneOwnerId()),
                        announced(xValue, modalXValue, targetId, targetIds, damageAssignments),
                        manaManager.buildVirtualManaPoolForCast(gameData, aiPlayer.getId()))
                .map(cost -> new SpellCastingPlan(option, card, targetId, targetIds, xValue, modalXValue,
                        damageAssignments, cost.alternativeCostId())).orElse(null);
    }

    private static CastRequest announced(Integer xValue, Integer modalXValue, UUID targetId, List<UUID> targetIds,
                                         Map<UUID, Integer> damageAssignments) {
        return CastRequest.builder().xValue(xValue).modalXValue(modalXValue).targetId(targetId).targetIds(targetIds)
                .damageAssignments(damageAssignments).build();
    }

    /** The greatest X this AI's mana sources pay for in a cast of {@code card} at these targets; 0 for none. */
    protected int greatestX(GameData gameData, Card card, Zone zone, UUID targetId, List<UUID> targetIds) {
        return Math.max(0, castCosts.greatestX(gameData, new CastCandidate(aiPlayer.getId(), card, zone),
                announced(null, null, targetId, targetIds, null),
                manaManager.buildVirtualManaPoolForCast(gameData, aiPlayer.getId())).orElse(0));
    }

    /** {@link #buildSpellCastingPlan(GameData, UUID, int, UUID, boolean)} for a card in the AI's own hand. */
    protected SpellCastingPlan buildSpellCastingPlan(GameData gameData, int handIndex,
                                                     UUID initialTargetId, boolean checkSpellTarget) {
        return buildSpellCastingPlan(gameData, null, handIndex, initialTargetId, checkSpellTarget);
    }

    /**
     * Plans the cast of the card at {@code handIndex} of {@code handOwnerId}'s hand — another player's hand the AI
     * may cast from (Sen Triplets) — or of the AI's own hand when {@code handOwnerId} is null: the mode of a modal
     * spell, divided damage, targets, X and an alternative cost.
     *
     * @param initialTargetId  pre-selected target (e.g. from MCTS or forced targeting), may be null
     * @param checkSpellTarget whether a spell that targets a spell on the stack picks that target here
     * @return the plan, or null if any required step fails
     */
    protected SpellCastingPlan buildSpellCastingPlan(GameData gameData, UUID handOwnerId, int handIndex,
                                                     UUID initialTargetId, boolean checkSpellTarget) {
        List<Card> hand = gameData.playerHands.get(handOwnerId != null ? handOwnerId : aiPlayer.getId());
        if (hand == null || handIndex < 0 || handIndex >= hand.size()) return null;
        return planCast(gameData, hand.get(handIndex), handOption(hand.get(handIndex), handIndex,
                handOwnerId != null ? handOwnerId : aiPlayer.getId(), false), initialTargetId, checkSpellTarget);
    }

    /** The cast, or as a land the play, of {@code card} at {@code index} of {@code ownerId}'s hand. */
    protected static CastOption handOption(Card card, int index, UUID ownerId, boolean landPlay) {
        return new CastOption(Zone.HAND, ownerId, card.getId(), index, CastOption.Face.FRONT,
                CastOption.Route.ZONE_CAST, landPlay);
    }

    /**
     * Plans the cast of {@code commander} from the AI's command zone as {@link #buildSpellCastingPlan} plans a hand
     * cast.
     *
     * @return the plan, or null if any required step fails
     */
    protected SpellCastingPlan buildCommanderCastingPlan(GameData gameData, Card commander) {
        return planCast(gameData, commander, new CastOption(Zone.COMMAND, aiPlayer.getId(), commander.getId(),
                gameData.playerCommandZones.getOrDefault(aiPlayer.getId(), List.of()).indexOf(commander),
                CastOption.Face.FRONT, CastOption.Route.ZONE_CAST, false), null, false);
    }

    private SpellCastingPlan planCast(GameData gameData, Card card, CastOption option, UUID initialTargetId,
                                      boolean checkSpellTarget) {
        ModalCastPlan modalPlan = prepareModalSpellCast(gameData, card);
        if (modalPlan == null && findChooseOneEffect(card) != null) {
            return null;
        }

        Map<UUID, Integer> damageAssignments = modalPlan != null ? modalPlan.damageAssignments() : null;
        if (modalPlan == null && EffectResolution.needsDamageDistribution(card)) {
            damageAssignments = targetSelector.buildDamageAssignments(gameData, card, aiPlayer.getId());
            if (damageAssignments == null) return null;
        }

        UUID targetId = modalPlan != null ? modalPlan.targetId() : initialTargetId;
        List<UUID> multiTargetIds = modalPlan != null ? modalPlan.targetIds() : null;
        boolean isMultiTarget = targetSelector.needsMultiTargetSelection(card);
        if (modalPlan == null && EffectResolution.needsDamageDistribution(card)) {
            AiTargetSelector.SpellTargetSelection selection = targetSelector.chooseTargetsAfterDistribution(
                    gameData, card, aiPlayer.getId(), damageAssignments);
            if (selection == null) return null;
            targetId = selection.targetId();
            multiTargetIds = selection.targetIds();
        } else if (modalPlan == null && targetSelector.hasUngroupedGraveyardTarget(card)) {
            AiTargetSelector.SpellTargetSelection selection = targetSelector.chooseUngroupedGraveyardTarget(
                    gameData, card, aiPlayer.getId());
            if (selection == null) return null;
            targetId = selection.targetId();
            multiTargetIds = selection.targetIds();
        } else if (isMultiTarget && modalPlan == null) {
            multiTargetIds = targetSelector.chooseMultiTargets(gameData, card, aiPlayer.getId());
            if (multiTargetIds == null) return null;
            targetId = null;
        } else if (targetId == null && checkSpellTarget && modalPlan == null
                && EffectResolution.needsSpellTarget(card)) {
            targetId = targetSelector.chooseSpellTarget(gameData, card, aiPlayer.getId());
            if (targetId == null) return null;
        } else if (targetId == null && modalPlan == null
                && !EffectResolution.needsDamageDistribution(card)
                && (EffectResolution.needsTarget(card) || card.isAura())
                && !targetSelector.needsXScaledTargetSelection(gameData, card)
                && !hasPermanentManaValueXTarget(card)) {
            targetId = targetSelector.chooseTarget(gameData, card, aiPlayer.getId());
            if (targetId == null) return null;
        }
        if (modalPlan == null && !targetSelector.hasWorthwhileEtbTargets(gameData, card, aiPlayer.getId())) {
            return null;
        }

        Integer xValue = modalPlan != null ? modalPlan.modeIndex() : null;
        if (gameData.manaCostOf(card).hasX() && xValue == null) {
            int maxX = greatestX(gameData, card, option.zone(), targetId, multiTargetIds);
            if (maxX <= 0) return null;
            if (hasPermanentManaValueXTarget(card)) {
                // X is constrained by the target permanent's mana value, not by what the spell does to it: the target
                // and X are chosen together.
                List<Permanent> validTargets =
                        targetSelector.findValidPermanentTargetsForManaValueX(
                                gameData, card, aiPlayer.getId(), maxX);
                if (validTargets.isEmpty()) return null;
                Permanent chosen = validTargets.stream()
                        .max(Comparator.comparingInt(p -> gameQueryService.getPermanentManaValue(gameData, p)))
                        .orElse(validTargets.getFirst());
                targetId = chosen.getId();
                xValue = Math.max(1, AiUtils.xForTargetManaValue(card,
                        gameQueryService.getPermanentManaValue(gameData, chosen)));
            } else {
                int smartX = fitXToCastingRestrictions(gameData, card,
                        manaManager.calculateSmartX(gameData, card, targetId, maxX));
                if (smartX <= 0 || !targetSelector.findsCardsToReturn(gameData, card, aiPlayer.getId(), smartX)) {
                    return null;
                }
                xValue = smartX;
            }
        } else if (xValue == null) {
            Integer costX = plannedCostX(gameData, card);
            if (costX != null) {
                if (costX == 0) return null;
                xValue = costX;
            }
        }

        if (xValue != null && targetSelector.needsXScaledTargetSelection(gameData, card)) {
            AiTargetSelector.XScaledTargetSelection selection = targetSelector.chooseXScaledTargets(
                    gameData, card, aiPlayer.getId(), xValue, damageAssignments);
            if (selection == null) {
                return null;
            }
            xValue = selection.xValue();
            targetId = null;
            multiTargetIds = selection.targetIds();
            if (selection.damageAssignments() != null) {
                damageAssignments = selection.damageAssignments();
            }
        } else if (xValue != null && targetSelector.hasOnlyGroupedGraveyardTargets(card)) {
            multiTargetIds = targetSelector.chooseMultiTargets(
                    gameData, card, aiPlayer.getId(), xValue);
            if (multiTargetIds == null) {
                return null;
            }
        }

        return payablePlan(gameData, option, card, targetId, multiTargetIds, xValue,
                modalPlan == null ? null : modalPlan.modalXValue(), damageAssignments);
    }

    /**
     * Makes a planned cast ({@link #beginPlannedCast}), logging one that failed under {@code logLabel}.
     *
     * @return true when the cast was made or is still being made
     */
    protected boolean executeSpellCast(GameData gameData, SpellCastingPlan plan, String logLabel) {
        if (beginPlannedCast(gameData, plan)) {
            return true;
        }
        ManaPool actualPool = gameData.playerManaPools.get(aiPlayer.getId());
        log.warn("{}: PlayCard failed silently in game {}. Card='{}' index={} step={} isActive={} stackEmpty={} pool={} priorityPassed={}",
                logLabel, gameId, plan.card().getName(), plan.option().index(),
                gameData.currentStep, aiPlayer.getId().equals(gameData.activePlayerId),
                gameData.stack.isEmpty(), actualPool != null ? actualPool.toMap() : "null",
                gameData.priorityPassedBy);
        return false;
    }

    /** The creature type a cast of {@code card} at {@code targets} names to choose them by; {@code null} for none. */
    private CardSubtype chooseCastTimeCreatureType(GameData gameData, Card card, List<UUID> targets) {
        boolean requiresChoice = card.getSpellEffects().stream()
                .filter(CastTimeCreatureTypeChoiceEffect.class::isInstance)
                .map(CastTimeCreatureTypeChoiceEffect.class::cast)
                .anyMatch(CastTimeCreatureTypeChoiceEffect::requiresCastTimeCreatureTypeChoice);
        if (!requiresChoice) {
            return null;
        }

        if (targets.isEmpty()) {
            return CardSubtype.HUMAN;
        }

        for (CardSubtype subtype : CardSubtype.rulesCreatureTypes()) {
            boolean matchesAllTargets = targets.stream().allMatch(chosen -> {
                Permanent target = gameQueryService.findPermanentById(gameData, chosen);
                return target != null
                        && gameQueryService.isCreature(gameData, target)
                        && gameQueryService.effectiveCreatureSubtypes(gameData, target).contains(subtype);
            });
            if (matchesAllTargets) {
                return subtype;
            }
        }
        return null;
    }

    /**
     * The X the AI announces for a spell without {X} in its mana cost whose additional cost counts the cards or
     * permanents it gives up: half the cards it could discard, rounded up, and one creature for one target; 0 when it
     * has none to give up. 1 for a spell whose repeatable cost buys more targets: the one it has unpaid, as more could
     * only be the AI's own. {@code null} for any other spell.
     */
    private Integer plannedCostX(GameData gameData, Card card) {
        if (card.getCastingCosts().stream().anyMatch(DiscardXCardsCost.class::isInstance)) {
            return (castingCostService.greatestX(gameData, aiPlayer.getId(), card, Zone.HAND,
                    CastRequest.builder().build(), null).orElse(0) + 1) / 2;
        }
        if (targetSelector.paysForMoreTargets(card)) {
            return 1;
        }
        boolean sacrificeSetsTargets = card.getCastingCosts().stream().anyMatch(cost ->
                cost instanceof SacrificePermanentCost sacrifice && EffectResolution.sacrificeSetsTargets(card, sacrifice));
        if (!sacrificeSetsTargets) {
            return null;
        }
        return castingCostService.costCandidates(gameData, aiPlayer.getId(), card.getId(),
                        new CastCosts.CastChoices(null, null, false, false), 0).stream()
                .anyMatch(part -> part.action() == CostAction.SACRIFICE && !part.permanents().isEmpty()) ? 1 : 0;
    }

    /**
     * Whether a casting restriction that reads the spell's mana value forbids casting {@code card} with the
     * announced {@code xValue}. On the stack X counts toward the mana value (CR 202.3e), so Void Winnower stops
     * an {X}{B} spell at X=1 but not at X=2. These are the same chosen-X checks the engine makes at cast time.
     */
    protected boolean isCastingRestrictedAtX(GameData gameData, Card card, int xValue) {
        UUID playerId = aiPlayer.getId();
        return castingPermissionService.isOpponentsSpellMatchingPredicateRestricted(gameData, playerId, card, xValue)
                || castingPermissionService.isSpellCastingRestrictedByMostRecentSpell(gameData, card, xValue)
                || castingPermissionService.isSpellRestrictedByResolvedFilter(gameData, playerId, card, xValue);
    }

    /**
     * Lowers a chosen X to the largest value from 1 to {@code maxX} that no mana-value casting restriction forbids
     * (see {@link #isCastingRestrictedAtX}). Returns 0 when every such X is forbidden.
     */
    protected int fitXToCastingRestrictions(GameData gameData, Card card, int maxX) {
        for (int x = maxX; x >= 1; x--) {
            if (!isCastingRestrictedAtX(gameData, card, x)) {
                return x;
            }
        }
        return 0;
    }

    /**
     * Returns true when X bounds the target's mana value (e.g. Entrancing Melody, Dominate, March of Burgeoning
     * Life). See {@link AiUtils#hasManaValueXTarget}, which the MCTS simulator shares.
     */
    protected boolean hasPermanentManaValueXTarget(Card card) {
        return AiUtils.hasManaValueXTarget(card);
    }

    /**
     * Returns whether an optional permanent cost must be omitted because the modal cast plan uses
     * only one mode and paying the cost would require every mode.
     */
    protected boolean declinesOptionalCostForSingleModalMode(Card card, CostEffect cost) {
        if (!(cost instanceof PutCounterOnControlledCreatureCost putCounterCost)
                || !putCounterCost.optional()) {
            return false;
        }
        ChooseOneEffect modal = findChooseOneEffect(card);
        return modal != null
                && modal.allModesWhenOptionalCostPaid()
                && modal.choicesRequired() < modal.choicesMax();
    }

    // ===== Modal Spell Handling (ChooseOneEffect) =====

    /**
     * Internal record for modal spell casting: holds the selected mode encoding
     * (as {@link ChooseOneEffect#decodeModeIndices} reads it), the legacy single target, any target-slot targets,
     * any amount division announced for the selected mode, and the X announced beside the modes (CR 601.2b),
     * {@code null} for none, which is X = 0.
     */
    protected record ModalCastPlan(int modeIndex, UUID targetId, List<UUID> targetIds,
                                   Map<UUID, Integer> damageAssignments, Integer modalXValue) {
        protected ModalCastPlan {
            targetIds = targetIds == null ? List.of() : List.copyOf(targetIds);
            damageAssignments = damageAssignments == null ? null : Map.copyOf(damageAssignments);
        }

        protected ModalCastPlan(int modeIndex, UUID targetId, List<UUID> targetIds) {
            this(modeIndex, targetId, targetIds, null, null);
        }

        protected ModalCastPlan(int modeIndex, UUID targetId) {
            this(modeIndex, targetId, List.of(), null, null);
        }
    }

    /**
     * Finds the ChooseOneEffect in the card's SPELL effects, if any.
     */
    protected ChooseOneEffect findChooseOneEffect(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof ChooseOneEffect coe && coe.chosenByCaster()) {
                return coe;
            }
        }
        return null;
    }

    /**
     * Whether {@code virtualPool} pays for the mode {@code mode} of {@code card}, announced as {@code modeEncoding}: a
     * mode without a mana cost of its own (a split half, a modal double-faced card's face, spree, tiered) costs what the
     * card was judged by. A face is priced with what the targets the AI would choose for it add (CR 601.2f), as another
     * face may be payable where it isn't; not in a cast an effect makes, which may cost something else.
     */
    private boolean isModalModeAffordable(GameData gameData, Card card, ChooseOneEffect coe,
                                          ChooseOneEffect.ChooseOneOption mode, int modeEncoding, ManaPool virtualPool) {
        boolean choosesFace = CastAnnouncer.selectsFace(card);
        boolean ownCost = mode.manaCost() != null || choosesFace || card.getCastingCosts().stream().anyMatch(cost ->
                cost instanceof SpreeAdditionalManaCost || cost instanceof TieredManaCost);
        if (!ownCost || choosesFace && !hasPriority(gameData)) {
            return true;
        }
        List<UUID> targets = choosesFace ? findModalModeTargets(gameData, card, mode) : List.of();
        if (targets.size() > 1 && !usesModalTargetSlots(coe, mode)) {
            targets = targets.subList(0, 1);
        }
        Zone zone = gameData.playerCommandZones.getOrDefault(aiPlayer.getId(), List.of()).contains(card)
                ? Zone.COMMAND : Zone.HAND;
        return castCosts.ofAnnounced(gameData, new CastCandidate(aiPlayer.getId(), card, zone),
                announced(modeEncoding, null, null, targets, null), virtualPool).isPresent();
    }

    /**
     * Returns true if the card is non-modal, or if at least one modal mode
     * has valid targets available (excluding spell-targeting modes the AI can't handle).
     */
    protected boolean hasValidModalMode(GameData gameData, Card card) {
        ChooseOneEffect coe = findChooseOneEffect(card);
        if (coe == null) return true;
        if (coe.choicesEqualModalXValue()) {
            return !chooseXModalModes(gameData, card, coe).isEmpty();
        }

        for (int i = 0; i < coe.options().size(); i++) {
            if (isModalModeValid(gameData, card, i, coe.options().get(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * For a ChooseOneEffect card, selects the first valid non-spell mode and
     * finds a target if needed. Returns null if the card is not modal or if no
     * valid mode exists. A "choose X" modal (Doomsday Confluence) is planned by
     * {@link #prepareChooseXModalCast}.
     */
    protected ModalCastPlan prepareModalSpellCast(GameData gameData, Card card) {
        ChooseOneEffect coe = findChooseOneEffect(card);
        if (coe == null) return null;
        ManaPool virtualPool = manaManager.buildVirtualManaPoolForCast(gameData, aiPlayer.getId());
        if (coe.choicesEqualModalXValue()) {
            return prepareChooseXModalCast(gameData, card, coe, virtualPool);
        }
        ModalCastPlan plan = planModalModes(gameData, card, coe, virtualPool);
        return plan == null ? null : planModalXValue(gameData, card, coe, plan, virtualPool);
    }

    /**
     * Plans the X an ordinary {X} modal spell announces beside {@code plan}'s modes (CR 601.2b): the largest the AI
     * can pay on top of what its chosen targets change the cost by (CR 601.2f), held to the targets an "X target" mode
     * found — preferring targets it doesn't control — and to a graveyard target's mana value where a mode returns a
     * card "with mana value X or less". When it can pay no X of at least 1 it announces none, which is X = 0. Returns
     * {@code plan} as it is when the cost paid has no {X}, and null when a graveyard target's mana value exceeds X.
     */
    private ModalCastPlan planModalXValue(GameData gameData, Card card, ChooseOneEffect coe, ModalCastPlan plan,
                                          ManaPool virtualPool) {
        if (card.isModalDoubleFaced()) {
            return plan;
        }
        OptionalInt greatest = greatestModalX(gameData, card, plan, plan.targetIds(), virtualPool);
        if (greatest.isEmpty()) {
            return plan;
        }
        int x = greatest.getAsInt();
        List<Integer> modeIndices = coe.decodeModeIndices(plan.modeIndex());
        List<UUID> targetIds = plan.targetIds();
        if (modeIndices.size() == 1 && coe.options().get(modeIndices.getFirst()).xScaledTargets()) {
            ChooseOneEffect.ChooseOneOption mode = coe.options().get(modeIndices.getFirst());
            if (mode.minTargets() > 0) {
                List<UUID> othersTargets = targetIds.stream()
                        .filter(id -> !isControlledByAi(gameData, id))
                        .toList();
                if (!othersTargets.isEmpty()) {
                    targetIds = othersTargets;
                }
            }
            x = greatestModalX(gameData, card, plan, targetIds, virtualPool).orElse(0);
            // Dropping a target may lift a tax on it, so what X can be is asked again for the targets left.
            while (targetIds.size() > Math.max(0, x)) {
                targetIds = targetIds.subList(0, targetIds.size() - 1);
                x = greatestModalX(gameData, card, plan, targetIds, virtualPool).orElse(0);
            }
            targetIds = List.copyOf(targetIds);
            if (mode.minTargets() > 0) {
                x = Math.min(x, targetIds.size());
            }
        }
        boolean returnsAtMostX = modeIndices.stream()
                .flatMap(modeIndex -> coe.options().get(modeIndex).effects().stream())
                .anyMatch(effect -> effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && returnEffect.requiresManaValueAtMostX());
        Card graveyardTarget = plan.targetId() == null ? null
                : gameQueryService.findCardInGraveyardById(gameData, plan.targetId());
        if (returnsAtMostX && graveyardTarget != null && gameData.manaValueOf(graveyardTarget) > x) {
            return null;
        }
        return new ModalCastPlan(plan.modeIndex(), plan.targetId(), targetIds, plan.damageAssignments(),
                x > 0 ? x : null);
    }

    /** The largest X the AI can pay for {@code card} with {@code plan}'s modes and these of its targets. */
    private OptionalInt greatestModalX(GameData gameData, Card card, ModalCastPlan plan, List<UUID> targetIds,
                                       ManaPool virtualPool) {
        return castCosts.greatestX(gameData, handCandidate(card),
                announced(plan.modeIndex(), null, plan.targetId(), targetIds, plan.damageAssignments()), virtualPool);
    }

    /** Whether {@code id} is the AI player or a permanent on its battlefield. */
    private boolean isControlledByAi(GameData gameData, UUID id) {
        return aiPlayer.getId().equals(id) || gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of())
                .stream().anyMatch(permanent -> permanent.getId().equals(id));
    }

    /**
     * The modes, and their targets, {@link #prepareModalSpellCast} picks for an ordinary modal spell, before its X is
     * planned.
     */
    private ModalCastPlan planModalModes(GameData gameData, Card card, ChooseOneEffect coe, ManaPool virtualPool) {

        // Fixed choose-N (e.g. choose two): pick the first N valid modes. Every chosen mode that
        // targets a permanent or player declares its own target slot, in mode order, so those
        // targets all ride in targetIds; a graveyard-card target is carried in targetId.
        if (coe.choicesRequired() > 1 && coe.choicesRequired() == coe.choicesMax()) {
            List<Integer> validModes = new ArrayList<>();
            List<UUID> slotTargetIds = new ArrayList<>();
            UUID graveyardTargetId = null;
            boolean explicitModeFilters = false;
            for (int i = 0; i < coe.options().size(); i++) {
                ChooseOneEffect.ChooseOneOption option = coe.options().get(i);
                if (isModalModeValid(gameData, card, i, option)) {
                    validModes.add(i);
                    List<UUID> modeTargets = findModalModeTargets(gameData, card, option);
                    if (!modeTargets.isEmpty()) {
                        if (usesModalSlotTargets(option)) {
                            slotTargetIds.addAll(modeTargets);
                            explicitModeFilters |= option.targetFilter() != null || option.targetFilters() != null;
                        } else {
                            graveyardTargetId = modeTargets.getFirst();
                        }
                    }
                    if (validModes.size() == coe.choicesRequired()) {
                        int modeEncoding = coe.encodingOf(validModes).orElseThrow();
                        if (graveyardTargetId == null && !explicitModeFilters && slotTargetIds.size() == 1) {
                            // A lone effect-declared target (Cryptic Command's bounce) is the spell's single target.
                            return new ModalCastPlan(modeEncoding, slotTargetIds.getFirst());
                        }
                        return new ModalCastPlan(modeEncoding, graveyardTargetId, slotTargetIds);
                    }
                }
            }
            return null;
        }

        // Choose-one and "choose one or more": pick the first valid single mode (avoids escalate).
        for (int i = 0; i < coe.options().size(); i++) {
            ChooseOneEffect.ChooseOneOption option = coe.options().get(i);
            int encoded = coe.variableModeCount()
                    ? coe.encodingOf(List.of(i)).orElseThrow()
                    : i;
            if (castingPermissionService.isSplitModeForbiddenByName(gameData, aiPlayer.getId(), card, i)) {
                continue;
            }
            if (!isModalModeValid(gameData, card, i, option)
                    || !isModalModeAffordable(gameData, card, coe, option, encoded, virtualPool)) {
                continue;
            }

            if (option.effects().stream().anyMatch(EffectResolution::targetsSpellOnStack)) continue;

            if (modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)
                    || modeAdmitsTarget(option, TargetPredicate.Kind.PLAYER)) {
                List<UUID> targets = findModalModeTargets(gameData, card, option);
                if (targets.size() < requiredModalTargetCount(option)) {
                    continue;
                }
                if (EffectResolution.needsDamageDistribution(option.effects())) {
                    Map<UUID, Integer> assignments = buildModalDamageAssignments(option, targets);
                    if (assignments == null) {
                        continue;
                    }
                    return new ModalCastPlan(encoded, null,
                            List.copyOf(assignments.keySet()), assignments, null);
                }
                if (usesModalTargetSlots(coe, option)) {
                    return new ModalCastPlan(encoded, null, targets);
                }
                if (!targets.isEmpty()) {
                    return new ModalCastPlan(encoded, targets.getFirst());
                }
                continue;
            }

            if (modeAdmitsTarget(option, TargetPredicate.Kind.GRAVEYARD_CARD)) {
                List<Card> targets = targetSelector.findValidGraveyardTargets(gameData, card, aiPlayer.getId());
                if (!targets.isEmpty()) {
                    UUID target = targets.getFirst().getId();
                    return coe.variableModeCount()
                            ? new ModalCastPlan(encoded, null, List.of(target))
                            : new ModalCastPlan(encoded, target);
                }
                continue;
            }

            // No targeting required — mode is always valid
            return new ModalCastPlan(encoded, null);
        }
        return null;
    }

    /**
     * Plans a "choose X" modal spell (Doomsday Confluence), whose number of modes must equal its X
     * (CR 601.2b): X is the largest the AI can pay, at least 1, and the modes cycle through those
     * that need no target, in card-text order, repeating only when the spell lets a mode repeat.
     * Returns null when no X of at least 1 is affordable or no such mode exists.
     */
    private ModalCastPlan prepareChooseXModalCast(GameData gameData, Card card, ChooseOneEffect coe,
                                                  ManaPool virtualPool) {
        List<Integer> modes = chooseXModalModes(gameData, card, coe);
        if (modes.isEmpty()) {
            return null;
        }
        int maxX = Math.min(virtualPool.getTotal(), coe.allowRepeatedModes() ? coe.choicesMax() : modes.size());
        for (int x = maxX; x >= Math.max(1, coe.choicesRequired()); x--) {
            OptionalInt encoding = coe.encodingOf(
                    IntStream.range(0, x).mapToObj(i -> modes.get(i % modes.size())).toList());
            if (encoding.isPresent() && castingCostService.castPayable(gameData, aiPlayer.getId(), card, Zone.HAND,
                    announced(encoding.getAsInt(), x, null, null, null), null, virtualPool)) {
                return new ModalCastPlan(encoding.getAsInt(), null, List.of(), null, x);
            }
        }
        return null;
    }

    /**
     * The modes a "choose X" modal spell may pick: those valid now that take no target, since each
     * repetition of a targeted mode would need targets of its own.
     */
    private List<Integer> chooseXModalModes(GameData gameData, Card card, ChooseOneEffect coe) {
        List<Integer> modes = new ArrayList<>();
        for (int i = 0; i < coe.options().size(); i++) {
            ChooseOneEffect.ChooseOneOption option = coe.options().get(i);
            if (isModalModeValid(gameData, card, i, option)
                    && !modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)
                    && !modeAdmitsTarget(option, TargetPredicate.Kind.PLAYER)
                    && !modeAdmitsTarget(option, TargetPredicate.Kind.GRAVEYARD_CARD)) {
                modes.add(i);
            }
        }
        return modes;
    }

    private Map<UUID, Integer> buildModalDamageAssignments(
            ChooseOneEffect.ChooseOneOption option, List<UUID> targets) {
        DealDividedDamageEffect dividedDamage = option.effects().stream()
                .filter(DealDividedDamageEffect.class::isInstance)
                .map(DealDividedDamageEffect.class::cast)
                .filter(effect -> effect.mode() == DivisionMode.CHOSEN
                        && !effect.etbAssignments())
                .findFirst()
                .orElse(null);
        if (dividedDamage == null || !(dividedDamage.totalDamage() instanceof Fixed fixed)
                || fixed.value() <= 0 || targets.isEmpty()) {
            return null;
        }
        return Map.of(targets.getFirst(), fixed.value());
    }

    private List<UUID> findModalModeTargets(GameData gameData, Card card,
                                             ChooseOneEffect.ChooseOneOption option) {
        if (option.targetFilters() != null
                && modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)) {
            return findModalPermanentTargets(gameData, card, option);
        }
        if (modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)
                || modeAdmitsTarget(option, TargetPredicate.Kind.PLAYER)) {
            return findModalPlayerOrPermanentTargets(gameData, card, option);
        }
        if (modeAdmitsTarget(option, TargetPredicate.Kind.GRAVEYARD_CARD)) {
            List<Card> targets = targetSelector.findValidGraveyardTargets(gameData, card, aiPlayer.getId());
            return targets.isEmpty() ? List.of() : List.of(targets.getFirst().getId());
        }
        return List.of();
    }

    /**
     * Whether the AI may pick {@code option} (at {@code optionIndex}) right now. On a modal
     * double-faced card the second option is no spell mode: it selects the back face, so it is
     * only valid when the engine would let the AI play that face itself — a land face needs a
     * land play (main phase of the AI's own turn, empty stack, a land drop left), and a spell
     * face needs its own timing and cost. Without this, an instant // land MDFC whose front face
     * has no target was "cast" as its land face during the draw step and refused by the engine.
     * Likewise a split card's half is only valid when that half's own timing allows casting it now, and a mode with
     * additional costs of its own (Kazuul's Fury's sacrifice) only when they can be paid (CR 118.3, 601.2b).
     */
    private boolean isModalModeValid(GameData gameData, Card card, int optionIndex,
                                     ChooseOneEffect.ChooseOneOption option) {
        if (isModalDoubleFacedBackFaceOption(card, optionIndex)
                && !actionAvailabilityService.isCardPlayable(gameData, aiPlayer.getId(), card.getBackFaceCard(),
                manaManager.buildVirtualManaPoolForCast(gameData, aiPlayer.getId()), 0)) {
            return false;
        }
        if (!canCastModeWithTimingNow(gameData, card, optionIndex)) {
            return false;
        }
        if (!option.effectsForSelection().stream().filter(CostEffect.class::isInstance).map(CostEffect.class::cast)
                .allMatch(cost -> castingCostService.canPayAdditionalSpellCost(gameData, aiPlayer.getId(), card, cost))) {
            return false;
        }
        if (!targetSelector.validTargetService().hasRequiredGraveyardCardTargets(gameData, card, option.effects(),
                aiPlayer.getId())) {
            return false;
        }
        if (option.effects().stream().anyMatch(EffectResolution::targetsSpellOnStack)) return false;
        if (modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)
                || modeAdmitsTarget(option, TargetPredicate.Kind.PLAYER)) {
            return findModalModeTargets(gameData, card, option).size() >= requiredModalTargetCount(option);
        }
        if (modeAdmitsTarget(option, TargetPredicate.Kind.GRAVEYARD_CARD)) {
            return !targetSelector.findValidGraveyardTargets(gameData, card, aiPlayer.getId()).isEmpty();
        }
        return true;
    }

    /**
     * Whether the timing of the single mode {@code optionIndex} lets the AI cast it now. Only the chosen half of
     * a split card is evaluated to see if it can be cast (CR 709.3a), so the whole card being castable — Said //
     * Done is, during an upkeep, through its instant half — says nothing about its sorcery half. Modes that don't
     * change the card's timing characteristics were already judged with the card itself.
     */
    private boolean canCastModeWithTimingNow(GameData gameData, Card card, int optionIndex) {
        ChooseOneEffect coe = findChooseOneEffect(card);
        if (coe == null || coe.choicesRequired() > 1) {
            return true;
        }
        int encoded = coe.variableModeCount()
                ? coe.encodingOf(List.of(optionIndex)).orElseThrow()
                : optionIndex;
        Card timing = SpellCastingService.selectedModeTimingCharacteristics(card, encoded);
        if (timing == card) {
            return true;
        }
        UUID playerId = aiPlayer.getId();
        return castingPermissionService.canCastWithTiming(gameData, playerId, timing,
                playerId.equals(gameData.activePlayerId),
                gameData.currentStep == TurnStep.PRECOMBAT_MAIN || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN,
                gameData.stack.isEmpty(), encoded);
    }

    /** True when {@code optionIndex} is the option of a modal double-faced card that selects its back face. */
    private static boolean isModalDoubleFacedBackFaceOption(Card card, int optionIndex) {
        return optionIndex == 1 && card.isModalDoubleFaced() && card.getBackFaceCard() != null;
    }

    private boolean modeAdmitsTarget(ChooseOneEffect.ChooseOneOption option, TargetPredicate.Kind kind) {
        if (kind == TargetPredicate.Kind.PLAYER
                && AiTargetSelector.targetFilterAllowsPlayer(option.targetFilter())) {
            return true;
        }
        if (kind == TargetPredicate.Kind.PERMANENT
                && AiTargetSelector.targetFilterAllowsPermanent(option.targetFilter())) {
            return true;
        }
        return option.effects().stream().anyMatch(effect -> effect.targetSpec().admits(kind));
    }

    /**
     * Whether a chosen mode of a multi-mode cast declares a target slot of its own (filled from
     * {@code targetIds}): any mode with an explicit target filter, and any mode whose effects target
     * a permanent or player ("deals 2 damage to any target"). Graveyard-card targets are not slots.
     */
    private boolean usesModalSlotTargets(ChooseOneEffect.ChooseOneOption option) {
        return option.targetFilter() != null || option.targetFilters() != null
                || modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)
                || modeAdmitsTarget(option, TargetPredicate.Kind.PLAYER);
    }

    /**
     * The fewest targets the AI must find for {@code option}: an "exactly X targets" mode needs one, since the AI
     * announces an X of at least 1 and holds it to the targets found.
     */
    private int requiredModalTargetCount(ChooseOneEffect.ChooseOneOption option) {
        if (option.targetFilters() != null) {
            return option.targetFilters().size();
        }
        return option.xScaledTargets() ? Math.min(1, option.minTargets()) : option.minTargets();
    }

    /**
     * How many targets the AI looks for to fill {@code option}'s target filter: every legal one up to the cap for an
     * "exactly X targets" mode, whose X the AI then holds to them, and one for an "up to X targets" mode.
     */
    private static int modalTargetLimit(ChooseOneEffect.ChooseOneOption option) {
        if (!option.xScaledTargets()) {
            return option.maxTargets();
        }
        return option.minTargets() > 0 ? option.maxTargets() : 1;
    }

    private boolean usesModalTargetSlots(ChooseOneEffect coe, ChooseOneEffect.ChooseOneOption option) {
        return coe.variableModeCount() || coe.choicesRequired() > 1
                || option.targetFilters() != null
                || option.minTargets() != 1 || option.maxTargets() != 1;
    }

    private List<UUID> findModalPermanentTargets(GameData gameData, Card card,
                                                 ChooseOneEffect.ChooseOneOption option) {
        if (option.targetFilters() != null) {
            List<UUID> targets = new ArrayList<>();
            for (TargetFilter filter : option.targetFilters()) {
                UUID target = findModalPermanentTarget(gameData, card, filter, targets);
                if (target == null) {
                    return targets;
                }
                targets.add(target);
            }
            return targets;
        }

        return findModalPermanentTargets(gameData, card, option.targetFilter(), modalTargetLimit(option), List.of());
    }

    private List<UUID> findModalPermanentTargets(GameData gameData, Card card, TargetFilter filter,
                                                 int targetLimit, List<UUID> alreadyChosen) {
        if (targetLimit <= 0) {
            return List.of();
        }

        int searchLimit = modalTargetSearchLimit(gameData, targetLimit);
        List<UUID> targets = new ArrayList<>();
        // Evaluate the mode's targeting on an unfrozen runtime copy — the real card is frozen
        // (live cards are shared with simulation copies and must not be mutated, not even
        // temporarily with a restore).
        Card evalCard = card.createRuntimeCopy();
        evalCard.setCastTimeTargetFilter(filter);
        Predicate<Permanent> validTargets = targetSelector.validPermanentTargets(gameData, evalCard, aiPlayer.getId());
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        for (UUID playerId : new UUID[]{opponentId, aiPlayer.getId()}) {
            if (playerId == null) continue;
            for (Permanent p : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (!card.isAllowSharedTargets() && alreadyChosen.contains(p.getId())) {
                    continue;
                }
                if (validTargets.test(p)) {
                    targets.add(p.getId());
                    if (targets.size() == searchLimit) {
                        return targets;
                    }
                }
            }
        }
        return flagbearersFirst(gameData, targets, targetLimit);
    }

    private UUID findModalPermanentTarget(GameData gameData, Card card, TargetFilter filter,
                                          List<UUID> alreadyChosen) {
        List<UUID> targets = findModalPermanentTargets(gameData, card, filter, 1, alreadyChosen);
        return targets.isEmpty() ? null : targets.getFirst();
    }

    private List<UUID> findModalPlayerOrPermanentTargets(
            GameData gameData, Card card, ChooseOneEffect.ChooseOneOption option) {
        int targetLimit = modalTargetLimit(option);
        if (targetLimit <= 0) {
            return List.of();
        }

        int searchLimit = modalTargetSearchLimit(gameData, targetLimit);
        Card evalCard = card.createRuntimeCopy();
        evalCard.setCastTimeTargetFilter(option.targetFilter());
        List<UUID> targets = new ArrayList<>();
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        for (UUID playerId : new UUID[]{opponentId, aiPlayer.getId()}) {
            if (playerId == null || !modeAdmitsTarget(option, TargetPredicate.Kind.PLAYER)) {
                continue;
            }
            if (targetSelector.isValidModalTarget(gameData, evalCard, option.effects(), playerId, aiPlayer.getId())) {
                targets.add(playerId);
                if (targets.size() == searchLimit) {
                    return targets;
                }
            }
        }

        if (modeAdmitsTarget(option, TargetPredicate.Kind.PERMANENT)) {
            for (UUID playerId : new UUID[]{opponentId, aiPlayer.getId()}) {
                if (playerId == null) continue;
                for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                    if (targetSelector.isValidModalTarget(
                            gameData, evalCard, option.effects(), permanent.getId(), aiPlayer.getId())) {
                        targets.add(permanent.getId());
                        if (targets.size() == searchLimit) {
                            return targets;
                        }
                    }
                }
            }
        }
        return flagbearersFirst(gameData, targets, targetLimit);
    }

    /**
     * How many legal targets a mode's search stops at: {@code targetLimit}, or every one while an opponent's
     * permanent makes the AI's spells target a Flagbearer if able, so that no Flagbearer is missed.
     */
    private int modalTargetSearchLimit(GameData gameData, int targetLimit) {
        return gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, aiPlayer.getId())
                ? Integer.MAX_VALUE : targetLimit;
    }

    /**
     * The first {@code targetLimit} of a mode's legal {@code targets}, Flagbearers leading while an opponent's
     * permanent makes the AI's spells target one if able.
     */
    private List<UUID> flagbearersFirst(GameData gameData, List<UUID> targets, int targetLimit) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, aiPlayer.getId())) {
            return targets;
        }
        return targets.stream()
                .sorted(Comparator.comparing((UUID id) -> !targetSelector.isFlagbearer(gameData, id)))
                .limit(targetLimit)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    // ===== Activated-Ability Legality =====

    /**
     * Returns the activated abilities currently available on a permanent, in the engine's
     * {@code abilityIndex} order. Delegates to the engine so the list can never drift from
     * what {@code activateAbility} will resolve.
     */
    protected List<ActivatedAbility> buildEffectiveAbilityList(GameData gameData, Permanent permanent) {
        return gameActions.getEffectiveActivatedAbilities(gameData, permanent);
    }

    /** Returns true if an activated ability is a mana ability per CR 605.1a. */
    protected static boolean isManaAbility(ActivatedAbility ability) {
        return AbilityActivationService.isManaAbility(ability);
    }

    /**
     * Checks whether an activated ability could legally be activated right now, by asking the
     * engine's own legality validator ({@code AbilityActivationService}) with mana affordability
     * measured against {@code virtualPool}. On top of engine legality this applies AI policy:
     * never pay life down to 0 (legal, but suicidal), and skip X-based tap costs — the AI
     * doesn't model X, so it would only ever activate them as a pointless X=0 no-op — and abilities
     * with exactly X targets whose X can't be 1 or more ({@link ExactXTargets}).
     */
    protected boolean canActivateAbility(GameData gameData, Permanent permanent,
                                         ActivatedAbility ability, int abilityIndex,
                                         ManaPool virtualPool) {
        if (!gameActions.canActivateAbility(gameData, permanent, abilityIndex, virtualPool)) {
            return false;
        }
        return acceptsAbilityCosts(gameData, permanent, ability);
    }

    protected boolean canActivateAbility(
            GameData gameData, Permanent permanent, ActivatedAbility ability, int abilityIndex,
            ManaPool virtualPool, UUID targetId, List<UUID> targetIds) {
        if (!gameActions.canActivateAbility(
                gameData, permanent, abilityIndex, virtualPool, targetId, targetIds)) {
            return false;
        }
        return acceptsAbilityCosts(gameData, permanent, ability);
    }

    private boolean acceptsAbilityCosts(GameData gameData, Permanent permanent, ActivatedAbility ability) {
        if (!ExactXTargets.canAnnounceTarget(permanent, ability)) {
            return false;
        }
        int life = gameData.getLife(aiPlayer.getId());
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof PayLifeCost lifeCost) {
                int amount = costAmountEvaluator.evaluateCost(
                        gameData, lifeCost.amount(), aiPlayer.getId(), permanent, 0);
                if (amount > 0 && life <= amount) {
                    return false;
                }
            }
            // A tap cost whose count is not a flat number is announced as X at activation, which the
            // AI has no way to choose (Aryel, Knight of Windgrace). Fixed-count tap costs are fine.
            if (effect instanceof TapMultiplePermanentsCost tapCost && !(tapCost.count() instanceof Fixed)) {
                return false;
            }
        }
        return true;
    }

    /** Taps mana sources to pay for the AI's next action, so their triggers wait for it (CR 603.3). */
    protected AiManaManager.ManaTapAction manaTapAction() {
        return new AiManaManager.ManaTapAction() {
            @Override
            public void tap(int idx, Integer abilityIndex) {
                if (abilityIndex != null) {
                    send(() -> gameActions.handleActivateAbility(new ActivateAbilityRequest(
                            idx, abilityIndex, null, null, null, null, null, ManaPaymentIntent.unspecified())));
                } else {
                    send(() -> gameActions.handleTapPermanent(
                            new TapPermanentRequest(idx, ManaPaymentIntent.unspecified())));
                }
            }

            @Override
            public void chooseManaColor(String key) {
                send(() -> gameActions.answerInteraction(new InteractionAnswer.ListOptionChosen(key)));
            }
        };
    }

    protected void send(MessageHandlerAction action) {
        GameData gameData = gameRegistry.getActive(gameId);
        if (gameData == null || gameData.status == GameStatus.FINISHED) {
            return;
        }
        try {
            action.execute();
        } catch (Exception e) {
            log.error("AI: Error sending message in game {}", gameId, e);
        }
    }

    @FunctionalInterface
    protected interface MessageHandlerAction {
        void execute() throws Exception;
    }
}
