package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.PrototypeCast;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;

import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.ai.cost.AiCostPlanner;
import com.github.laxika.magicalvibes.ai.cost.CostValuation;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.service.CastOptionRequests;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.spell.CastCostQuestions;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CombatAttackTarget;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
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
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeToReduceColoredCastCostEffect;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.networking.message.KeepHandRequest;
import com.github.laxika.magicalvibes.networking.message.MulliganRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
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
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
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
import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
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
    private static final ManaPaidFor RESOLUTION_COST = new ManaPaidFor.ResolutionCost();
    /** What the costs {@link #planPermanentCostPayments} pays do with the permanents they take. */
    private static final Set<CostAction> PERMANENT_COST_ACTIONS = Set.of(CostAction.SACRIFICE,
            CostAction.EXILE_PERMANENT, CostAction.TAP, CostAction.RETURN_TO_HAND, CostAction.REMOVE_COUNTERS,
            CostAction.PUT_COUNTERS);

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
    /** The default {@link CostValuation}: hand cards valued by a spell evaluator of this AI's own. */
    private final CostValuation valuationByValue;

    /**
     * Per card id, the X {@link #prepareModalSpellCast} planned for an ordinary {X} modal spell beside the mode
     * selection it was planned with, which {@link #announcedModalXValue} announces for the cast.
     */
    private final Map<UUID, PlannedModalX> plannedModalXValues = new java.util.concurrent.ConcurrentHashMap<>();

    private final ZoneCastValuation zoneCastValuation;
    /** The cast from another zone than a hand this AI is making step by step, or {@code null}. */
    private ZoneCastInProgress zoneCastInProgress;
    /** The casts from other zones than a hand this AI gave up in the step {@link #givenUpIn} names. */
    private final Set<ZoneCastKey> givenUpZoneCasts = new HashSet<>();
    private StepOfTurn givenUpIn;

    /** A cast the engine lists from a graveyard, exile, outside the game or the top of a library, and its spell. */
    protected record ZoneCast(CastOption option, Card spell) {
    }

    /** What {@code option} casts and how, wherever in its zone the card now is. */
    private record ZoneCastKey(UUID cardId, CastOption.Face face, CastOption.Route route) {
        private static ZoneCastKey of(CastOption option) {
            return new ZoneCastKey(option.cardId(), option.face(), option.route());
        }
    }

    private record StepOfTurn(int turn, TurnStep step) {
    }

    /**
     * {@code line}: the answers to its steps the search settled on, in the order the steps are asked;
     * {@code stackSize}: how many objects were on the stack before it.
     */
    private record ZoneCastInProgress(CastOption option, Deque<SimulationAction.AnswerCastStep> line, int stackSize) {
    }

    /** An X planned for a modal spell's cast, valid only with the mode selection {@code modeEncoding}. */
    private record PlannedModalX(int modeEncoding, int xValue) {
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
        this.castPayment = new AiCastPayment(manaManager, true);
        SpellEvaluator spellEvaluator = new SpellEvaluator(gameQueryService, boardEvaluator,
                actionAvailabilityService.manaSpendRules(), targetSelector.validTargetService());
        this.zoneCastValuation = new ZoneCastValuation(actionAvailabilityService.castLegality(),
                castingPermissionService, predicateEvaluationService, gameQueryService, spellEvaluator);
        this.valuationByValue = CostValuation.byValue(spellEvaluator);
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
        return new AiCostPlanner(gameQueryService, castingCostService, costValuation());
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
                settleZoneCast(gameData);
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
     * the shared cast plan ({@link #buildCommanderCastingPlan}, {@link #executeSpellCast}), so its cost reductions,
     * convoke and other cost objects are paid as a hand cast's are.
     * Returns true when the cast started or its mana payment opened a decision that must resolve first.
     */
    protected boolean tryCastCommander(GameData gameData) {
        UUID playerId = aiPlayer.getId();
        if (!hasPriority(gameData) || gameData.interaction.isAwaitingInput()) return false;
        for (Card card : List.copyOf(gameData.playerCommandZones.getOrDefault(playerId, List.of()))) {
            boolean playable = gameData.isCommander(card.getId())
                    && gameQueryService.canCastSpellFromZone(gameData, card, Zone.COMMAND, playerId)
                    && actionAvailabilityService.isCardPlayableFrom(gameData, playerId, card, Zone.COMMAND, playerId,
                            manaManager.buildVirtualManaPool(gameData, playerId), 0);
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
                log.info("AI: Playing {} from an opponent's hand in game {}", card.getName(), gameId);
                PlayCardRequest request = PlayCardRequest.forCard(index).build().withHandOwner(ownerId);
                send(() -> gameActions.handlePlayCard(request));
                if (castStarted(gameData, Zone.HAND, ownerId, card.getId())) return true;
                continue;
            }
            SpellCastingPlan plan = buildSpellCastingPlan(gameData, ownerId, index, null, false);
            if (plan == null) continue;
            log.info("AI: Playing {} from an opponent's hand in game {}", card.getName(), gameId);
            if (executeSpellCast(gameData, plan, "AI (opponent's hand)")) return true;
        }
        return false;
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
        choiceHandler.handleMayAbilityChoice(gameData);
    }

    /**
     * Answers a pay-{X} amount prompt. For mana payments belonging to this AI, spare mana
     * is floated first (CR 605.3a opens the tap window during the prompt); the strategy
     * then pays what is actually floating. Non-mana number picks go straight to the
     * strategy default.
     */
    protected void handleXValueChoice(GameData gameData) {
        PendingInteraction.XValueChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        if (choice != null && answerPhyrexianLife(gameData, choice)) {
            return;
        }
        if (choice != null && choice.manaPayment() && aiPlayer.getId().equals(choice.playerId())) {
            int spare = spareManaForPayment(gameData);
            if (spare > 0) {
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
        ManaCost cost = new ManaCost(mayChoice.manaCost());
        ManaPaidFor paidFor = mayCostPaidFor(gameData);
        if (cost.hasX()) {
            int spare = spareManaForPayment(gameData);
            if (spare > 0) {
                manaManager.tapLandsForCost(gameData, aiPlayer.getId(), "{" + spare + "}", 0,
                        manaTapAction(), true, paidFor);
            }
            return gameData.playerManaPools.get(aiPlayer.getId()).getTotal() > 0;
        }
        manaManager.tapLandsForCost(gameData, aiPlayer.getId(), mayChoice.manaCost(), 0,
                manaTapAction(), true, paidFor);
        return cost.canPay(gameData.playerManaPools.get(aiPlayer.getId()),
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
                    && !canAffordSpell(gameData, card, virtualPool, reservedManaValue)) {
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
        choiceHandler.handleColorChoice(gameData);
    }

    /**
     * Answers the payment step of this AI's cast ({@link CastStep#PAYMENT}), which
     * asks it to activate mana abilities before paying the cast's total cost (CR 601.2g): when the cast is worth its
     * mana ({@link #castPaymentWorthIt}), it taps mana sources for that cost and pays if they cover it; else it doesn't
     * cast it. A cast it must make if able offers no "Don't cast it", so it pays. Returns false, answering nothing, for
     * any other list choice.
     */
    protected boolean answerCastPayment(GameData gameData, PendingInteraction.ColorChoice choice) {
        if (!(choice.context() instanceof ChoiceContext.CastStepChoice step)
                || step.step() != CastStep.PAYMENT
                || !aiPlayer.getId().equals(choice.playerId())) {
            return false;
        }
        String answer = castPayment.answerPayment(gameData, aiPlayer.getId(), choice,
                () -> castPaymentWorthIt(gameData, step.face()), manaTapAction());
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
     * Answers the active interaction prompt: a step of the cast from another zone this AI is making by
     * {@link #answerZoneCastChoice}, or else like any other prompt ({@link #answerPrompt}).
     */
    protected void handleInteractionPrompt(GameData gameData) {
        if (!asksOwnZoneCast(gameData) || !answerZoneCastChoice(gameData)) {
            answerPrompt(gameData);
        }
        settleZoneCast(gameData);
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
                UUID target = targetSelector.chooseTriggeredAbilityTarget(gameData, trigger.getCard(),
                        trigger.getEffectsToResolve(), choice.validIds(), aiPlayerId);
                if (target == null || !choice.validIds().contains(target)) {
                    return false;
                }
                send(() -> gameActions.answerInteraction(new InteractionAnswer.PermanentChosen(target)));
                return true;
            }
            if (choice.context() instanceof PermanentChoiceContext.ETBTokenMultiTargetTrigger multi) {
                List<UUID> plan = targetSelector.chooseMultiTargets(
                        gameData, multi.sourceCard(), aiPlayerId, multi.xValue());
                if (plan == null) {
                    return false;
                }
                UUID next = plan.stream()
                        .filter(id -> !multi.chosenTargetsSoFar().contains(id))
                        .filter(choice.validIds()::contains)
                        .findFirst()
                        .orElse(null);
                if (next == null && choice.validPlayerIds().contains(aiPlayerId) && !plan.contains(aiPlayerId)) {
                    // Every planned target is chosen: choosing yourself stops adding targets.
                    next = aiPlayerId;
                }
                if (next == null) {
                    return false;
                }
                UUID answer = next;
                send(() -> gameActions.answerInteraction(new InteractionAnswer.PermanentChosen(answer)));
                return true;
            }
            return false;
        }
        if (active instanceof PendingInteraction.MultiPermanentChoice choice && aiPlayerId.equals(choice.playerId())
                && choice.context() instanceof MultiPermanentChoiceContext.EtbPlayerTargetGroup group) {
            List<UUID> plan = targetSelector.chooseMultiTargets(
                    gameData, group.pending().sourceCard(), aiPlayerId, group.pending().xValue());
            if (plan == null) {
                return false;
            }
            List<UUID> chosen = plan.stream()
                    .filter(id -> choice.validIds().contains(id) || choice.validPlayerIds().contains(id)
                            || choice.validCardIds().contains(id))
                    .limit(choice.maxCount())
                    .toList();
            send(() -> gameActions.answerInteraction(new InteractionAnswer.PermanentsChosen(chosen)));
            return true;
        }
        if (active instanceof PendingInteraction.MultiPermanentChoice choice && aiPlayerId.equals(choice.playerId())
                && choice.context() instanceof MultiPermanentChoiceContext.TriggerTargets group) {
            StackEntry trigger = group.pending().triggerRecord();
            List<UUID> validIds = new ArrayList<>(choice.validIds());
            validIds.addAll(choice.validPlayerIds());
            validIds.addAll(choice.validCardIds());
            // "Up to one target", or "up to N targets" (Expedition Raptor's support 2).
            List<UUID> plan = choice.maxCount() == 1 && group.minTargets() == 0
                    ? targetSelector.chooseOptionalTriggeredAbilityTarget(gameData, trigger.getCard(),
                            trigger.getEffectsToResolve(), validIds, aiPlayerId)
                    : targetSelector.chooseMultiTargets(gameData, trigger.getCard(), aiPlayerId, trigger.getXValue());
            if (plan == null) {
                return false;
            }
            List<UUID> chosen = plan.stream()
                    .filter(validIds::contains)
                    .distinct()
                    .limit(choice.maxCount())
                    .toList();
            if (chosen.size() < group.minTargets()) {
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
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        return landPlay.index() < 0 || landPlay.index() >= hand.size() ? Optional.empty()
                : Optional.of(hand.get(landPlay.index()));
    }

    /**
     * Plays the land {@code landPlay} names and checks the engine took it ({@link #castStarted}); a refusal can only be
     * a race with the state the play was chosen from, and is logged.
     *
     * @return true when the land was played
     */
    protected boolean playLand(GameData gameData, CastOption landPlay) {
        Card land = landOf(gameData, landPlay).orElse(null);
        if (land == null) {
            return false;
        }
        log.info("AI: Playing land {} from {} in game {}", land.getName(), landPlay.zone(), gameId);
        PlayCardRequest request = landPlay.zone() == Zone.HAND ? PlayCardRequest.forCard(landPlay.index()).build()
                : CastOptionRequests.of(landPlay);
        send(() -> gameActions.handlePlayCard(request));
        if (!castStarted(gameData, landPlay.zone(), landPlay.zoneOwnerId(), landPlay.cardId())) {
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
     * ({@link #legalHandCasts}), through the card's own face (or a modal double-faced card's back face, which the AI
     * casts as a mode): an Adventure, Omen or face-down cast alone doesn't count, as the AI casts only those faces.
     */
    protected Set<UUID> legalHandCastIds(GameData gameData, ManaPool pool) {
        Set<UUID> ids = new HashSet<>();
        for (CastOption option : legalHandCasts(gameData, pool)) {
            if (option.face() == CastOption.Face.FRONT || option.face() == CastOption.Face.BACK) {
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
        } else if (targetSelector.hasSeparateGraveyardTarget(spell)) {
            chosen = targetSelector.chooseSeparateGraveyardTargets(gameData, spell, playerId) != null;
        } else if (targetSelector.needsMultiTargetSelection(spell)) {
            chosen = targetSelector.chooseMultiTargets(gameData, spell, playerId) != null;
        } else {
            chosen = !EffectResolution.needsTarget(spell) && !spell.isAura()
                    || targetSelector.needsXScaledTargetSelection(gameData, spell)
                    || hasPermanentManaValueEqualsXTarget(spell) || hasPermanentManaValueAtMostXTarget(spell)
                    || targetSelector.chooseTarget(gameData, spell, playerId) != null;
        }
        return chosen && targetSelector.hasWorthwhileEtbTargets(gameData, spell, playerId);
    }

    /**
     * Begins {@code cast}, whose steps the engine asks one by one: {@code line} answers those the search decided, as far
     * as the steps offer its answers, and this AI's own judgement the others ({@link #answerZoneCastChoice}).
     *
     * @return true when the cast started; false when the engine refused it, which gives it up for this step
     */
    protected boolean beginZoneCast(GameData gameData, ZoneCast cast, List<SimulationAction> line) {
        Deque<SimulationAction.AnswerCastStep> answers = new ArrayDeque<>();
        for (SimulationAction action : line) {
            if (action instanceof SimulationAction.AnswerCastStep answer) {
                answers.add(answer);
            }
        }
        zoneCastInProgress = new ZoneCastInProgress(cast.option(), answers, gameData.stack.size());
        send(() -> gameActions.beginCast(cast.option()));
        return settleZoneCast(gameData);
    }

    /**
     * Ends the cast in progress once nothing is asked any more: it was cast, or it is back where it was, given up, and
     * isn't begun again in this step.
     *
     * @return false when it was given up
     */
    private boolean settleZoneCast(GameData gameData) {
        if (zoneCastInProgress == null || gameData.interaction.isAwaitingInput()) {
            return true;
        }
        CastOption option = zoneCastInProgress.option();
        // A copy of the card may be what is cast, the card staying where it is (a prepared spell).
        boolean onStack = gameData.stack.size() > zoneCastInProgress.stackSize();
        zoneCastInProgress = null;
        if (onStack || castStarted(gameData, option.zone(), option.zoneOwnerId(), option.cardId())) {
            return true;
        }
        StepOfTurn now = stepOfTurn(gameData);
        if (!now.equals(givenUpIn)) {
            givenUpZoneCasts.clear();
            givenUpIn = now;
        }
        givenUpZoneCasts.add(ZoneCastKey.of(option));
        log.info("AI: Gave up a cast from {} in game {}", option.zone(), gameId);
        return false;
    }

    /** Whether this AI gave up the cast {@code option} names in the current step. */
    protected boolean wasGivenUp(GameData gameData, CastOption option) {
        return stepOfTurn(gameData).equals(givenUpIn) && givenUpZoneCasts.contains(ZoneCastKey.of(option));
    }

    private static StepOfTurn stepOfTurn(GameData gameData) {
        return new StepOfTurn(gameData.turnNumber, gameData.currentStep);
    }

    /** Whether the active interaction asks a step of the cast from another zone this AI is making. */
    private boolean asksOwnZoneCast(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (zoneCastInProgress == null || active == null || !isAuthorizedFor(gameData, active)) {
            return false;
        }
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        return question != null && zoneCastInProgress.option().cardId().equals(question.cast().castCardId());
    }

    /**
     * Answers a step of the cast from another zone this AI is making: with the search's next answer when it is one for
     * this step that the step offers, else the modes and targets with the ones a cast from hand would plan. Returns
     * false, answering nothing, for any other step.
     */
    private boolean answerZoneCastChoice(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        InteractionAnswer answer = nextSearchedAnswer(question.step(), active);
        if (answer == null) {
            answer = plannedStepAnswer(gameData, question, active);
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
        Deque<SimulationAction.AnswerCastStep> line = zoneCastInProgress.line();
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

    private InteractionAnswer plannedStepAnswer(GameData gameData, StoppedCastQuestion question,
                                                PendingInteraction asked) {
        Card spell = question.spell(gameData);
        if (spell == null) {
            return null;
        }
        if (asked instanceof PendingInteraction.ColorChoice choice
                && choice.context() instanceof ChoiceContext.CastStepChoice step && step.step() == CastStep.MODES) {
            String mode = plannedMode(gameData, spell, choice, step);
            return mode == null ? null : new InteractionAnswer.ListOptionChosen(mode);
        }
        if (!CastStep.TARGETS.name().equals(question.step())) {
            return null;
        }
        if (asked instanceof PendingInteraction.PermanentChoice choice) {
            return plannedTargets(gameData, spell).stream().filter(choice.validIds()::contains).findFirst()
                    .map(InteractionAnswer.PermanentChosen::new).orElse(null);
        }
        if (asked instanceof PendingInteraction.MultiPermanentChoice choice
                && choice.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup group) {
            Set<UUID> offered = new HashSet<>();
            for (Collection<UUID> ids : Arrays.asList(choice.validIds(), choice.validPlayerIds(),
                    choice.validCardIds())) {
                if (ids != null) offered.addAll(ids);
            }
            List<UUID> targets = plannedTargets(gameData, spell).stream().filter(offered::contains).distinct()
                    .limit(choice.maxCount()).toList();
            return targets.isEmpty() || targets.size() < group.minTargets() ? null
                    : new InteractionAnswer.PermanentsChosen(targets);
        }
        return null;
    }

    /** The next of the modes {@link #prepareModalSpellCast} picks that isn't chosen yet, or to stop choosing. */
    private String plannedMode(GameData gameData, Card spell, PendingInteraction.ColorChoice choice,
                               ChoiceContext.CastStepChoice step) {
        ModalCastPlan plan = prepareModalSpellCast(gameData, spell);
        if (plan == null) {
            return null;
        }
        List<Integer> remaining = new ArrayList<>(findChooseOneEffect(spell).decodeModeIndices(plan.modeIndex()));
        step.chosenModes().forEach(remaining::remove);
        int next = remaining.isEmpty() ? ChoiceContext.CastStepChoice.FINISH_MODES : remaining.getFirst();
        return choice.keys().stream()
                .filter(key -> !choice.disabledOptions().contains(key) && Integer.valueOf(next).equals(
                        step.answers().get(key)))
                .findFirst().orElse(null);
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
        int taxPerCreature = castingCostService.getAttackPaymentPerCreature(gameData, actingPlayerId);
        List<ManaColor> phyrexianPayments = castingCostService.getPhyrexianAttackPaymentsPerCreature(
                gameData, actingPlayerId);
        if (attackerIndices.isEmpty()) {
            return dropLoneCantAttackAlone(gameData, attackerIndices);
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        boolean hasCreatureSpecificTax = battlefield != null && attackerIndices.stream()
                .filter(index -> index >= 0 && index < battlefield.size())
                .anyMatch(index -> gameQueryService.getCreatureAttackTax(gameData, battlefield.get(index)) > 0);
        if (taxPerCreature <= 0 && phyrexianPayments.isEmpty() && !hasCreatureSpecificTax) {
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
            long candidateGenericTax = totalGenericTax + taxPerCreature
                    + gameQueryService.getCreatureAttackTax(gameData, battlefield.get(attackerIndex));
            int candidateCount = capped.size() + 1;
            if (canAffordAttackTax(candidateCount, candidateGenericTax, phyrexianPayments,
                    virtualPool, totalMana, lifePaymentUnits)) {
                capped.add(attackerIndex);
                totalGenericTax = candidateGenericTax;
            }
        }
        capped = removeUnmetAttackRestrictions(gameData, capped);
        totalGenericTax = capped.stream()
                .mapToLong(index -> (long) taxPerCreature
                        + gameQueryService.getCreatureAttackTax(gameData, battlefield.get(index)))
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
        return assignments.stream().filter(kept::contains).toList();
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
                CombatHelper.getMaximumBlockers(gameQueryService, gameData, null));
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

            if (hasMustBlockIfAbleRequirement(gameData, blocker)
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
                CombatHelper.getMaximumBlockers(gameQueryService, gameData, null));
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

    private boolean hasMustBlockIfAbleRequirement(GameData gameData, Permanent blocker) {
        if (gameData.hasFloatingEffectOnPermanent(blocker.getId(), MustBlockEachCombatEffect.class)) {
            return true;
        }
        if (blocker.getCard().getStaticEffects().stream()
                .anyMatch(MustBlockEachCombatEffect.class::isInstance)
                || gameQueryService.hasAuraWithEffect(gameData, blocker, MustBlockEachCombatEffect.class)) {
            return true;
        }
        return gameQueryService.isNamedByMustBlockSet(gameData, blocker);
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
     * Returns true if the card can be cast right now. Legality comes from the engine's own
     * playability check ({@code GameActionAvailabilityService.isCardPlayable}: timing, permissions,
     * spell limits, affordability with every cost modifier and alternative-cost route, target
     * availability, legendary-sorcery rule) evaluated against the AI's virtual pool, so the
     * AI can never disagree with the server. On top of that, the AI plans ahead for cast-time
     * additional costs the playable check defers (sacrifice and graveyard-exile costs) and
     * skips spells whose X or modal choice would be pointless.
     */
    protected boolean isSpellCastable(GameData gameData, Card card, ManaPool virtualPool) {
        return canAffordSpell(gameData, card, virtualPool) && meetsCastPolicy(gameData, card, virtualPool);
    }

    /**
     * {@link #isSpellCastable(GameData, Card, ManaPool)} for a hand card, while the AI holds priority, with the
     * engine's own legality taken from {@code legalCastIds} ({@link #legalHandCastIds} for the same pool) instead of
     * asking it card by card. Only an X spell (worth casting at X of at least 1) still asks for the higher price, and a
     * card its hand cards could make cheaper ({@link #maximumHandExileReduction}) for the lower one.
     */
    protected boolean isSpellCastable(GameData gameData, Card card, ManaPool virtualPool, Set<UUID> legalCastIds) {
        int priceChange = affordabilityPriceChange(gameData, card);
        boolean affordable = priceChange < 0 ? canAffordSpell(gameData, card, virtualPool)
                : legalCastIds.contains(card.getId()) && (priceChange == 0
                        || canAffordSpell(gameData, card, virtualPool));
        return affordable && meetsCastPolicy(gameData, card, virtualPool);
    }

    /**
     * The AI's checks on a cast the engine allows: the main face's own cast condition, an alternative cost it can
     * encode, the non-mana additional costs, a useful X and modal spells with a valid mode.
     */
    private boolean meetsCastPolicy(GameData gameData, Card card, ManaPool virtualPool) {
        // The engine query also accepts a card through its Adventure or Omen face, but the AI only
        // casts the main face, so that face's own "cast this spell only if …" condition must hold
        // (Twice Upon a Time without two Doctors).
        if (card.getCastCondition() != null
                && !castingPermissionService.canCastWithCastCondition(gameData, aiPlayer.getId(), card)) {
            return false;
        }
        if (isUnsupportedAlternateHandOnlyRoute(gameData, card, virtualPool)) {
            return false;
        }
        // Non-mana additional costs (sacrifice / graveyard-exile) — the engine's single
        // satisfiability query, shared with the MCTS simulator so the two can never disagree.
        if (!castingCostService.canPayAdditionalSpellCosts(gameData, aiPlayer.getId(), card, virtualPool,
                Zone.HAND)) {
            return false;
        }
        // For X spells that exile creatures from graveyard, ensure at least 1 creature exists
        ManaCost cost = new ManaCost(gameData.baseManaCostOf(card));
        if (cost.hasX() && getMaxXForGraveyardRequirements(gameData, card) <= 0) {
            return false;
        }
        // "Discard X cards" (Abandon Hope): X = 0 is legal but does nothing, so require a spare card.
        if (cost.hasX() && getMaxXForDiscardCost(gameData, card) <= 0) {
            return false;
        }
        if (!hasValidRequiredGraveyardReturnTargets(gameData, card)) {
            return false;
        }
        // For modal spells, ensure at least one mode has valid targets
        if (!hasValidModalMode(gameData, card)) {
            return false;
        }
        return true;
    }

    /**
     * Checks if the card could be played with the given mana pool, using the engine's own
     * playability check (all cost modifiers and alternative-cost routes included).
     */
    protected boolean canAffordSpell(GameData gameData, Card card, ManaPool virtualPool) {
        return canAffordSpell(gameData, card, virtualPool, 0);
    }

    /**
     * Checks if the card could be played with the given mana pool and an extra generic cost
     * (such as targeting tax), using the engine's own playability check, less the most its hand cards could take off
     * the cost ({@link #maximumHandExileReduction}). AI policy on top of engine legality: an X spell is only worth
     * casting if X can be at least 1.
     */
    protected boolean canAffordSpell(GameData gameData, Card card, ManaPool virtualPool, int extraCost) {
        return actionAvailabilityService.isCardPlayable(gameData, aiPlayer.getId(), card, virtualPool,
                extraCost + affordabilityPriceChange(gameData, card));
    }

    /**
     * What the AI adds to a card's price when it judges whether it can afford it: one more for an X spell (X of at
     * least 1), less the most its hand cards could take off the cost ({@link #maximumHandExileReduction}).
     */
    private int affordabilityPriceChange(GameData gameData, Card card) {
        int minXPolicy = new ManaCost(gameData.baseManaCostOf(card)).hasX() ? 1 : 0;
        return minXPolicy - maximumHandExileReduction(gameData, card);
    }

    /**
     * Returns true when the engine found only an alternate hand cast that this AI cannot encode in
     * a regular play-card request. The AI pays a printed alternative cost that selects one card from
     * hand, and names a permanent's or a "next spell" permission's cost, paid with the spell's mana
     * ({@link #permanentAlternativeCostToName}), so a route through any other alternative cost the card
     * has (perpetual or granted, {@code GameQueryService.handAlternativeCosts}) is filtered out instead
     * of being sent as an ordinary mana cast.
     */
    private boolean isUnsupportedAlternateHandOnlyRoute(GameData gameData, Card card,
                                                         ManaPool virtualPool) {
        List<HandAlternativeCost> routes = gameQueryService.handAlternativeCosts(
                        gameData, aiPlayer.getId(), card, null).stream()
                .filter(cost -> castingCostService.canPayHandAlternativeCost(gameData, aiPlayer.getId(), card, cost))
                .toList();
        // A card with prototype may be affordable only prototyped, a cast this AI doesn't make.
        if (routes.isEmpty() && card.getCastingOption(PrototypeCast.class).isEmpty()
                || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, aiPlayer.getId(), card)
                || canPayPrintedManaCost(gameData, card, virtualPool, null, 0)) {
            return false;
        }
        return routes.stream().noneMatch(cost -> cost.paidAsManaPayment()
                || cost.isPrinted() && isAlternateHandCastSupportedByAi(cost.cast()));
    }

    /**
     * Checks the printed or selected modal mana cost against the AI's virtual pool. This is kept
     * separate from the engine playability query because that query also includes alternate costs.
     */
    private boolean canPayPrintedManaCost(GameData gameData, Card card, ManaPool virtualPool,
                                          Integer xValue, int targetingTax) {
        String manaCost = manaCostForSpell(gameData, card, xValue);
        if (manaCost == null) {
            return false;
        }
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        Integer paidX = paidXValue(card, xValue);
        int effectiveXValue = cost.hasX() ? (paidX != null ? paidX : 1) : 0;
        int costModifier = paidX == null
                ? castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                : castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card, paidX);
        costModifier += targetingTax;
        return canPayManaCostWithDelve(gameData, card, cost, virtualPool,
                cost.hasX() ? effectiveXValue : null, costModifier);
    }

    protected boolean hasDelveCost(Card card) {
        return card.getCastingCosts().stream().anyMatch(DelveCost.class::isInstance);
    }

    private boolean canPayManaCostWithDelve(GameData gameData, Card card, ManaCost cost,
                                            ManaPool pool, Integer xValue, int costModifier) {
        int effectiveXValue = cost.hasX() ? (xValue != null ? xValue : 0) : 0;
        int maximumDelveReduction = (hasDelveCost(card)
                ? castingCostService.maximumDelveReduction(
                        gameData, aiPlayer.getId(), card, effectiveXValue, costModifier)
                : 0) + maximumHandExileReduction(gameData, card);
        for (int delveReduction = 0; delveReduction <= maximumDelveReduction; delveReduction++) {
            if (canPayManaCostWithDelveReduction(
                    card, cost, pool, spellContext(gameData, pool, card, effectiveXValue), effectiveXValue,
                    costModifier, delveReduction)) {
                return true;
            }
        }
        return false;
    }

    private boolean canPayManaCostWithDelveReduction(Card card, ManaCost cost, ManaPool pool,
                                                      ManaSpendContext context, int xValue, int costModifier,
                                                      int delveReduction) {
        boolean canPay = cost.hasX()
                ? cost.canPay(pool, context, xValue, costModifier - delveReduction)
                : cost.canPay(pool, context, costModifier - delveReduction);
        return canPay
                && (!card.isRequiresCreatureMana()
                || cost.canPayCreatureOnly(pool, context, costModifier - delveReduction))
                && (!card.isRequiresBasicLandMana()
                || cost.canPayBasicLandOnly(pool, context, xValue, costModifier - delveReduction));
    }

    /** The AI's payment from {@code pool}, its pool or a copy of it, to cast {@code card} with X {@code xValue}. */
    protected ManaSpendContext spellContext(GameData gameData, ManaPool pool, Card card, int xValue) {
        return manaManager.contextFor(gameData, aiPlayer.getId(), pool, spellPaidFor(card, xValue));
    }

    /** Casting {@code card} unkicked with X {@code xValue}, or no X announced when {@code null}. */
    protected static ManaPaidFor.Spell spellPaidFor(Card card, Integer xValue) {
        return ManaPaidFor.Spell.of(card, false, xValue == null ? 0 : xValue);
    }

    /**
     * Returns whether an alternate hand cost should replace the printed mana cost for this cast.
     * The current request format carries the selected hand card in its discard index field. The
     * alternative cost still pays the spell's cost increases and the chosen targets'
     * {@code targetingTax} (CR 118.9d), from the pool and the mana the AI's untapped sources make.
     */
    protected boolean shouldUseAlternateHandCast(GameData gameData, Card card, Integer xValue,
                                                 int targetingTax) {
        AlternateHandCast alternate = card.getCastingOption(AlternateHandCast.class).orElse(null);
        if (alternate == null
                || !isAlternateHandCastSupportedByAi(alternate)
                || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, aiPlayer.getId(), card)) {
            return false;
        }
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        return castingCostService.canPayHandAlternativeCost(gameData, aiPlayer.getId(), card,
                HandAlternativeCost.printed(alternate), targetingTax, virtualPool, Zone.HAND)
                && !canPayPrintedManaCost(gameData, card, virtualPool, xValue, targetingTax);
    }

    /**
     * Taps mana sources for the generic mana the card's alternate hand cost, which has no mana
     * component, still pays: the spell's cost increases and the chosen targets'
     * {@code targetingTax} (CR 118.9d). Returns whether a mana ability opened a decision window.
     */
    private boolean tapManaForAlternateHandCast(GameData gameData, Card card, int targetingTax,
                                                Set<UUID> excludedPermanentIds) {
        int increase = castingCostService.handAlternativeCostWithoutManaIncrease(
                gameData, aiPlayer.getId(), card, 0, Zone.HAND, targetingTax);
        if (increase <= 0) {
            return false;
        }
        int stackSizeBeforePayment = gameData.stack.size();
        manaManager.tapLandsForCostExcluding(gameData, aiPlayer.getId(), new ManaCost("{0}"), increase,
                manaTapAction(), false, excludedPermanentIds, new ManaPaidFor.Spell(card));
        return paymentOpenedDecisionWindow(gameData, stackSizeBeforePayment);
    }

    /**
     * The alternate hand costs the AI encodes: one that exiles a single card from hand or reveals
     * one, with no mana component and no permanent to sacrifice, tap, return or take counters from.
     */
    private boolean isAlternateHandCastSupportedByAi(AlternateHandCast alternate) {
        ExileCardsFromHandCastingCost exileCost = alternate.getCost(ExileCardsFromHandCastingCost.class).orElse(null);
        RevealCardsFromHandCastingCost revealCost = alternate.getCost(RevealCardsFromHandCastingCost.class).orElse(null);
        if (exileCost == null && revealCost == null) {
            return false;
        }
        if (exileCost != null && (exileCost.count() != 1 || exileCost.manaValueEqualsX())) {
            return false;
        }
        return alternate.getCost(ManaCastingCost.class).isEmpty()
                && alternate.getCost(SacrificePermanentsCost.class).isEmpty()
                && alternate.getCost(TapUntappedPermanentsCost.class).isEmpty()
                && alternate.getCost(ReturnPermanentsCost.class).isEmpty()
                && alternate.getCost(RemoveCountersFromControlledCreaturesCastingCost.class).isEmpty();
    }

    /**
     * Checks the selected target against target-dependent costs after the AI has chosen its
     * target. The general playability check can only establish that some legal target enables a
     * cost reduction, so this closes the gap before mana or life is paid for the actual target.
     */
    protected boolean canAffordSelectedSpellTarget(GameData gameData, Card card, ManaPool virtualPool,
                                                    UUID targetId, List<UUID> targetIds,
                                                    int targetingTax, Integer xValue) {
        List<UUID> costReductionTargetIds = targetIds != null && !targetIds.isEmpty()
                ? targetIds
                : targetId != null ? List.of(targetId) : List.of();
        long additionalLifeCost = (long) card.getAdditionalLifeCostPerTarget()
                * costReductionTargetIds.size();
        if (additionalLifeCost > gameData.getLife(aiPlayer.getId())) {
            return false;
        }

        String selectedModeManaCost = selectedModalManaCost(card, xValue);
        if (gameData.baseManaCostOf(card) == null && selectedModeManaCost == null) {
            return true;
        }

        if (selectedModeManaCost != null) {
            if (castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, aiPlayer.getId(), card)) {
                return true;
            }
            int targetReduction = castingCostService.computeTargetBasedCostReduction(
                    gameData, aiPlayer.getId(), card, costReductionTargetIds);
            ManaCost validationCost = effectiveManaCost(gameData, card, selectedModeManaCost);
            Integer paidX = paidXValue(card, xValue);
            int costModifier = paidX == null
                    ? castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                    : castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card, paidX);
            costModifier += targetingTax - targetReduction;
            return canPayManaCostWithDelve(
                    gameData, card, validationCost, virtualPool, paidX, costModifier);
        }

        boolean hasTargetBasedCostReduction = castingCostService.hasTargetBasedCastCostReduction(card);
        boolean hasTargetBasedCostIncrease = castingCostService.hasTargetBasedCostIncrease(card);
        if (gameData.baseManaCostOf(card) == null
                || !hasTargetBasedCostReduction && !hasTargetBasedCostIncrease) {
            return true;
        }

        int targetReduction = castingCostService.computeTargetBasedCostReduction(
                gameData, aiPlayer.getId(), card, costReductionTargetIds);
        if (!hasTargetBasedCostIncrease && targetReduction > 0) {
            return true;
        }

        ManaCost validationCost = effectiveManaCost(gameData, card, gameData.baseManaCostOf(card));
        Integer paidX = paidXValue(card, xValue);
        int costModifier = paidX == null
                ? castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                : castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card, paidX);
        return canPayManaCostWithDelve(
                gameData, card, validationCost, virtualPool, paidX,
                costModifier + targetingTax - targetReduction);
    }

    /**
     * Computes the net target-dependent cost modifier for a spell's chosen target(s).
     * This includes battlefield taxes and reductions, costs carried by the spell itself,
     * and costs carried by a targeted spell on the stack.
     */
    protected int computeTargetingTax(GameData gameData, Card card, UUID targetId,
                                      List<UUID> multiTargetIds) {
        return castingCostService.getTargetingSpellCostModifier(
                gameData, aiPlayer.getId(), card, targetId, multiTargetIds)
                + castingCostService.getTargetingStackEntryTax(gameData, targetId, multiTargetIds);
    }

    /**
     * Chooses a hand card for a spell's single discard or reveal additional cost — the one {@link #costPlanner} values least
     * among the engine's candidates — or for a supported alternate hand casting cost. Returns null when neither route
     * is available.
     */
    protected Integer chooseDiscardCostIndex(GameData gameData, Card card, int spellCardIndex,
                                             Integer xValue, int targetingTax) {
        DiscardCardTypeCost fixedCost = findDiscardCardTypeCost(card);
        if (fixedCost != null && fixedCost.count() > 1) {
            return null;
        }
        List<Integer> valid = castingCostService.validDiscardCostIndices(gameData, aiPlayer.getId(), card);
        if (valid != null) {
            List<Integer> chosen = valid.isEmpty() ? null : planCostCardIndices(gameData, card, xValue,
                    (part, cost) -> (part.action() == CostAction.DISCARD || part.action() == CostAction.REVEAL)
                            && part.maximum() == 1, part -> part);
            return chosen == null || chosen.isEmpty() ? null : chosen.getFirst();
        }
        if (!shouldUseAlternateHandCast(gameData, card, xValue, targetingTax)) {
            return null;
        }
        return findAlternateHandCastCardIndex(gameData, card, spellCardIndex);
    }

    private Integer findAlternateHandCastCardIndex(GameData gameData, Card card, int spellCardIndex) {
        AlternateHandCast alternate = card.getCastingOption(AlternateHandCast.class).orElse(null);
        if (alternate == null) {
            return null;
        }
        ExileCardsFromHandCastingCost exileCost = alternate.getCost(ExileCardsFromHandCastingCost.class).orElse(null);
        RevealCardsFromHandCastingCost revealCost = alternate.getCost(RevealCardsFromHandCastingCost.class).orElse(null);
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        for (int i = 0; i < hand.size(); i++) {
            Card candidate = hand.get(i);
            if (i == spellCardIndex || candidate.getId().equals(card.getId())) {
                continue;
            }
            if (exileCost != null
                    && (exileCost.predicate() == null
                    || !predicateEvaluationService.matchesCardPredicate(candidate, exileCost.predicate(), candidate.getId(), gameData))) {
                continue;
            }
            if (revealCost != null
                    && (revealCost.predicate() == null
                    || !predicateEvaluationService.matchesCardPredicate(candidate, revealCost.predicate(), candidate.getId(), gameData))) {
                continue;
            }
            return i;
        }
        return null;
    }

    /**
     * Selects the object {@code card}'s behold-and-exile cost ({@link BeholdAndExileCost}) or "choose a creature you
     * control or reveal a creature card from your hand" cost takes, or beholds for a "behold a [subtype] or pay {N}"
     * one: the one {@link #costPlanner} picks among the engine's candidates. Returns an empty selection when the card
     * has no such cost, or mana pays it instead ({@link #additionalManaSide}), or null when it cannot be paid.
     */
    protected BeholdSelection selectBeholdCost(GameData gameData, Card card) {
        if (card.getCastingCosts().stream().noneMatch(AiDecisionEngine::beholds)) {
            return new BeholdSelection(null, null);
        }
        CostCandidates part = costCandidatesFor(gameData, card, AiDecisionEngine::beholds);
        if (card.getCastingCosts().stream().anyMatch(AiDecisionEngine::beholdsInsteadOfMana)) {
            if (part == null || part.available() == 0) {
                return new BeholdSelection(null, null);
            }
            part = taking(part, 1);
        }
        List<UUID> chosen = part == null ? null : costPlanner().choose(gameData, aiPlayer.getId(), card, part);
        if (chosen == null || chosen.isEmpty()) {
            return null;
        }
        UUID chosenId = chosen.getFirst();
        if (part.permanents().contains(chosenId)) {
            return new BeholdSelection(chosenId, null);
        }
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(chosenId)) {
                return new BeholdSelection(null, i);
            }
        }
        return null;
    }

    private static boolean beholds(Object cost) {
        return cost instanceof BeholdAndExileCost || cost instanceof ChooseCreatureOrRevealCreatureCardCost
                || beholdsInsteadOfMana(cost);
    }

    /** Whether {@code cost} is "behold a [subtype] or pay {N}". */
    private static boolean beholdsInsteadOfMana(Object cost) {
        return cost instanceof BeholdCost behold && behold.alternativeManaCost() != null;
    }

    /**
     * The candidates the engine offers for the first cost of the AI's cast of {@code card} whose cost record
     * {@code which} accepts ({@link AiCostPlanner#costRecord}). Null when no such cost is offered.
     */
    private CostCandidates costCandidatesFor(GameData gameData, Card card, Predicate<Object> which) {
        UUID playerId = aiPlayer.getId();
        AiCostPlanner planner = costPlanner();
        for (CostCandidates part : castingCostService.costCandidates(gameData, playerId, card.getId(),
                new CastCosts.CastChoices(null, null, false, false), 0)) {
            if (which.test(planner.costRecord(gameData, playerId, card, part.key()))) {
                return part;
            }
        }
        return null;
    }

    /** The single-object selection fields carried by a regular spell cast request. */
    protected record BeholdSelection(UUID permanentId, Integer handCardIndex) {

        /** The behold payment naming this selection's permanent and hand card, keyed to the behold part of {@code parts}. */
        CostPayment payment(List<CastCosts.PayableCost> parts) {
            CastCosts.AdditionalSlot slot = CastCosts.additionalKey(parts, CastCosts.AdditionalSlot.BEHOLD) != null
                    ? CastCosts.AdditionalSlot.BEHOLD : CastCosts.AdditionalSlot.BEHOLD_SELECTION;
            return CastCosts.additionalPayment(parts, slot,
                    permanentId == null ? List.of() : List.of(permanentId),
                    handCardIndex == null ? List.of() : List.of(handCardIndex), List.of());
        }
    }


    /** The optional creatures and generic reduction selected for a spell's alternate cost. */
    protected record CostReductionPlan(List<UUID> permanentIds, int reduction) {
        protected CostReductionPlan {
            permanentIds = permanentIds == null ? List.of() : List.copyOf(permanentIds);
        }

        protected static CostReductionPlan none() {
            return new CostReductionPlan(List.of(), 0);
        }
    }

    private record CollectEvidenceCastPlan(UUID targetId, List<UUID> targetIds,
                                           List<Integer> graveyardCardIndices) {
    }

    private CollectEvidenceCastPlan planCollectEvidenceCast(GameData gameData, Card card,
                                                            UUID targetId, List<UUID> targetIds,
                                                            List<Integer> existingGraveyardCardIndices) {
        CollectEvidenceCost cost = card.getCastingCosts().stream()
                .filter(CollectEvidenceCost.class::isInstance)
                .map(CollectEvidenceCost.class::cast)
                .findFirst()
                .orElse(null);
        if (cost == null || cost.optional()) {
            return new CollectEvidenceCastPlan(targetId, targetIds, existingGraveyardCardIndices);
        }

        List<UUID> plannedTargetIds = targetIds == null ? null : new ArrayList<>(targetIds);
        UUID plannedTargetId = targetId;
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(aiPlayer.getId(), List.of());
        int availableManaValue = graveyard.stream().mapToInt(gameData::manaValueOf).sum();
        int requiredManaValue = castingCostService.resolveCollectEvidenceMinimumManaValue(
                gameData, cost, plannedTargetId, plannedTargetIds);
        boolean mayChooseFewerTargets = card.getMinTargets() == 0 && !card.isAura();

        while (cost.usesTargetManaValue() && requiredManaValue > availableManaValue
                && mayChooseFewerTargets) {
            if (plannedTargetIds != null && !plannedTargetIds.isEmpty()) {
                plannedTargetIds.removeLast();
            } else if (plannedTargetId != null) {
                plannedTargetId = null;
            } else {
                break;
            }
            requiredManaValue = castingCostService.resolveCollectEvidenceMinimumManaValue(
                    gameData, cost, plannedTargetId, plannedTargetIds);
        }

        int total = requiredManaValue;
        List<Integer> evidenceIndices = total == 0 ? List.of() : planCostCardIndices(gameData, card, null,
                (part, record) -> record instanceof CollectEvidenceCost,
                part -> new CostCandidates(part.key(), part.action(), part.permanents(), part.cards(),
                        part.cardZone(), part.exiledCards(), part.creatureTypes(), 1, part.maximum(),
                        part.minimumTotalPower(), total, part.prompt()));
        return new CollectEvidenceCastPlan(
                plannedTargetId, plannedTargetIds,
                evidenceIndices != null ? evidenceIndices : List.of());
    }

    /**
     * Everything an AI decided before paying for a hand or command-zone cast: the card, its hand position (and the
     * other player's hand it is cast from, for Sen Triplets; null for the AI's own hand), its targets, X (or the mode
     * index of a modal spell), divided damage, the payments of the costs that take one permanent of its own, named
     * before its mana is paid ({@link #namedBeforeMana}), the graveyard cards to exile (including delve), the behold
     * selection, the generic mana its targets add (plus the commander tax of a cast from the command zone) and whether
     * it is cast from the AI's command zone ({@code commandCast}; its hand position is then unused). Built by
     * {@link #buildSpellCastingPlan} / {@link #buildCommanderCastingPlan}; paid and sent by {@link #executeSpellCast} /
     * {@link #sendPlannedCast}.
     */
    protected record SpellCastingPlan(
            int handIndex,
            UUID handOwnerId,
            Card card,
            UUID targetId,
            List<UUID> multiTargetIds,
            Integer xValue,
            Map<UUID, Integer> damageAssignments,
            List<CostPayment> costPayments,
            List<Integer> exileGraveyardCardIndices,
            BeholdSelection beholdSelection,
            int targetingTax,
            boolean commandCast
    ) {

        protected SpellCastingPlan {
            costPayments = costPayments == null ? List.of() : List.copyOf(costPayments);
        }

        /** A plan for a cast from a hand. */
        protected SpellCastingPlan(int handIndex, UUID handOwnerId, Card card, UUID targetId,
                                   List<UUID> multiTargetIds, Integer xValue, Map<UUID, Integer> damageAssignments,
                                   List<CostPayment> costPayments, List<Integer> exileGraveyardCardIndices,
                                   BeholdSelection beholdSelection, int targetingTax) {
            this(handIndex, handOwnerId, card, targetId, multiTargetIds, xValue, damageAssignments, costPayments,
                    exileGraveyardCardIndices, beholdSelection, targetingTax, false);
        }

        /** This plan aimed at {@code newTargetId}, with the targeting tax that target adds. */
        protected SpellCastingPlan retargeted(UUID newTargetId, int newTargetingTax) {
            return new SpellCastingPlan(handIndex, handOwnerId, card, newTargetId, multiTargetIds, xValue,
                    damageAssignments, costPayments, exileGraveyardCardIndices, beholdSelection,
                    newTargetingTax, commandCast);
        }

        /** The zone the plan's card is cast from: the AI's command zone or a hand. */
        protected Zone zone() {
            return commandCast ? Zone.COMMAND : Zone.HAND;
        }
    }

    /**
     * The mana side of a planned cast: how many generic mana delve and a hand exile cost pay, the creatures sacrificed (or rid of
     * counters) for the spell's cost reduction — null when that reduction can't be paid — and the permanents the
     * mana payment must leave untapped because the cast names them. {@code manaPayable} is whether the rest of the
     * cost can then be paid with mana.
     */
    protected record CastPayment(int delveReduction, CostReductionPlan costReduction,
                                 Set<UUID> reservedPermanentIds, boolean manaPayable) {

        /** Whether the planned cast can be paid: its cost reduction is payable and the mana is there. */
        protected boolean payable() {
            return costReduction != null && manaPayable;
        }
    }

    /** What {@link #sendPlannedCast} did with a plan. */
    protected enum CastOutcome {
        /** Nothing was sent: the plan's costs could not be paid (mana may already be tapped). */
        NOT_SENT,
        /** Tapping mana opened a decision window; the cast resumes once it is answered. */
        PAUSED,
        /** The cast request was sent; whether the engine took it is for the caller to check. */
        SENT
    }

    /** {@link #buildSpellCastingPlan(GameData, UUID, int, UUID, boolean)} for a card in the AI's own hand. */
    protected SpellCastingPlan buildSpellCastingPlan(GameData gameData, int handIndex,
                                                     UUID initialTargetId, boolean checkSpellTarget) {
        return buildSpellCastingPlan(gameData, null, handIndex, initialTargetId, checkSpellTarget);
    }

    /**
     * Plans the cast of the card at {@code handIndex} of {@code handOwnerId}'s hand — another player's hand the AI
     * may cast from (Sen Triplets) — or of the AI's own hand when {@code handOwnerId} is null: the mode of a modal
     * spell, divided damage, targets, the targeting tax, the single sacrifice, graveyard exile and delve, the behold
     * selection and X.
     *
     * @param initialTargetId  pre-selected target (e.g. from MCTS or forced targeting), may be null
     * @param checkSpellTarget whether a spell that targets a spell on the stack picks that target here
     * @return the plan, or null if any required step fails
     */
    protected SpellCastingPlan buildSpellCastingPlan(GameData gameData, UUID handOwnerId, int handIndex,
                                                     UUID initialTargetId, boolean checkSpellTarget) {
        List<Card> hand = gameData.playerHands.get(handOwnerId != null ? handOwnerId : aiPlayer.getId());
        if (hand == null || handIndex < 0 || handIndex >= hand.size()) return null;
        return planCast(gameData, hand.get(handIndex), handIndex, handOwnerId, false, initialTargetId,
                checkSpellTarget);
    }

    /**
     * Plans the cast of {@code commander} from the AI's command zone as {@link #buildSpellCastingPlan} plans a hand
     * cast, its commander tax paid as generic mana on top of what its targets add.
     *
     * @return the plan, or null if any required step fails
     */
    protected SpellCastingPlan buildCommanderCastingPlan(GameData gameData, Card commander) {
        return planCast(gameData, commander, 0, null, true, null, false);
    }

    private SpellCastingPlan planCast(GameData gameData, Card card, int handIndex, UUID handOwnerId,
                                      boolean commandCast, UUID initialTargetId, boolean checkSpellTarget) {
        int commanderTax = commandCast ? gameData.commanderTaxByCardId.getOrDefault(card.getId(), 0) : 0;
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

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
        } else if (modalPlan == null && targetSelector.hasSeparateGraveyardTarget(card)) {
            AiTargetSelector.SpellTargetSelection selection = targetSelector.chooseSeparateGraveyardTargets(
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
                && !hasPermanentManaValueEqualsXTarget(card)
                && !hasPermanentManaValueAtMostXTarget(card)) {
            targetId = targetSelector.chooseTarget(gameData, card, aiPlayer.getId());
            if (targetId == null) return null;
        }
        if (modalPlan == null && !targetSelector.hasWorthwhileEtbTargets(gameData, card, aiPlayer.getId())) {
            return null;
        }

        int targetingTax = computeTargetingTax(gameData, card, targetId, multiTargetIds);
        if (targetingTax > 0 && !castingCostService.hasTargetBasedCostIncrease(card)
                && !(commandCast ? actionAvailabilityService.isCardPlayableFrom(gameData, aiPlayer.getId(), card,
                        Zone.COMMAND, aiPlayer.getId(), virtualPool, targetingTax)
                        : canAffordSpell(gameData, card, virtualPool, targetingTax))) {
            return null;
        }
        targetingTax += commanderTax;

        List<CostPayment> costPayments = planPermanentCostPayments(gameData, card, null,
                AiDecisionEngine::namedBeforeMana, new HashSet<>());
        if (costPayments == null) {
            return null;
        }

        List<Integer> exileGraveyardCardIndices = null;
        ExileCardsFromGraveyardCost exileXCost = findExileXGraveyardCost(card);
        if (exileXCost != null) {
            exileGraveyardCardIndices = selectExileXGraveyardIndices(gameData, card, exileXCost);
        } else if (findExileNGraveyardCost(card) != null) {
            exileGraveyardCardIndices = selectNGraveyardIndicesToExile(
                    gameData, card, findExileNGraveyardCost(card));
        }

        BeholdSelection beholdSelection = selectBeholdCost(gameData, card);
        if (beholdSelection == null) {
            return null;
        }

        ManaCost castCost = gameData.manaCostOf(card);
        Integer xValue = modalPlan != null ? modalPlan.modeIndex() : null;
        // X may grow by what the hand cards a hand exile cost takes off; only as many as X needs are exiled.
        int costModifier = castingCostService.getCastCostModifier(
                gameData, aiPlayer.getId(), card) + targetingTax - maximumHandExileReduction(gameData, card);
        if (castCost.hasX() && xValue == null) {
            if (hasPermanentManaValueEqualsXTarget(card) || hasPermanentManaValueAtMostXTarget(card)) {
                // X is constrained by the target permanent's mana value; use max affordable X
                // (not smartX which clamps to toughness) and co-select target + X.
                int maxX = manaManager.calculateMaxAffordableX(gameData, aiPlayer.getId(), card, virtualPool, costModifier);
                maxX = manaManager.clampByXValueCap(gameData, aiPlayer.getId(), card, maxX);
                maxX = Math.min(maxX, getMaxXForGraveyardRequirements(gameData, card, targetId));
                maxX = Math.min(maxX, getMaxXForDiscardCost(gameData, card));
                if (maxX <= 0) return null;
                List<Permanent> validTargets =
                        targetSelector.findValidPermanentTargetsForManaValueX(
                                gameData, card, aiPlayer.getId(), maxX);
                if (validTargets.isEmpty()) return null;
                Permanent chosen = validTargets.stream()
                        .max(Comparator.comparingInt(p -> gameQueryService.getPermanentManaValue(gameData, p)))
                        .orElse(validTargets.getFirst());
                targetId = chosen.getId();
                xValue = hasPermanentManaValueEqualsXTarget(card)
                        ? gameQueryService.getPermanentManaValue(gameData, chosen)
                        : Math.max(1, gameQueryService.getPermanentManaValue(gameData, chosen));
            } else {
                int smartX = manaManager.calculateSmartX(
                        gameData, aiPlayer.getId(), card, targetId, virtualPool, costModifier);
                smartX = Math.min(smartX, getMaxXForGraveyardRequirements(gameData, card, targetId));
                smartX = Math.min(smartX, getMaxXForDiscardCost(gameData, card));
                smartX = fitXToCastingRestrictions(gameData, card, smartX);
                if (smartX <= 0) return null;
                xValue = smartX;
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
            targetingTax = computeTargetingTax(gameData, card, null, multiTargetIds) + commanderTax;
        } else if (xValue != null && targetSelector.hasOnlyGroupedGraveyardTargets(card)) {
            multiTargetIds = targetSelector.chooseMultiTargets(
                    gameData, card, aiPlayer.getId(), xValue);
            if (multiTargetIds == null) {
                return null;
            }
        }

        if (exileXCost != null && castCost.hasX() && modalPlan == null) {
            exileGraveyardCardIndices = selectExileXGraveyardIndices(gameData, card, exileXCost, xValue);
            if (exileGraveyardCardIndices == null) {
                return null;
            }
        }

        if (hasDelveCost(card)) {
            exileGraveyardCardIndices = selectDelveGraveyardIndices(gameData, card, xValue, targetingTax);
            if (exileGraveyardCardIndices == null) {
                return null;
            }
        }

        List<Integer> handExileIndices = selectHandExileIndices(gameData, card, xValue, targetingTax);
        if (handExileIndices == null) {
            return null;
        }
        if (!handExileIndices.isEmpty()) {
            costPayments = new ArrayList<>(costPayments);
            costPayments.add(CostPayment.handCards(handExileKey(gameData, card), handExileIndices));
        }

        if (!canAffordSelectedSpellTarget(
                gameData, card, virtualPool, targetId, multiTargetIds, targetingTax, xValue)) {
            return null;
        }

        return new SpellCastingPlan(handIndex, handOwnerId, card, targetId, multiTargetIds, xValue,
                damageAssignments, costPayments, exileGraveyardCardIndices,
                beholdSelection, targetingTax, commandCast);
    }

    /**
     * Works out how a planned cast is paid: delve's share, the cost-reduction sacrifices chosen against a fresh
     * virtual mana pool, the permanents the payment must not tap, and whether the remaining mana can be paid.
     */
    protected CastPayment planCastPayment(GameData gameData, SpellCastingPlan plan) {
        int delveReduction = (hasDelveCost(plan.card()) && plan.exileGraveyardCardIndices() != null
                ? plan.exileGraveyardCardIndices().size() : 0) + plannedHandExileReduction(gameData, plan);
        CostReductionPlan costReductionPlan = selectCostReductionPlan(
                gameData, plan.card(), plan.xValue(), plan.targetingTax(), delveReduction,
                manaManager.buildVirtualManaPool(gameData, aiPlayer.getId()));
        if (costReductionPlan == null) {
            return new CastPayment(delveReduction, null, Set.of(), false);
        }
        Set<UUID> reservedPaymentPermanentIds = reservedSpellPaymentPermanentIds(
                plan.card(), plan.targetId(), plan.multiTargetIds(), plan.damageAssignments(),
                plan.costPayments(), plan.beholdSelection(), costReductionPlan);
        boolean manaPayable = canPayManaForSpell(gameData, plan.card(), plan.xValue(), plan.targetingTax(),
                delveReduction, costReductionPlan.reduction(), reservedPaymentPermanentIds);
        return new CastPayment(delveReduction, costReductionPlan, reservedPaymentPermanentIds, manaPayable);
    }

    /**
     * Taps mana for a planned cast paid as {@code payment} says.
     *
     * @return true when tapping opened a decision window, so the cast must wait until it is answered
     */
    protected boolean tapManaForPlan(GameData gameData, SpellCastingPlan plan, CastPayment payment) {
        return tapManaForSpell(gameData, plan.card(), plan.xValue(), plan.targetingTax(), payment.delveReduction(),
                payment.costReduction().reduction(), payment.reservedPermanentIds());
    }

    /**
     * Pays for a planned cast and sends it: picks the cost reduction, taps mana, names the remaining cost objects
     * and sends the cast request. The permanents its other costs take are chosen after the mana is tapped, so none
     * the mana payment sacrificed is named: with {@code prefillCostObjects} every such cost, convoke creatures and the
     * discard costs; without it — the burn-to-face path — only the sacrifice a permanent imposes on the spell.
     */
    protected CastOutcome sendPlannedCast(GameData gameData, SpellCastingPlan plan, boolean prefillCostObjects) {
        CastPayment payment = planCastPayment(gameData, plan);
        if (!payment.payable()) {
            return CastOutcome.NOT_SENT;
        }
        if (tapManaForPlan(gameData, plan, payment)) {
            return CastOutcome.PAUSED;
        }
        PlayCardRequest request;
        if (prefillCostObjects) {
            List<UUID> convokeCreatureIds = selectConvokeCreatureIds(
                    gameData, plan.card(), plan.xValue(), plan.targetingTax(), payment.delveReduction());
            if (convokeCreatureIds == null) {
                return CastOutcome.NOT_SENT;
            }
            // A spell cast from another player's hand or the command zone isn't in the AI's own hand, so no own-hand
            // index is excluded from its discard costs.
            int handCostIndex = plan.handOwnerId() != null || plan.commandCast() ? -1 : plan.handIndex();
            Integer discardHandCardIndex = chooseDiscardCostIndex(
                    gameData, plan.card(), handCostIndex, plan.xValue(), plan.targetingTax());
            List<Integer> discardHandCardIndices = chooseDiscardCostIndices(
                    gameData, plan.card(), plan.xValue() != null ? plan.xValue() : 0);
            List<CostPayment> afterManaPayments = planPermanentCostPayments(gameData, plan.card(), plan.xValue(),
                    part -> !namedBeforeMana(part), plannedPermanentIds(plan));
            if (afterManaPayments == null) {
                return CastOutcome.NOT_SENT;
            }
            request = buildSpellPlayCardRequest(gameData, plan, convokeCreatureIds,
                    payment.costReduction().permanentIds(), discardHandCardIndex, discardHandCardIndices,
                    afterManaPayments);
        } else {
            List<CostPayment> imposedPayments = planPermanentCostPayments(gameData, plan.card(), plan.xValue(),
                    AiDecisionEngine::imposed, plannedPermanentIds(plan));
            if (imposedPayments == null) {
                return CastOutcome.NOT_SENT;
            }
            request = buildSpellPlayCardRequest(gameData, plan, null, payment.costReduction().permanentIds(),
                    null, null, imposedPayments);
        }
        send(() -> gameActions.handlePlayCard(request));
        return CastOutcome.SENT;
    }

    /** The permanents {@code plan}'s cost payments already name. */
    private static Set<UUID> plannedPermanentIds(SpellCastingPlan plan) {
        Set<UUID> named = new HashSet<>();
        plan.costPayments().forEach(payment -> named.addAll(payment.permanentIds()));
        return named;
    }

    /**
     * Pays for and sends a planned cast ({@link #sendPlannedCast} naming every cost object), then checks the
     * engine took it, logging a silent failure under {@code logLabel}.
     *
     * @return true if the spell was cast or a mana ability opened a decision window
     */
    protected boolean executeSpellCast(GameData gameData, SpellCastingPlan plan, String logLabel) {
        CastOutcome outcome = sendPlannedCast(gameData, plan, true);
        if (outcome != CastOutcome.SENT) {
            return outcome == CastOutcome.PAUSED;
        }
        if (!plannedCastStarted(gameData, plan)) {
            ManaPool actualPool = gameData.playerManaPools.get(aiPlayer.getId());
            log.warn("{}: PlayCard failed silently in game {}. Card='{}' index={} step={} isActive={} stackEmpty={} pool={} priorityPassed={}",
                    logLabel, gameId, plan.card().getName(), plan.handIndex(),
                    gameData.currentStep, aiPlayer.getId().equals(gameData.activePlayerId),
                    gameData.stack.isEmpty(), actualPool != null ? actualPool.toMap() : "null",
                    gameData.priorityPassedBy);
            return false;
        }
        return true;
    }

    /** {@link #castStarted} for the cast {@code plan} sent, from the zone it names. */
    protected boolean plannedCastStarted(GameData gameData, SpellCastingPlan plan) {
        UUID ownerId = plan.handOwnerId() != null && !plan.commandCast() ? plan.handOwnerId() : aiPlayer.getId();
        return castStarted(gameData, plan.zone(), ownerId, plan.card().getId());
    }

    /**
     * {@link #buildSpellPlayCardRequest(GameData, Card, int, Integer, UUID, Map, List, List, List, List, List,
     * Integer, List, BeholdSelection)} for a planned cast, paying its cost payments and {@code afterManaPayments},
     * those chosen once its mana was tapped, and naming the plan's hand owner when it is cast from another player's
     * hand.
     */
    protected PlayCardRequest buildSpellPlayCardRequest(
            GameData gameData,
            SpellCastingPlan plan,
            List<UUID> convokeCreatureIds,
            List<UUID> costReductionPermanentIds,
            Integer discardHandCardIndex,
            List<Integer> discardHandCardIndices,
            List<CostPayment> afterManaPayments) {
        List<CostPayment> costPayments = new ArrayList<>(plan.costPayments());
        costPayments.addAll(afterManaPayments);
        PlayCardRequest request = buildSpellPlayCardRequest(gameData, plan.card(), plan.handIndex(), plan.xValue(),
                plan.targetId(), plan.damageAssignments(), plan.multiTargetIds(), convokeCreatureIds,
                costReductionPermanentIds, costPayments, plan.exileGraveyardCardIndices(),
                discardHandCardIndex, discardHandCardIndices, plan.beholdSelection());
        if (plan.commandCast()) {
            return request.withCommandSource(plan.card().getId());
        }
        return plan.handOwnerId() != null ? request.withHandOwner(plan.handOwnerId()) : request;
    }

    /**
     * Builds the common spell cast request, including selected objects for behold and additional costs.
     * The other additional-cost fields mirror the request shape used by all AI spell paths. {@code costPayments} pay
     * the costs that take permanents, each keyed to its cost ({@link #planPermanentCostPayments}).
     * {@code costReductionPermanentIds} are those sacrificed or rid of counters to reduce the spell's cost. A {@code discardHandCardIndex}
     * for a card with no discard cost of its own is the card its printed alternative cost exiles or reveals from hand
     * ({@link #chooseDiscardCostIndex}): the request then names that alternative cost and keys the card to its part.
     */
    protected PlayCardRequest buildSpellPlayCardRequest(
            GameData gameData,
            Card card,
            int cardIndex,
            Integer xValue,
            UUID targetId,
            Map<UUID, Integer> damageAssignments,
            List<UUID> targetIds,
            List<UUID> convokeCreatureIds,
            List<UUID> costReductionPermanentIds,
            List<CostPayment> costPayments,
            List<Integer> exileGraveyardCardIndices,
            Integer discardHandCardIndex,
            List<Integer> discardHandCardIndices,
            BeholdSelection beholdSelection) {
        BeholdSelection selection = beholdSelection != null
                ? beholdSelection
                : new BeholdSelection(null, null);
        Integer effectiveXValue = xValue;
        if (card.hasXScaledTargets()
                && card.getCastingCosts().stream()
                .anyMatch(RepeatableAdditionalManaCost.class::isInstance)) {
            // This request does not submit repeatable payments, so use the base target count.
            effectiveXValue = 1;
        }
        CardSubtype chosenAdditionalCostCreatureType = chooseAdditionalCostCreatureType(gameData, card);
        CollectEvidenceCastPlan collectEvidencePlan = planCollectEvidenceCast(
                gameData, card, targetId, targetIds, exileGraveyardCardIndices);
        CardSubtype chosenCreatureType = chooseCastTimeCreatureType(
                gameData, card, collectEvidencePlan.targetId(), collectEvidencePlan.targetIds());
        UUID chosenAdditionalCostObjectId = chooseAdditionalCostObject(gameData, card);
        CostKey alternativeHandCardKey = discardHandCardIndex == null ? null
                : alternativeCostHandCardKey(gameData, card);
        boolean reducesCost = costReductionPermanentIds != null && !costReductionPermanentIds.isEmpty();
        List<CastCosts.PayableCost> parts = castingCostService.additionalCostParts(gameData, aiPlayer.getId(), card);
        PlayCardRequest.Builder request = PlayCardRequest.forCard(cardIndex);
        lifeForManaReductionKeys(gameData, card, parts).forEach(request::announce);
        (costPayments == null ? List.<CostPayment>of() : costPayments).forEach(request::pay);
        return request.xValue(effectiveXValue)
                .targetId(collectEvidencePlan.targetId()).damageAssignments(damageAssignments)
                .targetIds(collectEvidencePlan.targetIds()).convokeCreatureIds(convokeCreatureIds)
                .beholdCreatureType(chosenAdditionalCostCreatureType == null ? null
                        : chosenAdditionalCostCreatureType.name())
                .chosenCreatureType(chosenCreatureType == null ? null : chosenCreatureType.name())
                .chosenAdditionalCostObjectId(chosenAdditionalCostObjectId)
                .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.PERMANENTS, costReductionPermanentIds,
                        List.of(), List.of()))
                .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.GRAVEYARD_CARDS, List.of(), List.of(),
                        collectEvidencePlan.graveyardCardIndices()))
                .pay(alternativeHandCardKey != null
                        ? CostPayment.handCard(alternativeHandCardKey, discardHandCardIndex)
                        : CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.HAND_CARD, List.of(),
                                discardHandCardIndex == null ? List.of() : List.of(discardHandCardIndex), List.of()))
                .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.HAND_CARDS, List.of(), discardHandCardIndices,
                        List.of()))
                .pay(selection.payment(parts))
                .build()
                .withModalXValue(announcedModalXValue(card, xValue))
                .withAlternativeCostId(alternativeHandCardKey != null ? HandAlternativeCost.PRINTED_ID
                        : discardHandCardIndex == null && !reducesCost
                        ? permanentAlternativeCostToName(gameData, card, xValue) : null);
    }

    /**
     * The key of the part of {@code card}'s printed alternative cost that exiles or reveals the hand card
     * {@link #chooseDiscardCostIndex} chose when the card has no discard cost of its own, so that card pays that
     * alternative cost; {@code null} when the card pays its own discard cost or the AI doesn't encode its alternative.
     */
    private CostKey alternativeCostHandCardKey(GameData gameData, Card card) {
        if (castingCostService.validDiscardCostIndices(gameData, aiPlayer.getId(), card) != null) {
            return null;
        }
        return card.getCastingOption(AlternateHandCast.class)
                .filter(this::isAlternateHandCastSupportedByAi)
                .flatMap(alternate -> CastCosts.alternativeCostParts(HandAlternativeCost.printed(alternate)).stream()
                        .filter(part -> part.action() == CostAction.EXILE_FROM_HAND
                                || part.action() == CostAction.REVEAL)
                        .findFirst())
                .map(CastCosts.PayableCost::key)
                .orElse(null);
    }

    /**
     * The id of the permanent's or "next spell" permission's alternative cost (Jodah's mana, Demon of Fate's Design's
     * life) this AI names for a cast of {@code card} whose own mana cost its pool can't pay but that one can, a mana
     * one first since that is what {@link #permanentAlternativeManaCostToPlan} tapped for: a cast pays such a cost
     * only when it names it (CR 601.2b, 118.9a). {@code null} when the mana cost is paid, or a free cast applies.
     */
    private String permanentAlternativeCostToName(GameData gameData, Card card, Integer xValue) {
        UUID playerId = aiPlayer.getId();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card)
                || canPayPrintedManaCost(gameData, card, pool, xValue, 0)) {
            return null;
        }
        return gameQueryService.handAlternativeCosts(gameData, playerId, card, xValue).stream()
                .filter(HandAlternativeCost::paidAsManaPayment)
                .sorted(Comparator.comparing(cost -> cost.cast().getCost(ManaCastingCost.class).isEmpty()))
                .filter(cost -> castingCostService.canPayHandAlternativeCost(gameData, playerId, card, cost, 0, pool,
                        Zone.HAND))
                .map(HandAlternativeCost::id)
                .findFirst().orElse(null);
    }

    /**
     * Whether the cast or land play of the card {@code cardId} that was just sent from {@code ownerId}'s {@code zone}
     * started: the card left that zone, or the cast stopped, with the card back there, for
     * a question that must be answered before the spell moves to the stack — one of its cast steps, the kind of counter
     * or the cost it pays, the object an unnamed cost takes ({@link StoppedCastQuestion}), the opponent's choice of its
     * target, its graveyard targets or a death replacement of a permanent it sacrifices. False means the engine refused
     * the request. The card is found by id: hand size alone can't tell, as an enters or cast trigger may draw cards.
     */
    protected boolean castStarted(GameData gameData, Zone zone, UUID ownerId, UUID cardId) {
        List<Card> cards = switch (zone) {
            case COMMAND -> gameData.playerCommandZones.getOrDefault(ownerId, List.of());
            case GRAVEYARD -> gameData.playerGraveyards.getOrDefault(ownerId, List.of());
            case LIBRARY -> gameData.playerDecks.getOrDefault(ownerId, List.of());
            case EXILE -> gameData.getPlayerExiledCards(ownerId);
            case OUTSIDE_GAME -> OutsideGameCards.view(gameData, ownerId);
            default -> gameData.playerHands.getOrDefault(ownerId, List.of());
        };
        if (cards.stream().noneMatch(card -> card.getId().equals(cardId))) {
            return true;
        }
        if (gameData.interaction.permanentChoiceContext()
                instanceof PermanentChoiceContext.OpponentChosenSpellTarget pending
                && pending.cardToCast().getId().equals(cardId)) {
            return true;
        }
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        return question != null && question.cast() != null && cardId.equals(question.cast().castCardId())
                || stoppedCastOf(gameData.graveyardTargetOperation.stoppedCast, cardId)
                || stoppedCastOf(gameData.pendingDeathReplacementChoiceReplay, cardId);
    }

    private static boolean stoppedCastOf(GameData.DeathReplacementChoiceReplay replay, UUID cardId) {
        return replay instanceof GameData.SpellCastReplay cast && cardId.equals(cast.castCardId());
    }

    /**
     * The creature type the AI names for {@code card}'s "choose a creature type" additional cost, the one
     * {@link #costPlanner} picks among those the engine offers; null when the card has no such cost.
     */
    private CardSubtype chooseAdditionalCostCreatureType(GameData gameData, Card card) {
        if (card.getCastingCosts().stream().noneMatch(ChooseCreatureTypeCost.class::isInstance)) {
            return null;
        }
        CostCandidates part = costCandidatesFor(gameData, card, ChooseCreatureTypeCost.class::isInstance);
        return part == null ? null : costPlanner().chooseCreatureType(gameData, aiPlayer.getId(), part);
    }

    /**
     * The object chosen for {@code card}'s "choose a creature you control or a warped creature card you own in exile"
     * or "put a card an opponent owns from exile into that player's graveyard" additional cost, the one
     * {@link #costPlanner} picks among the engine's candidates; null when the card has no such cost or nothing
     * qualifies.
     */
    private UUID chooseAdditionalCostObject(GameData gameData, Card card) {
        if (card.getCastingCosts().stream().noneMatch(AiDecisionEngine::choosesObject)) {
            return null;
        }
        CostCandidates part = costCandidatesFor(gameData, card, AiDecisionEngine::choosesObject);
        List<UUID> chosen = part == null ? null : costPlanner().choose(gameData, aiPlayer.getId(), card, part);
        return chosen == null || chosen.isEmpty() ? null : chosen.getFirst();
    }

    private static boolean choosesObject(Object cost) {
        return cost instanceof ChooseCreatureOrWarpedCardCost
                || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost;
    }

    private CardSubtype chooseCastTimeCreatureType(GameData gameData, Card card, UUID targetId,
                                                    List<UUID> targetIds) {
        boolean requiresChoice = card.getSpellEffects().stream()
                .filter(CastTimeCreatureTypeChoiceEffect.class::isInstance)
                .map(CastTimeCreatureTypeChoiceEffect.class::cast)
                .anyMatch(CastTimeCreatureTypeChoiceEffect::requiresCastTimeCreatureTypeChoice);
        if (!requiresChoice) {
            return null;
        }

        List<UUID> announcedTargets = targetIds != null && !targetIds.isEmpty()
                ? targetIds
                : targetId != null ? List.of(targetId) : List.of();
        if (announcedTargets.isEmpty()) {
            return CardSubtype.HUMAN;
        }

        for (CardSubtype subtype : CardSubtype.rulesCreatureTypes()) {
            boolean matchesAllTargets = announcedTargets.stream().allMatch(announcedTarget -> {
                Permanent target = gameQueryService.findPermanentById(gameData, announcedTarget);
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
     * Returns the maximum X value allowed by graveyard card requirements.
     * For cards with {@link ExileCardsFromGraveyardCost#x()}, X cannot exceed the number of matching cards; for cards with
     * {@link ReturnTargetCardsFromGraveyardToBattlefieldEffect} (Return to the Ranks), it cannot
     * exceed the number of graveyard cards matching that effect's filter. The same cap applies to
     * X-scaled return-to-hand effects and exact X-card graveyard choices ("exile X target creature cards from your
     * graveyard" counts only the caster's graveyard, "from a single graveyard" the fullest one). These mirror the engine's
     * own cast-time validation in {@code SpellCastingService}, so the AI never proposes an X the
     * server refuses. Returns {@link Integer#MAX_VALUE} if the card has no such requirement.
     */
    protected int getMaxXForGraveyardRequirements(GameData gameData, Card card) {
        List<CardEffect> spellEffects = card.getCastingCostsAndSpellEffects();
        ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect = spellEffects.stream()
                .filter(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                .findFirst().orElse(null);
        ReturnTargetCardsFromGraveyardToHandEffect xScaledToHandEffect = spellEffects.stream()
                .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast)
                .filter(ReturnTargetCardsFromGraveyardToHandEffect::xScaled)
                .findFirst().orElse(null);
        ExileCardsFromGraveyardCost exileXCost = spellEffects.stream()
                .filter(ExileCardsFromGraveyardCost.class::isInstance)
                .map(ExileCardsFromGraveyardCost.class::cast)
                .filter(ExileCardsFromGraveyardCost::xForm)
                .findFirst().orElse(null);
        GraveyardCardChoosingEffect exactXGraveyardChoice = spellEffects.stream()
                .filter(GraveyardCardChoosingEffect.class::isInstance)
                .map(GraveyardCardChoosingEffect.class::cast)
                .filter(GraveyardCardChoosingEffect::choosesGraveyardCards)
                .filter(effect -> effect.graveyardChoiceMaxTargets() == 0)
                .filter(GraveyardCardChoosingEffect::graveyardChoiceExactTargets)
                .findFirst().orElse(null);
        if (returnEffect == null
                && xScaledToHandEffect == null && exileXCost == null && exactXGraveyardChoice == null) {
            return Integer.MAX_VALUE;
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(aiPlayer.getId(), List.of());
        int maxX = Integer.MAX_VALUE;
        if (exileXCost != null) {
            maxX = (int) graveyard.stream()
                    .filter(c -> (exileXCost.requiredType() == null || c.hasType(exileXCost.requiredType()))
                            && (exileXCost.predicate() == null || predicateEvaluationService.matchesCardPredicate(
                            c, exileXCost.predicate(), c.getId(), gameData)))
                    .count();
        }
        if (returnEffect != null) {
            maxX = Math.min(maxX, (int) graveyard.stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, returnEffect.filter(), card.getId(), gameData))
                    .count());
        }
        if (xScaledToHandEffect != null) {
            var matchingCards = graveyard.stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, xScaledToHandEffect.filter(), card.getId(), gameData))
                    .toList();
            int matchingCount = card.getMultiTargetConstraint()
                    == com.github.laxika.magicalvibes.model.MultiTargetConstraint.DIFFERENT_MANA_VALUES
                    ? (int) matchingCards.stream().map(matching -> gameData.manaValueOf(matching)).distinct().count()
                    : matchingCards.size();
            maxX = Math.min(maxX, matchingCount);
        }
        if (exactXGraveyardChoice != null) {
            maxX = Math.min(maxX,
                    getMaxXForExactGraveyardChoice(gameData, card, exactXGraveyardChoice));
        }
        return maxX;
    }

    private int getMaxXForExactGraveyardChoice(GameData gameData, Card card,
                                                GraveyardCardChoosingEffect effect) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return 0;
        }
        if (effect.choosesFromControllersGraveyardOnly()) {
            return countLegalGraveyardChoices(gameData, card, effect, aiPlayer.getId());
        }
        if (effect.singleGraveyard()) {
            return gameData.orderedPlayerIds.stream()
                    .mapToInt(playerId -> countLegalGraveyardChoices(gameData, card, effect, playerId))
                    .max()
                    .orElse(0);
        }
        return gameData.orderedPlayerIds.stream()
                .mapToInt(playerId -> countLegalGraveyardChoices(gameData, card, effect, playerId))
                .sum();
    }

    private int countLegalGraveyardChoices(GameData gameData, Card card,
                                            GraveyardCardChoosingEffect effect, UUID playerId) {
        return (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(candidate -> effect.graveyardChoiceFilter() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        candidate, effect.graveyardChoiceFilter(), card.getId(), gameData))
                .filter(candidate -> !gameQueryService.isLandCardTargetRestricted(
                        gameData, candidate, aiPlayer.getId()))
                .count();
    }

    /**
     * Returns the maximum X allowed by both the caster's graveyard requirements and any
     * target-player graveyard exile requirement on the spell.
     */
    protected int getMaxXForGraveyardRequirements(GameData gameData, Card card, UUID targetPlayerId) {
        return Math.min(getMaxXForGraveyardRequirements(gameData, card),
                getMaxXForTargetPlayerGraveyardRequirement(gameData, card, targetPlayerId));
    }

    private int getMaxXForTargetPlayerGraveyardRequirement(
            GameData gameData, Card card, UUID targetPlayerId) {
        CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(card.getSpellEffects());
        if (targets == null || !targets.ofTargetPlayer() || targetPlayerId == null) {
            return Integer.MAX_VALUE;
        }
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return 0;
        }
        return (int) gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()).stream()
                .filter(graveyardCard -> predicateEvaluationService.matchesCardPredicate(
                        graveyardCard, targets.filter(), card.getId(), gameData))
                .count();
    }

    private boolean hasValidRequiredGraveyardReturnTargets(GameData gameData, Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToHandEffect returnEffect
                    && !hasEnoughGraveyardReturnTargets(gameData, card, returnEffect)) {
                return false;
            }
        }
        return true;
    }

    private boolean hasEnoughGraveyardReturnTargets(
            GameData gameData, Card card, ReturnTargetCardsFromGraveyardToHandEffect effect) {
        int validTargetCount = targetSelector.findValidGraveyardReturnTargets(
                gameData, card, aiPlayer.getId(), effect).size();
        return validTargetCount >= effect.minTargets()
                && (!effect.requireSharedCreatureType() || validTargetCount >= 2);
    }

    /**
     * Returns the maximum X allowed by a {@link DiscardXCardsCost} additional cast cost (Abandon
     * Hope): how many hand cards other than the spell itself can pay it, since a spell cannot be
     * discarded to pay for itself (CR 601.2a). A cost predicate ("discard X land cards" — Scorched
     * Earth) narrows the count further. Returns {@link Integer#MAX_VALUE} when the card has no such
     * cost.
     */
    protected int getMaxXForDiscardCost(GameData gameData, Card card) {
        DiscardXCardsCost cost = findDiscardXCardsCost(card);
        if (cost == null) {
            return Integer.MAX_VALUE;
        }
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        if (cost.predicate() == null) {
            return Math.max(0, hand.size() - 1);
        }
        // The spell is still in hand here, but it can never match a cost that excludes it; when it
        // does match, one copy must be reserved for the spell being cast.
        long matching = hand.stream()
                .filter(c -> predicateEvaluationService.matchesCardPredicate(c, cost.predicate(), c.getId(), gameData))
                .count();
        if (predicateEvaluationService.matchesCardPredicate(card, cost.predicate(), card.getId(), gameData)) {
            matching--;
        }
        return (int) Math.max(0, matching);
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

    private DiscardXCardsCost findDiscardXCardsCost(Card card) {
        return card.getCastingCosts().stream()
                .filter(DiscardXCardsCost.class::isInstance)
                .map(DiscardXCardsCost.class::cast)
                .findFirst()
                .orElse(null);
    }

    private DiscardCardTypeCost findDiscardCardTypeCost(Card card) {
        return card.getCastingCosts().stream()
                .filter(DiscardCardTypeCost.class::isInstance)
                .map(DiscardCardTypeCost.class::cast)
                .findFirst()
                .orElse(null);
    }

    /**
     * Picks pre-removal hand indices for a fixed multi-card discard cost, or for an X-based one discarding
     * {@code count} cards: those {@link #costPlanner} values least among the engine's candidates, which never include
     * the spell itself. Returns null when the card has no list-valued discard cost, so the request field stays empty
     * for every other spell, or when its candidates can't pay it.
     */
    protected List<Integer> chooseDiscardCostIndices(GameData gameData, Card card, int count) {
        DiscardCardTypeCost fixedCost = findDiscardCardTypeCost(card);
        if (fixedCost != null && fixedCost.count() > 1) {
            return planCostCardIndices(gameData, card, null,
                    (part, cost) -> cost instanceof DiscardCardTypeCost discard && discard.count() > 1, part -> part);
        }
        if (findDiscardXCardsCost(card) == null) {
            return null;
        }
        return planCostCardIndices(gameData, card, count, (part, cost) -> cost instanceof DiscardXCardsCost,
                part -> part);
    }

    /**
     * Returns true when the target's mana value must match X (e.g. Entrancing Melody). See
     * {@link AiUtils#hasManaValueEqualsXTarget}, which the MCTS simulator shares.
     */
    protected boolean hasPermanentManaValueEqualsXTarget(Card card) {
        return AiUtils.hasManaValueEqualsXTarget(card);
    }

    /**
     * Returns true when the target's mana value must be no greater than X (e.g. Dominate). See
     * {@link AiUtils#hasManaValueAtMostXTarget}, which the MCTS simulator shares.
     */
    protected boolean hasPermanentManaValueAtMostXTarget(Card card) {
        return AiUtils.hasManaValueAtMostXTarget(card);
    }

    /**
     * The payments naming what the AI's cast of {@code card}, with X {@code xValue}, gives up for the costs
     * {@code family} picks among those that take its permanents, each chosen by {@link #costPlanner} from the
     * candidates the engine offers for it ({@link CastingCostService#costCandidates}). The permanents already in
     * {@code named} aren't offered again, and those chosen are added to it. Of an "[A] or [B]" cost one side is paid
     * at most, none that takes permanents while the cast may discard for it instead
     * ({@link #hasAvailableDiscardAlternative}), and a side that can't be paid is left for another. Costs inside a modal
     * spell's modes, an optional cost that buys modes the AI doesn't choose
     * ({@link #declinesOptionalCostForSingleModalMode}) and the sacrifices that reduce its cost
     * ({@link #selectCostReductionPlan}) aren't paid here.
     *
     * @return the payments, or null when a cost {@code family} picks can't be paid
     */
    protected List<CostPayment> planPermanentCostPayments(GameData gameData, Card card, Integer xValue,
                                                          Predicate<CostCandidates> family, Set<UUID> named) {
        UUID playerId = aiPlayer.getId();
        Map<CostKey, Object> records = costRecords(gameData, card);
        boolean discards = card.getCastingCosts().stream()
                .anyMatch(cost -> hasAvailableDiscardAlternative(gameData, card, cost));
        AiCostPlanner planner = costPlanner();
        List<CostPayment> payments = new ArrayList<>();
        Set<Integer> sidesPaid = new HashSet<>();
        for (CostCandidates part : castingCostService.costCandidates(gameData, playerId, card.getId(),
                new CastCosts.CastChoices(null, null, false, false), xValue == null ? 0 : xValue)) {
            boolean side = part.key().choosesAlternative();
            Object record = records.get(part.key());
            if (!family.test(part) || !takesPermanents(part, card, record)
                    || side && (discards || sidesPaid.contains(part.key().part()))
                    || record instanceof CostEffect cost && declinesOptionalCostForSingleModalMode(card, cost)) {
                continue;
            }
            CostCandidates open = new CostCandidates(part.key(), part.action(),
                    part.permanents().stream().filter(id -> !named.contains(id)).toList(), part.cards(),
                    part.cardZone(), part.exiledCards(), part.creatureTypes(), part.minimum(), part.maximum(),
                    part.minimumTotalPower(), part.minimumTotalManaValue(), part.prompt());
            List<UUID> chosen = planner.choose(gameData, playerId, card, open);
            if (chosen == null && !side) {
                return null;
            }
            if (chosen == null || chosen.isEmpty()) {
                continue;
            }
            if (side) {
                sidesPaid.add(part.key().part());
            }
            named.addAll(chosen);
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            List<Integer> graveyardIndices = new ArrayList<>();
            for (int i = 0; i < graveyard.size(); i++) {
                if (chosen.contains(graveyard.get(i).getId())) {
                    graveyardIndices.add(i);
                }
            }
            payments.add(CostPayment.of(part.key(), chosen.stream().filter(part.permanents()::contains).toList(),
                    List.of(), graveyardIndices));
        }
        return payments;
    }

    /** The cost records of {@code card}'s additional costs, by the key of their part. */
    private Map<CostKey, Object> costRecords(GameData gameData, Card card) {
        Map<CostKey, Object> records = new HashMap<>();
        castingCostService.additionalCostParts(gameData, aiPlayer.getId(), card)
                .forEach(part -> records.put(part.key(), part.cost()));
        return records;
    }

    /**
     * The cards {@link #costPlanner} picks for the first cost of the AI's cast of {@code card}, with X {@code xValue},
     * that takes cards and that {@code which} accepts by its candidates and cost record: picked from the candidates the
     * engine offers for it ({@link CastingCostService#costCandidates}), with the bounds {@code bounds} sets, as
     * indices into the AI's hand or graveyard, whichever the cost takes from, in that zone's order.
     *
     * @return the indices, or null when no such cost is offered or its candidates can't pay it
     */
    protected List<Integer> planCostCardIndices(GameData gameData, Card card, Integer xValue,
                                                BiPredicate<CostCandidates, Object> which,
                                                UnaryOperator<CostCandidates> bounds) {
        UUID playerId = aiPlayer.getId();
        Map<CostKey, Object> records = costRecords(gameData, card);
        for (CostCandidates part : castingCostService.costCandidates(gameData, playerId, card.getId(),
                new CastCosts.CastChoices(null, null, false, false), xValue == null ? 0 : xValue)) {
            if (part.cardZone() == null || !which.test(part, records.get(part.key()))) {
                continue;
            }
            List<UUID> chosen = costPlanner().choose(gameData, playerId, card, bounds.apply(part));
            if (chosen == null) {
                return null;
            }
            List<Card> zone = (part.cardZone() == Zone.HAND ? gameData.playerHands : gameData.playerGraveyards)
                    .getOrDefault(playerId, List.of());
            List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < zone.size(); i++) {
                if (chosen.contains(zone.get(i).getId())) {
                    indices.add(i);
                }
            }
            return indices;
        }
        return null;
    }

    /** {@code part} taking exactly {@code count} of its candidates. */
    private static CostCandidates taking(CostCandidates part, int count) {
        return new CostCandidates(part.key(), part.action(), part.permanents(), part.cards(), part.cardZone(),
                part.exiledCards(), part.creatureTypes(), count, count, part.minimumTotalPower(),
                part.minimumTotalManaValue(), part.prompt());
    }

    /**
     * Whether {@code part}, a cost of {@code card} whose record is {@code record} (null for one a permanent imposes),
     * takes permanents: a sacrifice, exile, return, tap, counters or forage of the spell's own additional costs (a
     * forage may exile graveyard cards instead), or a sacrifice a permanent imposes on it (Drought).
     */
    private static boolean takesPermanents(CostCandidates part, Card card, Object record) {
        boolean forage = part.action() == CostAction.FORAGE;
        if (!forage && (!part.cards().isEmpty() || !PERMANENT_COST_ACTIONS.contains(part.action()))
                || !part.exiledCards().isEmpty() || !part.creatureTypes().isEmpty()) {
            return false;
        }
        if (part.key().group() == CostKey.Group.IMPOSED) {
            return true;
        }
        return part.key().group() == CostKey.Group.ADDITIONAL && record instanceof CostEffect
                && card.getCastingCostsAndSpellEffects().stream().anyMatch(effect -> effect.equals(record)
                || effect instanceof AnyOfCost anyOf && anyOf.alternatives().contains(record));
    }

    /**
     * Whether {@code part} is a cost the AI names before tapping mana for its cast, so the mana payment leaves its
     * permanent alone: one permanent the spell's own additional costs take.
     */
    protected static boolean namedBeforeMana(CostCandidates part) {
        return part.key().group() == CostKey.Group.ADDITIONAL && part.maximum() == 1;
    }

    /** Whether {@code part} is a cost a permanent imposes on the spell (Drought's "Sacrifice a Swamp"). */
    protected static boolean imposed(CostCandidates part) {
        return part.key().group() == CostKey.Group.IMPOSED;
    }

    /**
     * Returns whether an "[A] or [B]" cost with a discard alternative can be paid by discarding. The spell
     * request must carry exactly one alternative, so sacrifice selection defers to the discard choice
     * whenever the shared cost query finds an eligible card.
     */
    protected boolean hasAvailableDiscardAlternative(GameData gameData, Card card, CardEffect effect) {
        if (!(effect instanceof AnyOfCost anyOf)
                || anyOf.alternatives().stream().noneMatch(DiscardCardTypeCost.class::isInstance)) {
            return false;
        }
        List<Integer> validDiscardIndices = castingCostService.validDiscardCostIndices(
                gameData, aiPlayer.getId(), card);
        return validDiscardIndices != null && !validDiscardIndices.isEmpty();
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

    /**
     * Finds an X graveyard exile cost ({@link ExileCardsFromGraveyardCost#x()}) in the card's SPELL effects, if any.
     */
    protected ExileCardsFromGraveyardCost findExileXGraveyardCost(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof ExileCardsFromGraveyardCost cost && cost.xForm()) {
                return cost;
            }
        }
        return null;
    }

    /**
     * Finds an {@link ExileCardsFromGraveyardCost} among the card's casting costs and spell effects, if any,
     * including one offered as an alternative of an "[A] or [B]" additional cost ("exile two cards from your
     * graveyard or pay {1}{W}", Soaring Stoneglider). The cast request names that alternative by carrying the
     * exiled cards' indices (CR 601.2b); without them the engine charges the other alternative.
     */
    protected ExileCardsFromGraveyardCost findExileNGraveyardCost(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof ExileCardsFromGraveyardCost cost && cost.exactFromYourGraveyard()) {
                return cost;
            }
            if (effect instanceof AnyOfCost anyOf) {
                for (CostEffect alternative : anyOf.alternatives()) {
                    if (alternative instanceof ExileCardsFromGraveyardCost cost && cost.exactFromYourGraveyard()) {
                        return cost;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Whether the card's graveyard exile cost is one alternative of an "[A] or [B]" additional cost, so a
     * graveyard too small to pay it leaves the cast open through the other alternative instead of blocking it.
     */
    protected boolean isExileNGraveyardCostAlternative(Card card) {
        return card.getCastingCosts().stream().anyMatch(effect -> effect instanceof AnyOfCost anyOf
                && anyOf.alternatives().stream().anyMatch(ExileCardsFromGraveyardCost.class::isInstance));
    }

    /**
     * Returns the indices of every card in the AI's graveyard the engine offers for {@code card}'s
     * {@link ExileCardsFromGraveyardCost#x()} {@code cost}: those of its type that its predicate accepts. Returns an
     * empty list when no card can pay the cost.
     */
    protected List<Integer> selectExileXGraveyardIndices(GameData gameData, Card card,
                                                         ExileCardsFromGraveyardCost cost) {
        List<Integer> indices = planCostCardIndices(gameData, card, 0, (part, record) -> cost.equals(record),
                part -> taking(part, part.cards().size()));
        return indices == null ? new ArrayList<>() : new ArrayList<>(indices);
    }

    /**
     * Selects {@code count} graveyard cards for {@code card}'s X-card graveyard exile {@code cost}, the lowest mana
     * value first among those the engine offers for it. Returns null when there aren't enough.
     */
    protected List<Integer> selectExileXGraveyardIndices(GameData gameData, Card card,
                                                         ExileCardsFromGraveyardCost cost, int count) {
        return count < 0 ? null
                : planCostCardIndices(gameData, card, count, (part, record) -> cost.equals(record), part -> part);
    }

    /**
     * Selects the graveyard cards for {@code card}'s exact-count {@link ExileCardsFromGraveyardCost} (Skaab Ruinator's
     * "exile three creature cards"), the lowest mana value first among those the engine offers for it. Returns null if
     * there aren't enough.
     */
    protected List<Integer> selectNGraveyardIndicesToExile(GameData gameData, Card card,
                                                           ExileCardsFromGraveyardCost cost) {
        return planCostCardIndices(gameData, card, null, (part, record) -> cost.equals(record), part -> part);
    }

    /**
     * Selects the smallest number of graveyard cards needed to pay a spell's generic cost with Delve, the lowest mana
     * value first among those the engine offers for it (CR 702.66a).
     */
    protected List<Integer> selectDelveGraveyardIndices(
            GameData gameData, Card card, Integer xValue, int targetingTax) {
        if (!hasDelveCost(card)) {
            return List.of();
        }
        return fewestReducingCards(gameData, card, xValue, targetingTax, 1,
                (x, modifier) -> castingCostService.maximumDelveReduction(gameData, aiPlayer.getId(), card, x,
                        modifier),
                (part, record) -> record instanceof DelveCost);
    }

    /**
     * Selects the fewest hand cards {@code card}'s "you may exile any number of [matching] cards from your hand, each
     * taking {N} off its cost" (the March cycle) must exile for the AI's mana to pay the rest, those
     * {@link #costPlanner} values least among the engine's candidates, as hand indices; empty when the card has no such
     * cost or its mana pays it all, null when even every candidate isn't enough.
     */
    protected List<Integer> selectHandExileIndices(GameData gameData, Card card, Integer xValue, int targetingTax) {
        ExileCardFromHandCost cost = handExileCost(card);
        if (cost == null) {
            return List.of();
        }
        int candidates = maximumHandExileReduction(gameData, card) / cost.genericReductionPerCard();
        return fewestReducingCards(gameData, card, xValue, targetingTax, cost.genericReductionPerCard(),
                (x, modifier) -> candidates, (part, record) -> cost.equals(record));
    }

    /**
     * The fewest cards, each taking {@code reductionPerCard} generic mana off the AI's cast of {@code card}, up to the
     * {@code mostCards} it may name for the X and cost modifier it is cast with, that let its mana pay the rest; picked
     * by {@link #planCostCardIndices} for the cost {@code which} accepts. Null when even the most isn't enough.
     */
    private List<Integer> fewestReducingCards(GameData gameData, Card card, Integer xValue, int targetingTax,
                                              int reductionPerCard, IntBinaryOperator mostCards,
                                              BiPredicate<CostCandidates, Object> which) {
        String manaCost = manaCostForSpell(gameData, card, xValue);
        if (manaCost == null) {
            return null;
        }
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        Integer paidX = paidXValue(card, xValue);
        int effectiveXValue = cost.hasX() ? (paidX != null ? paidX : 0) : 0;
        int costModifier = paidX == null
                ? castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                : castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card, paidX);
        costModifier += targetingTax;
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        int most = mostCards.applyAsInt(effectiveXValue, costModifier);
        for (int count = 0; count <= most; count++) {
            if (canPayManaCostWithDelveReduction(
                    card, cost, virtualPool, spellContext(gameData, virtualPool, card, effectiveXValue),
                    effectiveXValue, costModifier, count * reductionPerCard)) {
                int cards = count;
                return cards == 0 ? List.of() : planCostCardIndices(gameData, card, xValue, which,
                        part -> taking(part, cards));
            }
        }
        return null;
    }

    /** {@code card}'s any-number hand exile cost that reduces its cost (the March cycle), null when it has none. */
    private static ExileCardFromHandCost handExileCost(Card card) {
        return card.getCastingCosts().stream()
                .filter(ExileCardFromHandCost.class::isInstance)
                .map(ExileCardFromHandCost.class::cast)
                .filter(ExileCardFromHandCost::anyNumberForm)
                .findFirst()
                .orElse(null);
    }

    /**
     * The most generic mana {@code card}'s hand exile cost could take off the AI's cast of it from its hand: its
     * reduction for each hand card the engine offers for it (CR 601.2f); 0 for a card without one.
     */
    private int maximumHandExileReduction(GameData gameData, Card card) {
        ExileCardFromHandCost cost = handExileCost(card);
        if (cost == null || !gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of()).contains(card)) {
            return 0;
        }
        CostKey key = handExileKey(gameData, card);
        return castingCostService.costCandidates(gameData, aiPlayer.getId(), card.getId(),
                        new CastCosts.CastChoices(null, null, false, false), 0).stream()
                .filter(part -> part.key().equals(key))
                .mapToInt(part -> part.cards().size() * cost.genericReductionPerCard())
                .findFirst().orElse(0);
    }

    /** The key of {@code card}'s hand exile cost ({@link #handExileCost}), null when it has none. */
    private CostKey handExileKey(GameData gameData, Card card) {
        ExileCardFromHandCost cost = handExileCost(card);
        return cost == null ? null : costRecords(gameData, card).entrySet().stream()
                .filter(entry -> cost.equals(entry.getValue()))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** The generic mana the hand cards {@code plan} exiles for its hand exile cost take off its cost. */
    private int plannedHandExileReduction(GameData gameData, SpellCastingPlan plan) {
        ExileCardFromHandCost cost = handExileCost(plan.card());
        CostPayment payment = cost == null ? null
                : CostPayment.find(plan.costPayments(), handExileKey(gameData, plan.card()));
        return payment == null ? 0 : payment.handCardIndices().size() * cost.genericReductionPerCard();
    }

    // ===== Modal Spell Handling (ChooseOneEffect) =====

    /**
     * Internal record for modal spell casting: holds the selected mode encoding
     * (used as xValue in PlayCardRequest), the legacy single target, any target-slot targets,
     * and any amount division announced for the selected mode.
     */
    protected record ModalCastPlan(int modeIndex, UUID targetId, List<UUID> targetIds,
                                   Map<UUID, Integer> damageAssignments) {
        protected ModalCastPlan {
            targetIds = targetIds == null ? List.of() : List.copyOf(targetIds);
            damageAssignments = damageAssignments == null ? null : Map.copyOf(damageAssignments);
        }

        protected ModalCastPlan(int modeIndex, UUID targetId, List<UUID> targetIds) {
            this(modeIndex, targetId, targetIds, null);
        }

        protected ModalCastPlan(int modeIndex, UUID targetId) {
            this(modeIndex, targetId, List.of(), null);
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
     * The X a cast pays mana for. A caster's-modal spell's play request carries its mode selection
     * in the {@code xValue} slot, so a mode encoding (which is negative for "choose one or more" and
     * multi-mode selections) must never be paid as X — paying it would under-tap an {X} modal spell
     * such as Drown in Dreams and get the cast refused. Such a spell pays the X its request announces
     * ({@link #announcedModalXValue}), and X = 0 when it announces none.
     */
    protected Integer paidXValue(Card card, Integer xValue) {
        Integer announcedX = announcedModalXValue(card, xValue);
        if (announcedX != null) {
            return announcedX;
        }
        return xValue != null && findChooseOneEffect(card) != null ? Integer.valueOf(0) : xValue;
    }

    /**
     * The X the AI announces beside {@code modeEncoding} for a modal spell (CR 601.2b): for a "choose X" modal
     * (Doomsday Confluence) the number of modes chosen, for an ordinary {X} modal spell (Alabaster Potion) the X
     * {@link #prepareModalSpellCast} planned with that mode selection, and {@code null} for every other cast, which
     * announces no modal X.
     */
    protected Integer announcedModalXValue(Card card, Integer modeEncoding) {
        ChooseOneEffect modal = findChooseOneEffect(card);
        if (modeEncoding == null || modal == null) {
            return null;
        }
        if (modal.choicesEqualModalXValue()) {
            return modal.decodeModeIndices(modeEncoding).size();
        }
        PlannedModalX planned = plannedModalXValues.get(card.getId());
        return planned != null && planned.modeEncoding() == modeEncoding ? planned.xValue() : null;
    }

    /** Returns a selected modal option's own total cost, or null for ordinary modals. */
    protected String selectedModalManaCost(Card card, Integer modeEncoding) {
        if (modeEncoding == null) {
            return null;
        }
        ChooseOneEffect coe = findChooseOneEffect(card);
        if (coe == null) {
            return null;
        }
        List<Integer> selectedModes = coe.decodeModeIndices(modeEncoding);
        if (selectedModes.size() != 1) {
            return null;
        }
        return coe.options().get(selectedModes.getFirst()).manaCost();
    }

    /**
     * Returns the full mana cost of the selected modal cast, including any spree or tiered mode
     * costs and the mana side of an additional cost ({@link #additionalManaSide}) — all are additional costs the engine adds to the spell's total cost (CR 702.172a,
     * CR 702.183a), so leaving one out under-taps and gets the cast refused.
     */
    protected String manaCostForSpell(GameData gameData, Card card, Integer modeEncoding) {
        String selectedModeManaCost = selectedModalManaCost(card, modeEncoding);
        String baseManaCost = selectedModeManaCost != null ? selectedModeManaCost : gameData.baseManaCostOf(card);
        String additionalModeManaCost = selectedAdditionalModeManaCost(card, modeEncoding)
                + additionalManaSide(gameData, card);
        if (baseManaCost == null) {
            return additionalModeManaCost.isEmpty() ? null : additionalModeManaCost;
        }
        return baseManaCost + additionalModeManaCost;
    }

    /**
     * The mana the AI pays for {@code card}'s additional costs that mana may pay instead of what else they ask ("[A] or
     * pay {N}", "behold a [subtype] or pay {N}"): that of each cost no other way of which it could pay now, as it names
     * the other way whenever it can (CR 601.2b), but never pays life where mana would do. "" when there is none.
     */
    private String additionalManaSide(GameData gameData, Card card) {
        StringBuilder mana = new StringBuilder();
        for (CostEffect cost : card.getCastingCosts()) {
            if (beholdsInsteadOfMana(cost)) {
                CostCandidates part = costCandidatesFor(gameData, card, cost::equals);
                if (part == null || part.available() == 0) {
                    mana.append(((BeholdCost) cost).alternativeManaCost());
                }
            } else if (cost instanceof AnyOfCost anyOf && anyOf.alternatives().stream()
                    .filter(side -> !(side instanceof PayManaCost) && !(side instanceof PayLifeCost))
                    .noneMatch(side -> castingCostService.canPayAdditionalSpellCost(
                            gameData, aiPlayer.getId(), card, side))) {
                anyOf.alternatives().stream().filter(PayManaCost.class::isInstance).map(PayManaCost.class::cast)
                        .findFirst().ifPresent(side -> mana.append(side.manaCost()));
            }
        }
        return mana.toString();
    }

    /**
     * The mana cost the AI pays for {@code card}. Battlefield "you may pay N life; those spells cost {C} less"
     * reductions (the Defilers) only apply when the AI announces that life payment (CR 601.2b); when it won't pay
     * the life, the colored mana those reductions removed is owed again (CR 601.2f).
     */
    private ManaCost effectiveManaCost(GameData gameData, Card card, String manaCost) {
        ManaCost reduced = castingCostService.applyColoredManaCostReductions(
                gameData, aiPlayer.getId(), card, new ManaCost(manaCost));
        List<PayLifeToReduceColoredCastCostEffect> lifeReductions = lifeForManaReductions(gameData, card);
        if (lifeReductions.isEmpty() || paysLifeForManaReductions(gameData, lifeReductions)) {
            return reduced;
        }
        ManaCost remaining = new ManaCost(manaCost);
        StringBuilder restored = new StringBuilder();
        for (PayLifeToReduceColoredCastCostEffect reduction : lifeReductions) {
            ManaCost afterReduction = remaining.reducedByColoredOnly(new ManaCost(reduction.reductionManaCost()));
            for (var color : remaining.getColoredCosts().entrySet()) {
                int removed = color.getValue() - afterReduction.getColoredCosts().getOrDefault(color.getKey(), 0);
                restored.append(("{" + color.getKey().getCode() + "}").repeat(Math.max(0, removed)));
            }
            remaining = afterReduction;
        }
        return restored.isEmpty() ? reduced : reduced.increasedBy(new ManaCost(restored.toString()));
    }

    /**
     * The "you may pay N life; those spells cost {C} less" effects that offer their life payment for {@code card}
     * cast by the AI, read the way the engine grants them as cast-time life-or-mana costs.
     */
    private List<PayLifeToReduceColoredCastCostEffect> lifeForManaReductions(GameData gameData, Card card) {
        UUID casterId = aiPlayer.getId();
        List<PayLifeToReduceColoredCastCostEffect> reductions = new ArrayList<>();
        for (var entry : gameData.playerBattlefields.entrySet()) {
            for (Permanent permanent : entry.getValue()) {
                if (!gameQueryService.hasActiveStaticEffect(
                        gameData, permanent, PayLifeToReduceColoredCastCostEffect.class)) {
                    continue;
                }
                for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                    if (effect instanceof PayLifeToReduceColoredCastCostEffect reduction
                            && switch (reduction.scope()) {
                                case SELF -> entry.getKey().equals(casterId);
                                case OPPONENT -> !entry.getKey().equals(casterId);
                                case ALL -> true;
                            }
                            && predicateEvaluationService.matchesCardPredicate(card, reduction.spellFilter(),
                                    permanent.getCard().getId(), gameData, casterId)) {
                        reductions.add(reduction);
                    }
                }
            }
        }
        return reductions;
    }

    /**
     * Whether the AI pays the life of every applicable life-for-mana reduction: it must be allowed to pay life
     * (CR 119.8) and, as with other life costs, never pays itself down to 0 (stricter than CR 119.4).
     */
    private boolean paysLifeForManaReductions(GameData gameData,
                                              List<PayLifeToReduceColoredCastCostEffect> reductions) {
        int life = reductions.stream().mapToInt(PayLifeToReduceColoredCastCostEffect::lifeAmount).sum();
        return gameQueryService.canPayLifeForCosts(gameData, aiPlayer.getId())
                && gameData.getLife(aiPlayer.getId()) > life;
    }

    /**
     * The keys a cast request announces the life sides of the life-for-mana reductions with, matching the cost
     * {@link #effectiveManaCost} priced and tapped for: the life side of every life-or-mana cost a permanent adds to
     * {@code card} among {@code parts}, its own costs' sides left out, when such a reduction applies and the AI pays its
     * life (CR 601.2b); none otherwise.
     */
    private List<CostKey> lifeForManaReductionKeys(GameData gameData, Card card, List<CastCosts.PayableCost> parts) {
        List<PayLifeToReduceColoredCastCostEffect> reductions = lifeForManaReductions(gameData, card);
        if (reductions.isEmpty() || !paysLifeForManaReductions(gameData, reductions)) {
            return List.of();
        }
        Set<Object> ownSides = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        card.getCastingCosts().stream().filter(AnyOfCost.class::isInstance)
                .forEach(cost -> ownSides.addAll(((AnyOfCost) cost).alternatives()));
        return parts.stream().filter(part -> part.action() == CostAction.PAY_LIFE && !ownSides.contains(part.cost()))
                .map(CastCosts.PayableCost::key).toList();
    }

    private String selectedSpreeManaCost(Card card, Integer modeEncoding) {
        if (modeEncoding == null) {
            return "";
        }
        SpreeAdditionalManaCost spreeCost = card.getCastingCosts().stream()
                .filter(SpreeAdditionalManaCost.class::isInstance)
                .map(SpreeAdditionalManaCost.class::cast)
                .findFirst()
                .orElse(null);
        if (spreeCost == null) {
            return "";
        }
        ChooseOneEffect modal = findChooseOneEffect(card);
        if (modal == null) {
            throw new IllegalStateException("Spree cost has no modal choices");
        }
        StringBuilder selectedCost = new StringBuilder();
        for (int modeIndex : modal.decodeModeIndices(modeEncoding)) {
            if (modeIndex < 0 || modeIndex >= spreeCost.modeManaCosts().size()) {
                throw new IllegalStateException("Spree mode has no matching additional cost");
            }
            selectedCost.append(spreeCost.modeManaCosts().get(modeIndex));
        }
        return selectedCost.toString();
    }

    /** Returns the selected modes' spree and tiered additional mana costs, or "" when there are none. */
    private String selectedAdditionalModeManaCost(Card card, Integer modeEncoding) {
        return selectedSpreeManaCost(card, modeEncoding) + selectedTieredManaCost(card, modeEncoding);
    }

    private String selectedTieredManaCost(Card card, Integer modeEncoding) {
        if (modeEncoding == null) {
            return "";
        }
        TieredManaCost tieredCost = card.getCastingCosts().stream()
                .filter(TieredManaCost.class::isInstance)
                .map(TieredManaCost.class::cast)
                .findFirst()
                .orElse(null);
        if (tieredCost == null) {
            return "";
        }
        if (modeEncoding < 0 || modeEncoding >= tieredCost.additionalManaCosts().size()) {
            throw new IllegalStateException("Tiered mode has no matching additional cost");
        }
        return tieredCost.additionalManaCosts().get(modeEncoding);
    }

    private boolean isModalModeAffordable(GameData gameData, Card card,
                                          int modeEncoding,
                                          ManaPool virtualPool) {
        String selectedModeManaCost = selectedModalManaCost(card, modeEncoding);
        String additionalModeManaCost = selectedAdditionalModeManaCost(card, modeEncoding);
        if (selectedModeManaCost == null && additionalModeManaCost.isEmpty()) {
            return true;
        }
        boolean freeCast = castingCostService.hasAlternativeZeroCostFromBattlefield(
                gameData, aiPlayer.getId(), card);
        String manaCost = freeCast
                ? additionalModeManaCost
                : manaCostForSpell(gameData, card, modeEncoding);
        if (manaCost == null || manaCost.isEmpty()) {
            return true;
        }
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
        ManaSpendContext context = spellContext(gameData, virtualPool, card, 0);
        return cost.canPay(virtualPool, context, costModifier)
                && (!card.isRequiresCreatureMana() || cost.canPayCreatureOnly(virtualPool, context, costModifier))
                && (!card.isRequiresBasicLandMana()
                || cost.canPayBasicLandOnly(virtualPool, context, 0, costModifier));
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
        plannedModalXValues.remove(card.getId());
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        if (coe.choicesEqualModalXValue()) {
            return prepareChooseXModalCast(gameData, card, coe, virtualPool);
        }
        ModalCastPlan plan = planModalModes(gameData, card, coe, virtualPool);
        return plan == null ? null : planModalXValue(gameData, card, coe, plan, virtualPool);
    }

    /**
     * Plans the X an ordinary {X} modal spell announces beside {@code plan}'s modes (CR 601.2b): the largest the AI
     * can pay, held to the targets an "X target" mode found — preferring targets it doesn't control — and to a
     * graveyard target's mana value where a mode returns a card "with mana value X or less". The X is remembered for
     * {@link #announcedModalXValue}; when it can pay no X of at least 1 it announces none, which is X = 0. Returns
     * {@code plan} as it is when the cost paid has no {X}, and null when a graveyard target's mana value exceeds X.
     */
    private ModalCastPlan planModalXValue(GameData gameData, Card card, ChooseOneEffect coe, ModalCastPlan plan,
                                          ManaPool virtualPool) {
        if (card.isModalDoubleFaced()) {
            return plan;
        }
        String modeManaCost = selectedModalManaCost(card, plan.modeIndex());
        ManaCost cost = modeManaCost != null ? new ManaCost(modeManaCost) : gameData.manaCostOf(card);
        if (cost == null || !cost.hasX()) {
            return plan;
        }
        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
        int x = AiManaManager.calculateMaxAffordableX(card, cost, virtualPool,
                spellContext(gameData, virtualPool, card, 0), costModifier);
        x = manaManager.clampByXValueCap(gameData, aiPlayer.getId(), card, x);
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
                x = Math.min(x, targetIds.size());
            }
            targetIds = List.copyOf(targetIds.subList(0, Math.max(0, Math.min(x, targetIds.size()))));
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
        if (x > 0) {
            plannedModalXValues.put(card.getId(), new PlannedModalX(plan.modeIndex(), x));
        }
        return new ModalCastPlan(plan.modeIndex(), plan.targetId(), targetIds, plan.damageAssignments());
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
                    ? ChooseOneEffect.encodeModeSelection(coe.choicesRequired(), coe.choicesMax(), new int[]{i})
                    : i;
            if (castingPermissionService.isSplitModeForbiddenByName(gameData, aiPlayer.getId(), card, i)) {
                continue;
            }
            if (!isModalModeValid(gameData, card, i, option)
                    || !isModalModeAffordable(gameData, card, encoded, virtualPool)) {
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
                            List.copyOf(assignments.keySet()), assignments);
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
     * The request announces that X beside the mode selection ({@link #announcedModalXValue}) and
     * every payment site pays it ({@link #paidXValue}). Returns null when no X of at least 1 is affordable or no such mode exists.
     */
    private ModalCastPlan prepareChooseXModalCast(GameData gameData, Card card, ChooseOneEffect coe,
                                                  ManaPool virtualPool) {
        List<Integer> modes = chooseXModalModes(gameData, card, coe);
        if (modes.isEmpty()) {
            return null;
        }
        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
        int maxX = manaManager.calculateMaxAffordableX(gameData, aiPlayer.getId(), card, virtualPool, costModifier);
        maxX = manaManager.clampByXValueCap(gameData, aiPlayer.getId(), card, maxX);
        maxX = Math.min(maxX, coe.allowRepeatedModes() ? coe.choicesMax() : modes.size());
        for (int x = maxX; x >= Math.max(1, coe.choicesRequired()); x--) {
            OptionalInt encoding = coe.encodingOf(
                    IntStream.range(0, x).mapToObj(i -> modes.get(i % modes.size())).toList());
            if (encoding.isPresent()) {
                return new ModalCastPlan(encoding.getAsInt(), null);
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
     * Likewise a split card's half is only valid when that half's own timing allows casting it now.
     */
    private boolean isModalModeValid(GameData gameData, Card card, int optionIndex,
                                     ChooseOneEffect.ChooseOneOption option) {
        if (isModalDoubleFacedBackFaceOption(card, optionIndex)
                && !actionAvailabilityService.isCardPlayable(gameData, aiPlayer.getId(), card.getBackFaceCard(),
                manaManager.buildVirtualManaPool(gameData, aiPlayer.getId()), 0)) {
            return false;
        }
        if (!canCastModeWithTimingNow(gameData, card, optionIndex)) {
            return false;
        }
        for (CardEffect modeEffect : option.effects()) {
            if (modeEffect instanceof ReturnTargetCardsFromGraveyardToHandEffect returnEffect
                    && !hasEnoughGraveyardReturnTargets(gameData, card, returnEffect)) {
                return false;
            }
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
                ? ChooseOneEffect.encodeModeSelection(coe.choicesRequired(), coe.choicesMax(), new int[]{optionIndex})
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
                    if (targets.size() == targetLimit) {
                        return targets;
                    }
                }
            }
        }
        return targets;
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
                if (targets.size() == targetLimit) {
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
                        if (targets.size() == targetLimit) {
                            return targets;
                        }
                    }
                }
            }
        }
        return targets;
    }

    /**
     * Taps lands (and creature-mana producers if needed) to pay for the given spell
     * before sending a PlayCardRequest. Must be called before handlePlayCard so the
     * actual mana pool satisfies the playability check in SpellCastingService.
     *
     * @return true if the payment opened input or put a triggered ability on the stack,
     *         meaning the caller should abort the spell cast and let the new decision resolve first.
     */
    protected boolean tapManaForSpell(GameData gameData, Card card, Integer xValue) {
        return tapManaForSpell(gameData, card, xValue, 0);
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
     * doesn't model X, so it would only ever activate them as a pointless X=0 no-op.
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

    protected boolean tapManaForSpell(GameData gameData, Card card, Integer xValue, int targetingTax) {
        return tapManaForSpell(gameData, card, xValue, targetingTax, 0);
    }

    /**
     * Selects the fewest creatures to sacrifice for an optional creature-sacrifice cost reduction (Torgaar) that make
     * the spell payable with {@code pool}: picked by {@link #costPlanner} from the creatures the engine lets the cast
     * sacrifice for it ({@link CastingCostService#costCandidates}), the cheapest first. Returns an empty plan for
     * ordinary spells and null when even all of those creatures cannot make the spell payable.
     */
    protected CostReductionPlan selectCostReductionPlan(
            GameData gameData, Card card, Integer xValue, int targetingTax, int delveReduction,
            ManaPool pool) {
        SacrificeCreaturesForCostReductionEffect reductionEffect = card.getStaticEffects().stream()
                .filter(SacrificeCreaturesForCostReductionEffect.class::isInstance)
                .map(SacrificeCreaturesForCostReductionEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (reductionEffect == null) {
            return CostReductionPlan.none();
        }
        String manaCost = manaCostForSpell(gameData, card, xValue);
        if (manaCost == null || pool == null) {
            return null;
        }

        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                + targetingTax - delveReduction;
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        Integer paidX = paidXValue(card, xValue);
        int effectiveXValue = paidX != null ? paidX : 0;
        CostCandidates sacrifices = reductionSacrificeCandidates(gameData, card, effectiveXValue);
        int available = sacrifices == null ? 0 : sacrifices.permanents().size();
        ManaSpendContext context = spellContext(gameData, pool, card, effectiveXValue);
        for (int count = 0; count <= available; count++) {
            int reduction = count * reductionEffect.reductionPerCreature();
            int remainingModifier = costModifier - reduction;
            boolean canPay = cost.hasX()
                    ? cost.canPay(pool, context, effectiveXValue, remainingModifier)
                    : cost.canPay(pool, context, remainingModifier);
            if (canPay && (!card.isRequiresCreatureMana()
                    || cost.canPayCreatureOnly(pool, context, remainingModifier))
                    && (!card.isRequiresBasicLandMana()
                    || cost.canPayBasicLandOnly(pool, context, effectiveXValue, remainingModifier))) {
                if (count == 0) {
                    return CostReductionPlan.none();
                }
                List<UUID> chosen = costPlanner().choose(gameData, aiPlayer.getId(), card, taking(sacrifices, count));
                return chosen == null ? null : new CostReductionPlan(chosen, reduction);
            }
        }
        return null;
    }

    /**
     * The creatures the engine lets the AI's cast of {@code card}, with X {@code xValue}, sacrifice for its
     * creature-sacrifice cost reduction (those it could sacrifice for a cost and choose); null when it offers none.
     */
    private CostCandidates reductionSacrificeCandidates(GameData gameData, Card card, int xValue) {
        UUID playerId = aiPlayer.getId();
        AiCostPlanner planner = costPlanner();
        for (CostCandidates part : castingCostService.costCandidates(gameData, playerId, card.getId(),
                new CastCosts.CastChoices(null, null, false, false), xValue)) {
            if (planner.costRecord(gameData, playerId, card, part.key())
                    instanceof SacrificeCreaturesForCostReductionEffect) {
                return part;
            }
        }
        return null;
    }

    protected boolean tapManaForSpell(GameData gameData, Card card, Integer xValue,
                                      int targetingTax, int delveReduction) {
        if (shouldUseAlternateHandCast(gameData, card, xValue, targetingTax)) {
            return tapManaForAlternateHandCast(gameData, card, targetingTax, Set.of());
        }
        String manaCost = manaCostForSpell(gameData, card, xValue);
        if (manaCost == null) return false;
        CostReductionPlan costReductionPlan = selectCostReductionPlan(
                gameData, card, xValue, targetingTax, delveReduction,
                manaManager.buildVirtualManaPool(gameData, aiPlayer.getId()));
        if (costReductionPlan == null) return false;
        return tapManaForSpell(gameData, card, xValue, targetingTax, delveReduction,
                costReductionPlan.reduction());
    }

    protected boolean tapManaForSpell(GameData gameData, Card card, Integer xValue,
                                      int targetingTax, int delveReduction, int costReduction) {
        return tapManaForSpell(gameData, card, xValue, targetingTax, delveReduction,
                costReduction, Set.of());
    }

    protected Set<UUID> reservedSpellCostPermanentIds(
            List<CostPayment> costPayments, BeholdSelection beholdSelection,
            CostReductionPlan costReductionPlan) {
        Set<UUID> reservedIds = new HashSet<>();
        if (costPayments != null) {
            costPayments.forEach(payment -> reservedIds.addAll(payment.permanentIds()));
        }
        if (beholdSelection != null && beholdSelection.permanentId() != null) {
            reservedIds.add(beholdSelection.permanentId());
        }
        if (costReductionPlan != null) {
            reservedIds.addAll(costReductionPlan.permanentIds());
        }
        return Set.copyOf(reservedIds);
    }

    /**
     * Returns permanents that must remain unchanged while the AI prepares a spell cast, including
     * announced cast-time targets and permanents selected for additional costs or cost reductions.
     * Targets belonging only to an enter-the-battlefield ability are not reserved because tapping
     * one for mana does not change whether the spell itself can be cast.
     */
    protected Set<UUID> reservedSpellPaymentPermanentIds(
            Card card, UUID targetId, List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
            List<CostPayment> costPayments, BeholdSelection beholdSelection,
            CostReductionPlan costReductionPlan) {
        Set<UUID> reservedIds = new HashSet<>(reservedSpellCostPermanentIds(
                costPayments, beholdSelection, costReductionPlan));
        if (EffectResolution.needsSpellCastTarget(card)) {
            if (targetId != null) {
                reservedIds.add(targetId);
            }
            if (targetIds != null) {
                reservedIds.addAll(targetIds);
            }
        }
        if (damageAssignments != null) {
            reservedIds.addAll(damageAssignments.keySet());
        }
        return Set.copyOf(reservedIds);
    }

    protected boolean canPayManaForSpell(GameData gameData, Card card, Integer xValue,
                                          int targetingTax, int delveReduction, int costReduction,
                                          Set<UUID> excludedPermanentIds) {
        if (shouldUseAlternateHandCast(gameData, card, xValue, targetingTax)) {
            return true;
        }
        String manaCost = manaCostForSpell(gameData, card, xValue);
        if (manaCost == null) {
            return false;
        }
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        Integer paidX = paidXValue(card, xValue);
        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                + targetingTax - delveReduction - costReduction;
        ManaPaidFor.Spell paidFor = spellPaidFor(card, paidX);
        if (card.isRequiresBasicLandMana()) {
            return manaManager.canPayBasicLandCost(gameData, aiPlayer.getId(), cost, costModifier, paidFor);
        }
        if (card.isRequiresCreatureMana()) {
            return manaManager.canPayCost(gameData, aiPlayer.getId(), cost, costModifier,
                    true, excludedPermanentIds, paidFor);
        }
        if (hasConvokeAbility(gameData, card)) {
            Map<UUID, ManaColor> convokeContributions = new LinkedHashMap<>();
            for (Permanent permanent : gameData.playerBattlefields
                    .getOrDefault(aiPlayer.getId(), List.of())) {
                if (!permanent.isTapped() && gameQueryService.isCreature(gameData, permanent)) {
                    convokeContributions.put(permanent.getId(), convokeManaColor(gameData, permanent));
                }
            }
            int additionalGenericCost = costModifier
                    + (cost.hasX() && paidX != null ? paidX : 0);
            return manaManager.canPayCostWithConvoke(gameData, aiPlayer.getId(), cost,
                    additionalGenericCost, excludedPermanentIds, convokeContributions, paidFor);
        }
        if (cost.hasX() && paidX != null) {
            return manaManager.canPayXCost(gameData, aiPlayer.getId(), card, cost, paidX,
                    costModifier, excludedPermanentIds, paidFor);
        }
        return manaManager.canPayCost(gameData, aiPlayer.getId(), cost, costModifier,
                false, excludedPermanentIds, paidFor)
                || permanentAlternativeManaCostToPlan(gameData, card, costModifier, excludedPermanentIds) != null;
    }

    /**
     * The mana of a permanent's alternative cost (Jodah's or Fist of Suns' {W}{U}{B}{R}{G}, Kentaro's {N}) the AI
     * pays {@code card} with when its mana sources can pay that but not the card's own mana cost; the cast names it
     * ({@link #permanentAlternativeCostToName}). {@code null} for a card cast with X, with a free cast, or paid with
     * restricted mana.
     */
    private ManaCost permanentAlternativeManaCostToPlan(GameData gameData, Card card, int costModifier,
                                                        Set<UUID> excludedPermanentIds) {
        String baseManaCost = gameData.baseManaCostOf(card);
        if (baseManaCost == null || new ManaCost(baseManaCost).hasX()
                || card.isRequiresBasicLandMana() || card.isRequiresCreatureMana()
                || hasConvokeAbility(gameData, card)
                || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, aiPlayer.getId(), card)) {
            return null;
        }
        return gameQueryService.handAlternativeCosts(gameData, aiPlayer.getId(), card, null).stream()
                .filter(HandAlternativeCost::paidAsManaPayment)
                .flatMap(cost -> cost.cast().getCost(ManaCastingCost.class).stream())
                .filter(mana -> !mana.treasureManaOnly())
                .map(mana -> new ManaCost(mana.manaCost()))
                .filter(cost -> manaManager.canPayCost(gameData, aiPlayer.getId(), cost, costModifier,
                        false, excludedPermanentIds, new ManaPaidFor.Spell(card)))
                .findFirst().orElse(null);
    }

    protected boolean tapManaForSpell(GameData gameData, Card card, Integer xValue,
                                      int targetingTax, int delveReduction, int costReduction,
                                      Set<UUID> excludedPermanentIds) {
        if (shouldUseAlternateHandCast(gameData, card, xValue, targetingTax)) {
            return tapManaForAlternateHandCast(gameData, card, targetingTax, excludedPermanentIds);
        }
        // A free cast (Omniscience) with no X paid waives the mana cost but not additional mana costs or increases
        // (CR 118.9, 601.2f), and the AI never declines it.
        Integer announcedX = paidXValue(card, xValue);
        String manaCost = (announcedX == null || announcedX == 0)
                && castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, aiPlayer.getId(), card)
                ? selectedAdditionalModeManaCost(card, xValue)
                : manaCostForSpell(gameData, card, xValue);
        if (manaCost == null) return false;
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                + targetingTax - delveReduction - costReduction;
        AiManaManager.ManaTapAction tap = manaTapAction();
        int stackSizeBeforePayment = gameData.stack.size();
        Integer paidX = paidXValue(card, xValue);
        ManaPaidFor.Spell paidFor = spellPaidFor(card, paidX);

        if (card.isRequiresBasicLandMana()) {
            manaManager.tapBasicLandsForCostExcluding(gameData, aiPlayer.getId(), cost,
                    costModifier, tap, excludedPermanentIds, paidFor);
            return paymentOpenedDecisionWindow(gameData, stackSizeBeforePayment);
        }
        if (card.isRequiresCreatureMana()) {
            manaManager.tapCreaturesForCostExcluding(gameData, aiPlayer.getId(), cost,
                    costModifier, tap, excludedPermanentIds, paidFor);
            return paymentOpenedDecisionWindow(gameData, stackSizeBeforePayment);
        }

        if (cost.hasX() && paidX != null) {
            manaManager.tapLandsForXSpellExcluding(gameData, aiPlayer.getId(), card, cost,
                    paidX, costModifier, tap, excludedPermanentIds, paidFor);
        } else {
            ManaCost alternative = manaManager.canPayCost(gameData, aiPlayer.getId(), cost, costModifier,
                    false, excludedPermanentIds, paidFor)
                    ? null : permanentAlternativeManaCostToPlan(gameData, card, costModifier, excludedPermanentIds);
            manaManager.tapLandsForCostExcluding(gameData, aiPlayer.getId(), alternative != null ? alternative : cost,
                    costModifier, tap, false, excludedPermanentIds, paidFor);
        }
        return paymentOpenedDecisionWindow(gameData, stackSizeBeforePayment);
    }

    private boolean paymentOpenedDecisionWindow(GameData gameData, int stackSizeBeforePayment) {
        return gameData.status != GameStatus.RUNNING
                || gameData.interaction.isAwaitingInput()
                || gameData.stack.size() > stackSizeBeforePayment;
    }

    /**
     * Selects the creatures or artifacts to tap for convoke or improvise that let the spell's remaining mana cost be
     * paid with the current mana pool. Mana is tapped first so permanents that also produce mana cannot be announced
     * for both costs. For convoke the AI takes the fewest creatures the engine names for the cast
     * ({@link CastingCostService#convokeCandidates}) when they pay what this AI still owes (its targeting tax and
     * delve included); otherwise it takes the smallest prefix of the engine's candidates, then of its untapped
     * artifacts for improvise, that pays it, dropping the ones the payment doesn't need. Only permanents the engine
     * lets the cast tap are named: untapped, free to tap and choosable (CR 702.51a, 702.126a).
     *
     * @return the selected permanent IDs, an empty list when no assistance is needed, or
     * {@code null} when the current state cannot pay the cost with any legal selection
     */
    protected List<UUID> selectConvokeCreatureIds(GameData gameData, Card card, Integer xValue,
                                                   int targetingTax, int delveReduction) {
        String manaCost = manaCostForSpell(gameData, card, xValue);
        if (!hasConvokeAbility(gameData, card) || manaCost == null) {
            return List.of();
        }

        ManaPool pool = gameData.playerManaPools.get(aiPlayer.getId());
        if (pool == null) {
            return null;
        }

        int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card)
                + targetingTax;
        ManaCost cost = effectiveManaCost(gameData, card, manaCost);
        Integer paidX = paidXValue(card, xValue);
        int additionalGenericCost = costModifier
                + (cost.hasX() && paidX != null ? paidX : 0) - delveReduction;
        ManaSpendContext context = spellContext(gameData, pool, card, cost.hasX() && paidX != null ? paidX : 0);
        if (cost.canPayWithConvoke(pool, context, additionalGenericCost, new ArrayList<>())) {
            return List.of();
        }

        boolean canConvoke = card.getKeywords().contains(Keyword.CONVOKE)
                || hasGrantedConvokeAbility(gameData, card);
        boolean canImprovise = card.getKeywords().contains(Keyword.IMPROVISE);
        List<UUID> candidates = new ArrayList<>();
        if (canConvoke) {
            CastCostQuestions.ConvokeCandidates convoke = castingCostService.convokeCandidates(gameData,
                    aiPlayer.getId(), card.getId(), new CastCosts.CastChoices(null, null, false, false),
                    paidX != null ? paidX : 0);
            if (convoke != null) {
                if (!canImprovise) {
                    List<UUID> fewest = new ArrayList<>(convoke.fewest());
                    List<ManaColor> contributions = new ArrayList<>(fewest.stream()
                            .map(id -> convokeManaColor(gameData, gameQueryService.findPermanentById(gameData, id)))
                            .toList());
                    if (cost.canPayWithConvoke(pool, context, additionalGenericCost, contributions)) {
                        dropRedundantConvokeSources(cost, pool, context, additionalGenericCost, fewest, contributions);
                        return List.copyOf(fewest);
                    }
                }
                candidates.addAll(convoke.candidates());
            }
        }
        if (canImprovise) {
            gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of()).stream()
                    .filter(permanent -> !permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                            && gameQueryService.isArtifact(gameData, permanent)
                            && !gameQueryService.cantBeChosen(gameData, permanent)
                            && !candidates.contains(permanent.getId()))
                    .forEach(permanent -> candidates.add(permanent.getId()));
        }

        List<UUID> selectedIds = new ArrayList<>();
        List<ManaColor> contributions = new ArrayList<>();
        for (UUID id : candidates) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            selectedIds.add(id);
            contributions.add(canConvoke && gameQueryService.isCreature(gameData, permanent)
                    ? convokeManaColor(gameData, permanent) : null);
            if (cost.canPayWithConvoke(pool, context, additionalGenericCost, contributions)) {
                dropRedundantConvokeSources(cost, pool, context, additionalGenericCost, selectedIds, contributions);
                return List.copyOf(selectedIds);
            }
        }
        return null;
    }

    /**
     * Removes permanents the payment doesn't need from a selection that already pays the cost.
     * Each convoked creature or improvised artifact pays for one mana of the total cost
     * (CR 702.51a, CR 702.126a), so the engine rejects a selection whose other members alone
     * would pay it. A battlefield-order prefix can include such permanents, for example white
     * creatures picked before the blue ones a {U}{U} cost needs while floating mana already pays
     * the generic part.
     */
    private void dropRedundantConvokeSources(ManaCost cost, ManaPool pool, ManaSpendContext context,
                                             int additionalGenericCost, List<UUID> selectedIds,
                                             List<ManaColor> contributions) {
        for (int i = 0; i < selectedIds.size(); ) {
            List<ManaColor> withoutSource = new ArrayList<>(contributions);
            withoutSource.remove(i);
            if (cost.canPayWithConvoke(pool, context, additionalGenericCost, withoutSource)) {
                selectedIds.remove(i);
                contributions.remove(i);
            } else {
                i++;
            }
        }
    }

    protected int countUntappedConvokeCreatures(GameData gameData, Card card) {
        if (!hasConvokeAbility(gameData, card)) {
            return 0;
        }
        return (int) gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of()).stream()
                .filter(permanent -> !permanent.isTapped())
                .filter(permanent -> (card.getKeywords().contains(Keyword.CONVOKE)
                        || hasGrantedConvokeAbility(gameData, card))
                        && gameQueryService.isCreature(gameData, permanent)
                        || card.getKeywords().contains(Keyword.IMPROVISE)
                        && gameQueryService.isArtifact(gameData, permanent))
                .count();
    }

    private boolean hasConvokeAbility(GameData gameData, Card card) {
        if (card.getKeywords().contains(Keyword.CONVOKE)
                || card.getKeywords().contains(Keyword.IMPROVISE)) {
            return true;
        }
        return hasGrantedConvokeAbility(gameData, card);
    }

    private boolean hasGrantedConvokeAbility(GameData gameData, Card card) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(aiPlayer.getId());
        if (battlefield == null) {
            return false;
        }
        for (Permanent permanent : battlefield) {
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (effect instanceof SpellCastingAbilityGrantingEffect grant
                        && grant.grantedAbility() == Keyword.CONVOKE
                        && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData)) {
                    return true;
                }
            }
        }
        return false;
    }

    private ManaColor convokeManaColor(GameData gameData, Permanent permanent) {
        Set<CardColor> colors = gameQueryService.getEffectiveColors(gameData, permanent);
        if (colors != null) {
            for (CardColor color : colors) {
                ManaColor manaColor = ManaColor.fromCode(color.getCode());
                if (manaColor != null) {
                    return manaColor;
                }
            }
        }
        CardColor color = gameQueryService.getEffectiveColor(gameData, permanent);
        return color != null ? ManaColor.fromCode(color.getCode()) : null;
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
