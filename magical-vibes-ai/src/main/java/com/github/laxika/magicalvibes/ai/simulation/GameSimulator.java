package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.ai.AiCombatTax;
import com.github.laxika.magicalvibes.ai.AiCostPayment;
import com.github.laxika.magicalvibes.ai.ManaBill;
import com.github.laxika.magicalvibes.ai.PaymentResult;
import com.github.laxika.magicalvibes.ai.PaymentWorth;
import com.github.laxika.magicalvibes.ai.cost.AiCostPlanner;
import com.github.laxika.magicalvibes.ai.cost.CastCostChoice;
import com.github.laxika.magicalvibes.ai.cost.CostValuation;
import com.github.laxika.magicalvibes.ai.interaction.AbilitySacrificeChoice;
import com.github.laxika.magicalvibes.ai.interaction.ChosenCardUse;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.ai.interaction.ReplacementOrderChoice;
import com.github.laxika.magicalvibes.ai.AbilityPlay;
import com.github.laxika.magicalvibes.ai.AiCastPayment;
import com.github.laxika.magicalvibes.ai.AiManaManager;
import com.github.laxika.magicalvibes.ai.AiUtils;
import com.github.laxika.magicalvibes.ai.BoardEvaluator;
import com.github.laxika.magicalvibes.ai.CombatDamageAssignmentHeuristic;
import com.github.laxika.magicalvibes.ai.CombatSimulator;
import com.github.laxika.magicalvibes.ai.ExactXTargets;
import com.github.laxika.magicalvibes.ai.SizeGatedRemovalPump;
import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.ai.TargetPolarity;
import com.github.laxika.magicalvibes.ai.TargetPolarityClassifier;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.combat.block.CombatBlockService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import static com.github.laxika.magicalvibes.service.ActingSeat.senderFor;

/**
 * Provides MCTS simulation capabilities using the headless Spring engine context.
 *
 * Key responsibilities:
 * - Enumerate legal actions for a given game state and player
 * - Apply actions to a (copied) game state
 * - Auto-resolve opponent decisions using heuristics
 * - Detect terminal states
 */
@Slf4j
public class GameSimulator {

    /**
     * Budget of greedy opponent creature casts per simulation state. Unbounded
     * development halves MCTS throughput (every extra creature inflates the combat
     * simulations in each rollout) and drowns the root-action reward signal in
     * determinization noise — measured to flip correct casts into passes at the
     * production time budget. The budget must also be independent of the MCTS
     * player's actions (e.g. a board-emptiness condition would punish exactly the
     * board-clearing plays), so it is a flat per-simulation-state allowance.
     */
    private static final int MAX_OPPONENT_CASTS_PER_ROLLOUT = 1;

    /**
     * Tracks the opponent cast budget per {@link GameData}. Keyed weakly by the
     * determinized copy each MCTS iteration works on, so the budget resets for
     * every rollout and entries vanish with the discarded copies.
     */
    private final Map<GameData, Integer> opponentRolloutCasts =
            Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Cap on enumerated targets per spell and on double-block pair options. MCTS
     * runs on a time budget, so excessive root branching dilutes visits per action;
     * these caps keep the added choices (top creatures + face, cheapest sufficient
     * double-blocks) without flooding the tree.
     */
    private static final int MAX_TARGET_CANDIDATES = 3;
    private static final int MAX_DOUBLE_BLOCK_PAIRS = 3;
    /** Cap on the casts from the player's own graveyard, which an effect may open whole (Yawgmoth's Will). */
    private static final int MAX_GRAVEYARD_CASTS = 6;
    /** Caps list-pick enumeration so huge lists (e.g. card-name choices) don't blow up the tree. */
    private static final int MAX_LIST_OPTIONS = 8;
    /** Cap on the steps the simulated opponent answers for one cast before giving it up. */
    private static final int MAX_CAST_STEP_ANSWERS = 20;

    private final GameService gameService;
    private final RulesEventPipeline rulesEventPipeline;
    private final GameQueryService gameQueryService;
    private final BlockLegalityService blockLegalityService;
    private final CombatBlockService combatBlockService;
    private final CastingPermissionService castingPermissionService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameActionAvailabilityService actionAvailabilityService;
    private final com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    private final AiManaManager manaManager;
    private final GameRegistry gameRegistry;
    private final BoardEvaluator boardEvaluator;
    private final SpellEvaluator spellEvaluator;
    private final CombatSimulator combatSimulator;
    private final CombatAttackService combatAttackService;
    private final TargetPolarityClassifier polarityClassifier;
    private final AmountEvaluationService amountEvaluationService;
    private final SizeGatedRemovalPump sizeGatedRemovalPump;
    private final ValidTargetService validTargetService;
    private final CastStepPolicy castStepPolicy;
    private final CastCostChoice castCosts;
    private final AiCostPayment costPayment;
    private final AiCombatTax combatTax;

    GameSimulator(GameService gameService,
                  GameQueryService gameQueryService,
                  BlockLegalityService blockLegalityService,
                  GameActionAvailabilityService actionAvailabilityService,
                  com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService,
                  GameRegistry gameRegistry,
                  CombatAttackService combatAttackService,
                  ValidTargetService validTargetService,
                  CombatBlockService combatBlockService,
                  CastingPermissionService castingPermissionService,
                  CastTargetSupport castTargetSupport,
                  RulesEventPipeline rulesEventPipeline) {
        this.rulesEventPipeline = rulesEventPipeline;
        this.gameService = gameService;
        this.gameQueryService = gameQueryService;
        this.blockLegalityService = blockLegalityService;
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.actionAvailabilityService = actionAvailabilityService;
        this.castingCostService = castingCostService;
        this.gameRegistry = gameRegistry;
        this.combatAttackService = combatAttackService;
        this.manaManager = new AiManaManager(gameQueryService, actionAvailabilityService.potentialManaService(),
                actionAvailabilityService.manaSpendRules());
        this.boardEvaluator = new BoardEvaluator(gameQueryService);
        this.spellEvaluator = new SpellEvaluator(gameQueryService, boardEvaluator,
                actionAvailabilityService.manaSpendRules(), validTargetService);
        this.combatSimulator = new CombatSimulator(gameQueryService, blockLegalityService, boardEvaluator);
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        this.polarityClassifier = new TargetPolarityClassifier(amountEvaluationService);
        this.sizeGatedRemovalPump = new SizeGatedRemovalPump(gameQueryService, amountEvaluationService);
        this.validTargetService = validTargetService;
        this.combatBlockService = combatBlockService;
        this.castingPermissionService = castingPermissionService;
        AiCostPlanner costPlanner = new AiCostPlanner(gameQueryService, castingCostService, manaManager,
                CostValuation.byValue(spellEvaluator));
        this.castCosts = new CastCostChoice(gameQueryService, actionAvailabilityService, castingCostService,
                costPlanner, false);
        this.costPayment = new AiCostPayment(manaManager, gameQueryService, validTargetService);
        this.combatTax = new AiCombatTax(manaManager, gameQueryService, castingCostService, combatAttackService,
                blockLegalityService);
        this.castStepPolicy = new CastStepPolicy(gameService, gameQueryService,
                new AiCastPayment(manaManager, gameQueryService, castingCostService),
                polarityClassifier, sizeGatedRemovalPump, costPlanner, castTargetSupport);
    }


    /**
     * The ids of the cards on top of a library {@code playerId} can see
     * ({@link CastingPermissionService#libraryTopsVisibleTo}), in the game and in every game it is a subgame of.
     */
    public Set<UUID> visibleLibraryTops(GameData gd, UUID playerId) {
        Set<UUID> cardIds = new HashSet<>();
        for (GameData frame : gd.session.frames()) {
            for (UUID ownerId : castingPermissionService.libraryTopsVisibleTo(frame, playerId)) {
                List<Card> library = frame.playerDecks.getOrDefault(ownerId, List.of());
                if (!library.isEmpty()) {
                    cardIds.add(library.getFirst().getId());
                }
            }
        }
        return cardIds;
    }

    /**
     * Returns the list of legal actions for the given player in the current game state.
     */
    public List<SimulationAction> getLegalActions(GameData gd, UUID playerId) {
        if (gd.session.active() != gd) return getLegalActions(gd.session.active(), playerId);
        List<SimulationAction> actions = new ArrayList<>();

        PendingInteraction awaitingInput = gd.interaction.activeInteraction();

        if (awaitingInput == null) {
            // Normal priority — can cast spells or pass
            boolean isMainPhase = gd.currentStep == TurnStep.PRECOMBAT_MAIN
                    || gd.currentStep == TurnStep.POSTCOMBAT_MAIN;
            boolean isActivePlayer = playerId.equals(gd.activePlayerId);

            if (isMainPhase && isActivePlayer && gd.stack.isEmpty()) {
                ManaPool virtualPool = manaManager.buildVirtualManaPoolForCast(gd, playerId);
                actions.addAll(enumerateCastableSpells(gd, playerId, virtualPool));
                actions.addAll(enumerateZoneCasts(gd, playerId, virtualPool));
            }
            actions.addAll(enumerateActivatedAbilities(gd, playerId));
            // Always can pass priority
            actions.add(new SimulationAction.PassPriority());
            return actions;
        }

        CastStepPrompt castStep = CastStepPrompt.of(gd);
        if (castStep != null && castStep.branching() && playerId.equals(awaitingInput.decidingPlayerId())) {
            List<SimulationAction> stepActions = castStepActions(gd, playerId, castStep);
            if (!stepActions.isEmpty()) {
                return stepActions;
            }
        }

        switch (awaitingInput) {
            case PendingInteraction.AttackerDeclaration ignored -> {
                List<Integer> availableIndices = AiUtils.attackableIndices(gd, playerId, combatAttackService);
                List<Integer> mustAttackIndices =
                        AiUtils.mustAttackIndices(gd, playerId, availableIndices, combatAttackService);
                // "All-in" excludes creatures that assign no combat damage (power <= 0, CR 510.1a)
                List<Integer> allInIndices = combatSimulator.filterZeroPowerAttackers(
                        gd, playerId, availableIndices, mustAttackIndices);
                // Use CombatSimulator to find best attackers, then also offer empty/must-only attack
                List<Integer> bestAttackers = combatSimulator.findBestAttackers(gd, playerId, availableIndices, mustAttackIndices);
                // No attack but by the creatures that must attack (or, when only "at least one creature" must, by
                // the one declareAttackers adds)
                actions.add(new SimulationAction.DeclareAttackers(mustAttackIndices));
                if (!bestAttackers.isEmpty() && !bestAttackers.equals(mustAttackIndices)) {
                    actions.add(new SimulationAction.DeclareAttackers(bestAttackers));
                }
                // Also try all-in attack if different from best
                if (!allInIndices.isEmpty() && !allInIndices.equals(bestAttackers)
                        && !allInIndices.equals(mustAttackIndices)) {
                    actions.add(new SimulationAction.DeclareAttackers(allInIndices));
                }
                // Also try holding back the biggest creature as a defender: the best
                // set minus its highest-power member (must-attackers stay included).
                if (bestAttackers.size() >= 2) {
                    List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
                    int holdBackIdx = -1;
                    int holdBackPower = -1;
                    for (int idx : bestAttackers) {
                        if (mustAttackIndices.contains(idx)) continue;
                        int power = gameQueryService.getEffectivePower(gd, battlefield.get(idx));
                        if (power > holdBackPower) {
                            holdBackPower = power;
                            holdBackIdx = idx;
                        }
                    }
                    if (holdBackIdx >= 0) {
                        List<Integer> holdBack = new ArrayList<>(bestAttackers);
                        holdBack.remove(Integer.valueOf(holdBackIdx));
                        boolean duplicate = actions.stream()
                                .anyMatch(a -> a instanceof SimulationAction.DeclareAttackers da
                                        && da.attackerIndices().equals(holdBack));
                        if (!duplicate) {
                            actions.add(new SimulationAction.DeclareAttackers(holdBack));
                        }
                    }
                }
            }
            case PendingInteraction.BlockerDeclaration ignored -> {
                // Offer diverse blocking options for MCTS to explore:
                // 1) No blocking at all
                actions.add(new SimulationAction.DeclareBlockers(List.of()));

                // 2) Best blocking from CombatSimulator (greedy heuristic)
                List<int[]> bestBlockers = findBestBlockerAssignments(gd, playerId);
                if (!bestBlockers.isEmpty()) {
                    actions.add(new SimulationAction.DeclareBlockers(bestBlockers));
                }

                // 3) Individual "block only the biggest attacker" per blocker —
                //    lets MCTS discover partial blocking strategies (e.g. trade one
                //    blocker on the biggest threat, keep others for next turn).
                UUID oppId = getOpponentId(gd, playerId);
                List<Permanent> oppBf = gd.playerBattlefields.getOrDefault(oppId, List.of());
                List<Permanent> aiBf = gd.playerBattlefields.getOrDefault(playerId, List.of());
                // Find the biggest unblockable-safe attacker (highest power)
                int biggestAttackerIdx = -1;
                int biggestPower = 0;
                for (int i = 0; i < oppBf.size(); i++) {
                    Permanent att = oppBf.get(i);
                    if (att.isAttacking()) {
                        int power = gameQueryService.getEffectivePower(gd, att);
                        if (power > biggestPower) {
                            biggestPower = power;
                            biggestAttackerIdx = i;
                        }
                    }
                }
                if (biggestAttackerIdx >= 0) {
                    List<Integer> availableBlockers = new ArrayList<>();
                    for (int bi = 0; bi < aiBf.size(); bi++) {
                        if (blockLegalityService.canBlock(gd, aiBf.get(bi))) availableBlockers.add(bi);
                    }

                    // For each available blocker, offer "block only the biggest attacker"
                    for (int bi : availableBlockers) {
                        List<int[]> singleBlock = List.of(new int[]{bi, biggestAttackerIdx});
                        // Avoid duplicating an already-added option
                        if (!sameAssignments(singleBlock, bestBlockers)) {
                            actions.add(new SimulationAction.DeclareBlockers(singleBlock));
                        }
                    }

                    // 4) Double-blocks ganging up on the biggest attacker — the greedy
                    //    assignment never proposes them, and against menace they are the
                    //    only legal way to block it at all. Prefer the cheapest pair
                    //    whose combined power still kills it.
                    int attackerToughness = gameQueryService.getEffectiveToughness(gd, oppBf.get(biggestAttackerIdx));
                    List<int[]> killingPairs = new ArrayList<>(); // {blocker1, blocker2, combinedPower}
                    for (int i = 0; i < availableBlockers.size(); i++) {
                        for (int j = i + 1; j < availableBlockers.size(); j++) {
                            int b1 = availableBlockers.get(i);
                            int b2 = availableBlockers.get(j);
                            int combined = gameQueryService.getEffectivePower(gd, aiBf.get(b1))
                                    + gameQueryService.getEffectivePower(gd, aiBf.get(b2));
                            if (combined >= attackerToughness) {
                                killingPairs.add(new int[]{b1, b2, combined});
                            }
                        }
                    }
                    killingPairs.sort(Comparator.comparingInt(pair -> pair[2]));
                    int doubleBlocksAdded = 0;
                    for (int[] pair : killingPairs) {
                        if (doubleBlocksAdded >= MAX_DOUBLE_BLOCK_PAIRS) break;
                        List<int[]> doubleBlock = List.of(
                                new int[]{pair[0], biggestAttackerIdx},
                                new int[]{pair[1], biggestAttackerIdx});
                        if (sameAssignments(doubleBlock, bestBlockers)) continue;
                        actions.add(new SimulationAction.DeclareBlockers(doubleBlock));
                        doubleBlocksAdded++;
                    }
                }
                // Only declarations the engine accepts (CR 509.1b, 509.1c): no block of an attacker that must be
                // blocked, a lone block of a menace attacker. With none left, the requirement-aware search's.
                actions.removeIf(action -> action instanceof SimulationAction.DeclareBlockers db
                        && !obeysBlockRules(gd, db.blockerAssignments()));
                if (actions.isEmpty()) {
                    actions.add(new SimulationAction.DeclareBlockers(findLegalBlockerAssignments(gd, playerId)));
                }
            }
            case PendingInteraction.MayAbilityChoice choice -> {
                ManaBill bill = acceptanceBill(gd, choice);
                if (bill == null || manaManager.canPay(gd, choice.playerId(), bill)) {
                    actions.add(new SimulationAction.MayAbilityChoice(true));
                }
                actions.add(new SimulationAction.MayAbilityChoice(false));
            }
            case PendingInteraction.ColorChoice choice when choice.context() instanceof ChoiceContext.RansomChoice ransom -> {
                ransom.alternatives().stream()
                        .filter(way -> way.question().manaCost() == null
                                || manaManager.canPay(gd, choice.playerId(), ransomBill(gd, choice.playerId(), way)))
                        .map(way -> new SimulationAction.ChooseColor(way.key()))
                        .forEach(actions::add);
                actions.add(new SimulationAction.ChooseColor(ChoiceContext.RansomChoice.DECLINE));
            }
            // Every other kind enumerates generically from the record's legal options
            // (shapes without a SimulationAction mapping fall through to PassPriority
            // below and get resolved heuristically during rollout).
            default -> addOptionsActions(actions, awaitingInput.legalOptions());
        }

        if (actions.isEmpty()) {
            actions.add(new SimulationAction.PassPriority());
        }
        return actions;
    }

    /**
     * A copy of {@code gd}, and of the games it is played in, for this simulator to play on: its triggered abilities go
     * through this simulator's engine. The engine that runs {@code gd} can't take them, as the copy is in no action of
     * its own. Every game a search plays on is one of these copies ({@link GameData#requireBoundEngine}).
     */
    public GameData copyOf(GameData gd) {
        GameData copy = gd.simulationCopy();
        copy.session.frames().forEach(rulesEventPipeline::bindTo);
        return copy;
    }

    /**
     * Applies an action to the game state. The game state is mutated in place.
     * After applying, auto-resolves any pending decisions for other players. Each decision is sent by
     * {@link com.github.laxika.magicalvibes.service.ActingSeat#senderFor}: by the deciding player's controller
     * while another player controls them, since the engine refuses the controlled player's own (CR 724.5).
     */
    public void applyAction(GameData gd, UUID playerId, SimulationAction action) {
        if (gd.session.active() != gd) { applyAction(gd.session.active(), playerId, action); return; }
        // Outside the try: what is thrown in there is taken for an edge case of the simulated game.
        gd.requireBoundEngine();
        Player player = new Player(playerId, gd.playerIdToName.getOrDefault(playerId, "AI"));

        try {
            switch (action) {
                case SimulationAction.BeginCast cast -> gameService.beginCast(gd, senderFor(gd, player), startOf(cast));
                case SimulationAction.BeginZoneCast cast -> beginZoneCast(gd, player, cast.option());
                case SimulationAction.AnswerCastStep answer ->
                        gameService.handleInteractionAnswer(gd, senderFor(gd, player), answer.answer());
                case SimulationAction.PassPriority ignored ->
                        gameService.passPriority(gd, senderFor(gd, player));
                case SimulationAction.DeclareAttackers da ->
                        declareAttackers(gd, player, da.attackerIndices());
                case SimulationAction.DeclareBlockers db -> {
                    List<BlockerAssignment> assignments = db.blockerAssignments().stream()
                            .map(a -> new BlockerAssignment(a[0], a[1]))
                            .toList();
                    declareBlockers(gd, player, assignments);
                }
                case SimulationAction.ChooseCard cc ->
                        gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardIndexChosen(cc.cardIndex()));
                case SimulationAction.ChoosePermanent cp ->
                        gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.PermanentChosen(cp.permanentId()));
                case SimulationAction.ChooseColor col when gd.interaction.activeInteraction()
                        instanceof PendingInteraction.ColorChoice choice
                        && choice.context() instanceof ChoiceContext.RansomChoice ransom ->
                        payRansom(gd, player, ransom.alternatives().stream()
                                .filter(way -> way.key().equals(col.color())).toList());
                case SimulationAction.ChooseColor col ->
                        gameService.handleInteractionAnswer(gd, senderFor(gd, player), listAnswer(gd, col.color()));
                case SimulationAction.MayAbilityChoice mac ->
                        answerMay(gd, player, mac.accept());
                case SimulationAction.ActivateAbility aa ->
                        executeActivatedAbility(gd, player, aa);
            }
        } catch (Exception e) {
            // Simulation may hit edge cases — swallow and continue
            log.trace("Simulation action failed: {}", e.getMessage());
        }

        // Auto-resolve pending decisions for any player (including opponent). The budget
        // covers the simulated opponent's own main-phase land drop and spell casts too.
        autoResolveDecisions(gd, playerId, 30);
    }

    /**
     * Returns true if the game is over (finished or a player is at 0 or less life).
     */
    public boolean isTerminal(GameData gd) {
        gd = gd.session.root();
        if (gd.session.depth() > 0) return gd.status == GameStatus.FINISHED;
        if (gd.status == GameStatus.FINISHED) return true;
        for (UUID pid : gd.orderedPlayerIds) {
            if (gd.getLife(pid) <= 0) return true;
        }
        return false;
    }

    /**
     * Evaluates the game state from the AI's perspective, normalized to [0, 1].
     * 1.0 = AI wins, 0.0 = opponent wins, 0.5 = even.
     */
    public double evaluate(GameData gd, UUID aiPlayerId) {
        if (gd.session.active() != gd) return evaluate(gd.session.active(), aiPlayerId);
        double raw = boardEvaluator.evaluateMctsHorizon(gd, aiPlayerId);
        // Normalize using sigmoid-like function: map (-inf, inf) to (0, 1)
        return 1.0 / (1.0 + Math.exp(-raw / 50.0));
    }

    public GameQueryService getGameQueryService() {
        return gameQueryService;
    }

    public SpellEvaluator getSpellEvaluator() {
        return spellEvaluator;
    }

    public GameService getGameService() {
        return gameService;
    }

    // ===== Private helpers =====

    /**
     * Auto-resolves any pending interactions using heuristic decisions.
     * Loops until no more decisions are pending or max iterations reached.
     */
    private void autoResolveDecisions(GameData gd, UUID mctsPlayerId, int maxIterations) {
        for (int i = 0; i < maxIterations; i++) {
            gd = gd.session.active();
            if (gd.status == GameStatus.MULLIGAN) {
                for (UUID seat : List.copyOf(gd.orderedPlayerIds)) {
                    if (!gd.playerKeptHand.contains(seat)) gameService.keepHand(gd, new Player(seat, gd.playerIdToName.get(seat)));
                    if (gd.session.active() != gd) break;
                }
                continue;
            }
            if (isTerminal(gd)) return;

            PendingInteraction awaiting = gd.interaction.activeInteraction();
            if (awaiting == null) {
                // Check if we need to pass priority for the non-MCTS player
                UUID priorityHolder = getPriorityPlayer(gd);
                if (priorityHolder != null && !priorityHolder.equals(mctsPlayerId)) {
                    Player oppPlayer = new Player(priorityHolder, gd.playerIdToName.getOrDefault(priorityHolder, "opp"));
                    // Greedy opponent policy: during its own main phase the simulated
                    // opponent plays a land and casts spells instead of always passing,
                    // so rollouts don't see a frozen opponent board.
                    if (isOpponentSorceryWindow(gd, priorityHolder)) {
                        if (tryOpponentPlayLand(gd, oppPlayer)) continue;
                        if (opponentRolloutCasts.getOrDefault(gd, 0) < MAX_OPPONENT_CASTS_PER_ROLLOUT
                                && tryOpponentCastSpell(gd, oppPlayer)) {
                            opponentRolloutCasts.merge(gd, 1, Integer::sum);
                            continue;
                        }
                    }
                    try {
                        gameService.passPriority(gd, senderFor(gd, oppPlayer));
                    } catch (Exception e) {
                        return;
                    }
                    continue;
                }
                return; // MCTS player's turn to decide
            }

            // Determine which player the interaction is for
            UUID interactionPlayer = getInteractionPlayer(gd);
            if (interactionPlayer == null) return;
            if (interactionPlayer.equals(mctsPlayerId) && isSearchedCastStep(gd, mctsPlayerId)) {
                return; // The MCTS player's own cast decision: the search answers it
            }

            Player resolvePlayer = new Player(interactionPlayer, gd.playerIdToName.getOrDefault(interactionPlayer, "AI"));

            try {
                resolveInteraction(gd, resolvePlayer, awaiting);
            } catch (Exception e) {
                log.trace("Auto-resolve failed: {}", e.getMessage());
                return;
            }
        }
    }

    /**
     * Enumerates the sorcery-speed spells the MCTS player could cast right now, one {@link SimulationAction.BeginCast}
     * per card: its targets, X and other choices are asked by the engine's cast session as the cast goes on, and the
     * search answers the ones that branch ({@link #castStepActions}).
     */
    private List<SimulationAction.BeginCast> enumerateCastableSpells(GameData gd, UUID playerId,
                                                                    ManaPool virtualPool) {
        List<SimulationAction.BeginCast> result = enumerateCastableSpellsFromSource(gd, playerId,
                gd.playerHands.get(playerId), Zone.HAND, playerId, null, virtualPool);
        List<Card> commandZone = gd.playerCommandZones.getOrDefault(playerId, List.of());
        for (Card commander : commandZone) {
            if (!gd.isCommander(commander.getId()) || !gameQueryService.canCastSpellFromZone(
                    gd, commander, Zone.COMMAND, playerId)) continue;
            result.addAll(enumerateCastableSpellsFromSource(gd, playerId, commandZone, Zone.COMMAND, playerId,
                    commander.getId(), virtualPool));
        }
        result.addAll(enumerateCastableSpellsFromHandOf(gd, playerId, gd.handPlayableBy(playerId), virtualPool));
        return result;
    }

    /**
     * The spells {@code playerId} could cast from {@code handOwnerId}'s hand while Sen Triplets lets them, each
     * tagged with that hand's owner; empty without that permission.
     */
    private List<SimulationAction.BeginCast> enumerateCastableSpellsFromHandOf(GameData gd, UUID playerId,
                                                                             UUID handOwnerId, ManaPool virtualPool) {
        if (!gd.canPlayFromHandOf(playerId, handOwnerId)) {
            return List.of();
        }
        return enumerateCastableSpellsFromSource(gd, playerId, gd.playerHands.get(handOwnerId), Zone.HAND,
                handOwnerId, null, virtualPool);
    }

    /**
     * The sorcery-speed spells {@code playerId} could cast from {@code cards}, {@code zoneOwnerId}'s {@code zone}: their
     * own hand, another player's hand Sen Triplets lets them cast from, or their command zone, where only
     * {@code commanderId} is judged.
     */
    private List<SimulationAction.BeginCast> enumerateCastableSpellsFromSource(GameData gd, UUID playerId,
                                                                             List<Card> cards, Zone zone,
                                                                             UUID zoneOwnerId, UUID commanderId,
                                                                             ManaPool virtualPool) {
        List<SimulationAction.BeginCast> castable = new ArrayList<>();
        List<Card> hand = cards;
        if (hand == null) return castable;
        UUID handOwnerId = zone == Zone.HAND && !zoneOwnerId.equals(playerId) ? zoneOwnerId : null;

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            // Policy (which legal moves to try): rollouts don't sequence land drops
            // here and only cast at sorcery speed, so lands and instants are skipped.
            if (card.hasType(CardType.LAND)) continue;
            if (card.hasType(CardType.INSTANT)) continue;
            // Policy: costless alternate-cast cards stay out of the search's scope.
            if (gd.baseManaCostOf(card) == null) continue;
            if (commanderId != null && !commanderId.equals(card.getId())) continue;
            // The same castability, and the same cost named, as the live AI's.
            Optional<CastCostChoice.PaidCost> cost = castCosts.beforeChoices(gd,
                    new CastCandidate(playerId, card, zone, zoneOwnerId), virtualPool, 0);
            if (cost.isEmpty()) continue;
            if (isDeadCast(gd, playerId, card)) {
                continue;
            }
            castable.add(new SimulationAction.BeginCast(i, commanderId, handOwnerId,
                    cost.get().alternativeCostId()));
        }
        return castable;
    }

    /**
     * Whether casting {@code card} now would do nothing, which the few rollout iterations can't reliably punish: an
     * extra-combat spell that grants no additional attacks (no surviving attackers to untap, nothing held back after
     * combat), or "can't block this turn" with no attackers or no blockers to shut off (Panic Attack is legal with no
     * targets).
     */
    private boolean isDeadCast(GameData gd, UUID playerId, Card card) {
        return card.getSpellEffects().stream()
                        .anyMatch(effect -> effect instanceof AdditionalCombatPhaseEffect extraCombat
                                && extraCombat.followedByMainPhase())
                    && spellEvaluator.extraCombatDamageGain(gd, card, playerId) <= 0
                || card.getSpellEffects().stream()
                        .anyMatch(effect -> SpellEvaluator.keptFromBlocking(effect) != null)
                    && spellEvaluator.estimateSpellValue(gd, card, playerId) <= 0;
    }

    /**
     * The sorcery-speed spells the MCTS player could cast right now from their graveyard, exile, outside the game or
     * the top of a library they can see, as the engine lists them ({@link CastLegality#visibleZoneCasts}), with the
     * same policy as a cast from hand: no lands, no instants, no dead casts. The one land offered is the top card of
     * their own library while they may cast spells from there, as the next cast waits below it. A card cast face down is
     * left out, as it has no step-by-step cast.
     */
    private List<SimulationAction.BeginZoneCast> enumerateZoneCasts(GameData gd, UUID playerId, ManaPool virtualPool) {
        List<CastOption> visible = actionAvailabilityService.visibleZoneCasts(gd, playerId, virtualPool);
        if (visible.isEmpty()) {
            return List.of();
        }
        Map<Boolean, List<CastOption>> byGraveyard = worthSearching(gd, playerId, visible).stream()
                .collect(Collectors.partitioningBy(option -> option.zone() == Zone.GRAVEYARD));
        List<CastOption> options = new ArrayList<>(bestGraveyardCasts(gd, playerId, byGraveyard.get(true)));
        options.addAll(byGraveyard.get(false));
        visible.stream()
                .filter(option -> option.landPlay() && option.face() == CastOption.Face.FRONT
                        && option.zone() == Zone.LIBRARY && option.zoneOwnerId().equals(playerId))
                .filter(option -> !castingPermissionService.getCastableTypesFromTopOfLibrary(gd, playerId).isEmpty())
                .forEach(options::add);
        return options.stream().map(SimulationAction.BeginZoneCast::new).toList();
    }

    private List<CastOption> worthSearching(GameData gd, UUID playerId, List<CastOption> options) {
        return options.stream()
                .filter(option -> !option.landPlay() && option.face() != CastOption.Face.FACE_DOWN)
                .filter(option -> characteristicsOf(gd, option)
                        .filter(card -> !card.hasType(CardType.INSTANT) && !isDeadCast(gd, playerId, card))
                        .isPresent())
                .toList();
    }

    /** The {@link #MAX_GRAVEYARD_CASTS} casts of {@code options} the AI values most, all of them when they are fewer. */
    private List<CastOption> bestGraveyardCasts(GameData gd, UUID playerId, List<CastOption> options) {
        if (options.size() <= MAX_GRAVEYARD_CASTS) {
            return options;
        }
        Map<CastOption, Double> values = new HashMap<>();
        options.forEach(option -> values.put(option, zoneCastValue(gd, playerId, option)));
        return options.stream()
                .sorted(Comparator.comparingDouble((CastOption option) -> values.get(option)).reversed())
                .limit(MAX_GRAVEYARD_CASTS)
                .toList();
    }

    /** The characteristics {@code option} casts its card with, empty when the card is no longer there. */
    private Optional<Card> characteristicsOf(GameData gd, CastOption option) {
        return actionAvailabilityService.castLegality().characteristicsOf(gd, option);
    }

    /** What the spell {@code option} casts is worth to {@code playerId}, 0 when its card is no longer there. */
    double zoneCastValue(GameData gd, UUID playerId, CastOption option) {
        return characteristicsOf(gd, option)
                .map(card -> spellEvaluator.estimateSpellValue(gd, card, playerId)).orElse(0.0);
    }

    /**
     * Begins the cast {@code option} names, every choice asked by its session, or plays the land it names. A graveyard
     * is searched for the card again, as its place may differ from the simulated game the option was found in; a card
     * not there isn't cast, nor is a land played once another card is on top of the library.
     */
    private void beginZoneCast(GameData gd, Player player, CastOption option) {
        if (option.landPlay()) {
            if (characteristicsOf(gd, option).isPresent()) {
                gameService.beginCast(gd, senderFor(gd, player), CastStart.of(option));
            }
            return;
        }
        CastOption current = option;
        if (option.zone() == Zone.GRAVEYARD) {
            List<Card> graveyard = gd.playerGraveyards.getOrDefault(option.zoneOwnerId(), List.of());
            int index = 0;
            while (index < graveyard.size() && !graveyard.get(index).getId().equals(option.cardId())) {
                index++;
            }
            if (index == graveyard.size()) {
                return;
            }
            current = new CastOption(option.zone(), option.zoneOwnerId(), option.cardId(), index, option.face(),
                    option.route(), false);
        }
        gameService.beginCast(gd, senderFor(gd, player), CastStart.of(current));
    }

    /**
     * Enumerates non-mana activated abilities as complete MCTS actions. Each legal target is a
     * separate action, so search evaluates the activation and target as one decision.
     */
    private List<SimulationAction.ActivateAbility> enumerateActivatedAbilities(GameData gd, UUID playerId) {
        List<SimulationAction.ActivateAbility> actions = new ArrayList<>();
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
        ManaPool virtualPool = manaManager.buildVirtualManaPoolForAbility(gd, playerId);

        for (int permanentIndex = 0; permanentIndex < battlefield.size(); permanentIndex++) {
            Permanent source = battlefield.get(permanentIndex);
            List<ActivatedAbility> abilities = gameService.getEffectiveActivatedAbilities(gd, source);
            for (int abilityIndex = 0; abilityIndex < abilities.size(); abilityIndex++) {
                ActivatedAbility ability = abilities.get(abilityIndex);
                if (AbilityActivationService.isManaAbility(ability)
                        || ability.isVariableLoyaltyCost()
                        || EffectResolution.needsDamageDistribution(ability.getEffects())
                        || ability.isMultiTarget()
                        || ability.isNeedsSpellTarget()) {
                    continue;
                }
                if (!gameService.canActivateAbility(gd, playerId, source, abilityIndex, virtualPool)) {
                    continue;
                }
                for (AbilityPlay play : AbilityPlay.of(source, ability)) {
                    enumerateAbilityPlay(gd, playerId, source, permanentIndex, abilityIndex, play, actions);
                }
            }
        }
        return actions;
    }

    /** Adds to {@code actions} the activations of one play of an ability, one for each target it may choose. */
    private void enumerateAbilityPlay(GameData gd, UUID playerId, Permanent source, int permanentIndex,
                                      int abilityIndex, AbilityPlay play,
                                      List<SimulationAction.ActivateAbility> actions) {
        ActivatedAbility ability = play.ability();
        int life = gd.getLife(playerId);
        boolean suicidalLifeCost = ability.getEffects().stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .anyMatch(cost -> spellEvaluator.lifePaidForCost(gd, cost, playerId, source) >= life);
        if (suicidalLifeCost || !ExactXTargets.canAnnounceTarget(source, ability)
                || spellEvaluator.sacrificeCostConsumesOnlyBeneficiary(gd, ability, source, playerId)) {
            return;
        }

        if (!ability.isNeedsTarget() || ability.isSoleTargetChosenByOpponent()) {
            if (costPayment.planAbility(gd, playerId, source, ability, abilityIndex, null) != null) {
                actions.add(new SimulationAction.ActivateAbility(source.getId(), abilityIndex, play.mode(), null));
            }
            return;
        }

        ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForAbility(
                gd, source.getCard(), ability, playerId, permanentIndex, List.of(),
                AiCostPayment.greatestX(source, ability));
        if (!validTargets.validGraveyardCardIds().isEmpty()) {
            return;
        }
        if (validTargets.minTargets() == 0 && !ability.isExactXTargets()
                && costPayment.planAbility(gd, playerId, source, ability, abilityIndex, null) != null) {
            actions.add(new SimulationAction.ActivateAbility(source.getId(), abilityIndex, play.mode(), null));
        }
        rankAbilityTargets(gd, playerId, source, ability, validTargets).stream()
                .filter(targetId -> costPayment.planAbility(gd, playerId, source, ability, abilityIndex, targetId)
                        != null)
                .limit(MAX_TARGET_CANDIDATES)
                .map(targetId -> new SimulationAction.ActivateAbility(
                        source.getId(), abilityIndex, play.mode(), targetId))
                .forEach(actions::add);
    }

    /**
     * Preserves a player target for "any target" abilities under the target cap. Harmful
     * abilities prefer opposing targets; benign abilities prefer the controller's targets.
     */
    private List<UUID> rankAbilityTargets(GameData gd, UUID playerId, Permanent source,
                                          ActivatedAbility ability,
                                          ValidTargetsResponse validTargets) {
        UUID opponentId = getOpponentId(gd, playerId);
        TargetPolarity polarity = polarityClassifier.classifyGroup(gd, ability.getEffects().stream()
                .filter(effect -> !(effect instanceof CostEffect)).toList(), playerId);
        boolean harmful = polarity != null && polarity != TargetPolarity.NEUTRAL
                ? polarity.isHarmful()
                : ability.getEffects().stream()
                        .anyMatch(effect -> effect.targetSpec().harmful() || isAimedDamage(effect));

        List<UUID> playerTargets = new ArrayList<>(validTargets.validPlayerIds());
        UUID preferredPlayer = harmful ? opponentId : playerId;
        playerTargets.sort(Comparator.comparing(
                (UUID id) -> preferredPlayer != null && id.equals(preferredPlayer)).reversed());

        List<UUID> ranked = new ArrayList<>(validTargets.validPermanentIds());
        if (!playerTargets.isEmpty()) {
            ranked.add(playerTargets.getFirst());
        }
        ranked.sort(Comparator.comparingDouble((UUID targetId) ->
                abilityTargetPriority(
                        gd, targetId, playerId, opponentId, source, ability, harmful)).reversed());
        return ranked;
    }

    /**
     * Damage the ability deals to what it aims at; a permanent damaging itself ("and 3 damage to itself") is not, nor
     * is damage to a set or to each of several targets, nor a target creature's power damage (the creature, not the
     * ability's source, deals it).
     */
    private static boolean isAimedDamage(CardEffect effect) {
        return effect instanceof DamageDealingEffect
                && !(effect instanceof DealDamageEffect damage
                && (damage.subject() instanceof PermanentSubject.Source || damage.recipient().dealsToSeveral()
                || damage.dealers() != null && !damage.canDamageCreatures()));
    }

    private double abilityTargetPriority(GameData gd, UUID targetId, UUID playerId,
                                         UUID opponentId, Permanent source,
                                         ActivatedAbility ability, boolean harmful) {
        AmountContext amountContext = new AmountContext(playerId, source, null, 0, 0);
        int damage = ability.getEffects().stream()
                .filter(GameSimulator::isAimedDamage)
                .map(DamageDealingEffect.class::cast)
                .mapToInt(effect -> amountEvaluationService.evaluate(
                        gd, effect.damageAmount(), amountContext))
                .sum();

        if (gd.playerIds.contains(targetId)) {
            boolean preferredPlayer = harmful ? targetId.equals(opponentId) : targetId.equals(playerId);
            return (preferredPlayer ? 10_000 : 0) + (damage > 0 ? 5_000 + damage : 0);
        }

        Permanent target = gameQueryService.findPermanentById(gd, targetId);
        if (target == null) {
            return 0;
        }
        UUID controllerId = gameQueryService.findPermanentController(gd, targetId);
        boolean preferredController = harmful
                ? opponentId != null && opponentId.equals(controllerId)
                : playerId.equals(controllerId);
        double value = gameQueryService.isCreature(gd, target)
                ? boardEvaluator.creatureThreatScore(
                        gd, target, controllerId, getOpponentId(gd, controllerId))
                : gameQueryService.getPermanentManaValue(gd, target);
        if (damage > 0 && gameQueryService.isCreature(gd, target)) {
            int remainingToughness = gameQueryService.getEffectiveToughness(gd, target)
                    - target.getMarkedDamage();
            if (!preferredController) {
                return -10_000 + value;
            }
            return damage >= remainingToughness ? 20_000 + value : value;
        }
        return (preferredController ? 10_000 : 0) + value;
    }

    private void executeActivatedAbility(GameData gd, Player player,
                                         SimulationAction.ActivateAbility action) {
        int permanentIndex = findPermanentIndex(gd, player.getId(), action.permanentId());
        if (permanentIndex < 0) {
            return;
        }
        Permanent source = gd.playerBattlefields.get(player.getId()).get(permanentIndex);
        List<ActivatedAbility> abilities = gameService.getEffectiveActivatedAbilities(gd, source);
        if (action.abilityIndex() < 0 || action.abilityIndex() >= abilities.size()) {
            return;
        }
        ActivatedAbility ability = abilities.get(action.abilityIndex());
        AiCostPayment.AbilityPlan plan = costPayment.planAbility(gd, player.getId(), source, ability,
                action.abilityIndex(), action.targetId());
        if (plan != null && costPayment.pay(plan, CastStepPolicy.tapsIn(gameService, gd, player))
                == PaymentResult.PAID) {
            gameService.activateAbility(gd, senderFor(gd, player),
                    findPermanentIndex(gd, player.getId(), action.permanentId()), action.abilityIndex(),
                    plan.announcedX(action.mode()), action.targetId(), null, plan.tappedForMana(),
                    null, null);
        }
    }

    /** What begins {@code cast}: the card, the zone it is cast from and the cost it names (CR 601.2a, 601.2b). */
    private static CastStart startOf(SimulationAction.BeginCast cast) {
        CastStart.Source source = cast.commandCardId() != null ? new CastStart.Source.Command(cast.commandCardId())
                : new CastStart.Source.Hand(cast.handIndex(), cast.handOwnerId());
        return new CastStart(source, null, cast.alternativeCostId(), null, false);
    }

    /**
     * Whether the active interaction is a cast step the MCTS player's search decides: one of its own casts' branching
     * steps with an option to choose.
     */
    private boolean isSearchedCastStep(GameData gd, UUID mctsPlayerId) {
        CastStepPrompt prompt = CastStepPrompt.of(gd);
        return prompt != null && prompt.branching() && !castStepActions(gd, mctsPlayerId, prompt).isEmpty();
    }

    /**
     * The search's answers to the branching cast step {@code prompt} asks, each one of the step's own legal options:
     * its list keys (capped at {@link #MAX_LIST_OPTIONS}); for X the values {@link #xValuesToTry} picks; for a single
     * target, optional or not, the best {@link #MAX_TARGET_CANDIDATES} of its legal targets by
     * {@link CastStepPolicy#rankTargets}; for a group of several targets the best one, the best of its
     * least size when that is more than one, and the best up to its most.
     */
    List<SimulationAction> castStepActions(GameData gd, UUID playerId, CastStepPrompt prompt) {
        CastStep step = CastStep.valueOf(prompt.step());
        List<SimulationAction> actions = new ArrayList<>();
        switch (prompt.interaction()) {
            case PendingInteraction.ColorChoice choice -> CastStepPolicy.enabledKeys(choice).stream()
                    .limit(MAX_LIST_OPTIONS)
                    .map(key -> new SimulationAction.AnswerCastStep(step, new InteractionAnswer.ListOptionChosen(key)))
                    .forEach(actions::add);
            case PendingInteraction.XValueChoice choice -> xValuesToTry(gd, playerId, prompt.spell(), choice).stream()
                    .map(value -> new SimulationAction.AnswerCastStep(step, new InteractionAnswer.NumberChosen(value)))
                    .forEach(actions::add);
            case PendingInteraction.PermanentChoice choice -> castStepPolicy.rankTargets(
                            gd, playerId, prompt.spell(), List.copyOf(choice.validIds())).stream()
                    .limit(MAX_TARGET_CANDIDATES)
                    .map(id -> new SimulationAction.AnswerCastStep(step, new InteractionAnswer.PermanentChosen(id)))
                    .forEach(actions::add);
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup group -> {
                List<UUID> candidates = CastStepPolicy.allIds(choice);
                List<UUID> ranked = castStepPolicy.rankTargets(gd, playerId, prompt.spell(), candidates);
                int least = group.minTargets();
                int most = choice.maxCount();
                Set<List<UUID>> sets = new LinkedHashSet<>();
                if (most == 1) {
                    ranked.forEach(id -> sets.add(List.of(id)));
                } else if (least <= 1 && most > 1) {
                    sets.add(castStepPolicy.targetSet(gd, playerId, prompt.spell(), group, ranked, candidates, 1));
                }
                if (least > 1) {
                    sets.add(castStepPolicy.targetSet(gd, playerId, prompt.spell(), group, ranked, candidates,
                            Math.min(least, most)));
                }
                sets.add(castStepPolicy.targetSet(gd, playerId, prompt.spell(), group, ranked, candidates, most));
                List<List<UUID>> offered = sets.stream().filter(set -> !set.isEmpty()).toList();
                (offered.isEmpty() ? List.of(List.<UUID>of()) : offered).stream()
                        .limit(MAX_TARGET_CANDIDATES)
                        .map(set -> new SimulationAction.AnswerCastStep(step,
                                new InteractionAnswer.PermanentsChosen(set)))
                        .forEach(actions::add);
            }
            default -> {
            }
        }
        return actions;
    }

    /**
     * The X values the search tries at an X step, all within its bounds: the largest it can pay for, its least (1 rather than 0 when
     * more is possible, as {@link #enumerateCastableSpellsFromSource} assumes) and one between. A spell whose X
     * bounds its target's mana value (Entrancing Melody, March of Burgeoning Life) tries instead the least X for each
     * of the permanents in reach, the opponent's first and the greatest of those before the others, since another X
     * can leave it without a legal target (CR 601.2c).
     */
    private List<Integer> xValuesToTry(GameData gd, UUID playerId, Card spell, PendingInteraction.XValueChoice choice) {
        int least = choice.minValue();
        int most = choice.castStep() != null && choice.castStep().step() == CastStep.X
                ? castStepPolicy.greatestPayableX(gd, playerId, choice) : choice.maxValue();
        Set<Integer> values = new LinkedHashSet<>();
        if (spell != null && AiUtils.hasManaValueXTarget(spell)) {
            UUID opponentId = getOpponentId(gd, playerId);
            List<Permanent> permanents = new ArrayList<>(gd.playerBattlefields.getOrDefault(opponentId, List.of()));
            permanents.sort(Comparator.comparingInt(
                    (Permanent permanent) -> gameQueryService.getPermanentManaValue(gd, permanent)).reversed());
            permanents.addAll(gd.playerBattlefields.getOrDefault(playerId, List.of()));
            for (Permanent permanent : permanents) {
                int x = AiUtils.xForTargetManaValue(spell, gameQueryService.getPermanentManaValue(gd, permanent));
                if (x >= least && x <= most) {
                    values.add(x);
                }
            }
            return values.stream().limit(MAX_TARGET_CANDIDATES).toList();
        }
        int low = least == 0 && most >= 1 ? 1 : least;
        values.add(most);
        values.add(low + (most - low) / 2);
        values.add(low);
        return List.copyOf(values);
    }

    /**
     * The rollout policy's weight for a cast-step answer: a target on the side its spell belongs on ranks above one
     * on the other side; every other answer is neutral.
     */
    double scoreCastStepAnswer(GameData gd, UUID playerId, SimulationAction.AnswerCastStep answer) {
        if (answer.step() != CastStep.TARGETS
                || !(answer.answer() instanceof InteractionAnswer.PermanentChosen chosen)) {
            return 1.0;
        }
        CastStepPrompt prompt = CastStepPrompt.of(gd.session.active());
        if (prompt == null) {
            return 1.0;
        }
        GameData active = gd.session.active();
        boolean ownSide = castStepPolicy.prefersOwnSide(active, playerId, prompt.spell());
        UUID targetId = chosen.permanentId();
        UUID controller = active.playerIds.contains(targetId) ? targetId
                : gameQueryService.findPermanentController(active, targetId);
        boolean onOwnSide = playerId.equals(controller);
        return onOwnSide == ownSide ? 3.0 : 0.5;
    }

    /**
     * Returns true when the simulated opponent may take a greedy sorcery-speed
     * action: its own main phase with an empty stack and nothing pending.
     */
    private boolean isOpponentSorceryWindow(GameData gd, UUID opponentId) {
        return opponentId.equals(gd.activePlayerId)
                && (gd.currentStep == TurnStep.PRECOMBAT_MAIN || gd.currentStep == TurnStep.POSTCOMBAT_MAIN)
                && gd.stack.isEmpty()
                && gd.interaction.activeInteraction() == null;
    }

    /**
     * Greedy opponent policy: play the first land in hand if the land drop is
     * still available. Returns true if a land was played.
     */
    private boolean tryOpponentPlayLand(GameData gd, Player opponent) {
        UUID opponentId = opponent.getId();
        try {
            if (gd.landDropsUsedThisTurn(opponentId) != 0) return false;
            List<Card> hand = gd.playerHands.get(opponentId);
            if (hand == null) return false;
            for (int i = 0; i < hand.size(); i++) {
                Card card = hand.get(i);
                if (!card.hasType(CardType.LAND)) continue;
                gameService.beginCast(gd, senderFor(gd, opponent), CastStart.fromHand(i).as(CastOption.Face.FRONT));
                return handNoLongerContains(gd, opponentId, card);
            }
        } catch (Exception e) {
            log.trace("Simulated opponent land play failed: {}", e.getMessage());
        }
        return false;
    }

    /**
     * Greedy opponent policy: cast the biggest affordable untargeted creature.
     * Returns true if a spell was put on the stack.
     * <p>
     * Deliberately much narrower and cheaper than {@link #enumerateCastableSpells}:
     * the production MCTS only completes a few dozen iterations per decision, so the
     * opponent policy cannot afford the full isCardPlayable legality pass, and
     * targeted spells (removal, auras) fired at the MCTS player's board would make
     * rollout rewards swing on the determinized hand instead of the MCTS player's
     * own decisions. Steady creature pressure is what fixes the frozen-opponent
     * over-optimism.
     */
    private boolean tryOpponentCastSpell(GameData gd, Player opponent) {
        UUID opponentId = opponent.getId();
        try {
            List<Card> hand = gd.playerHands.get(opponentId);
            if (hand == null) return false;
            ManaPool virtualPool = manaManager.buildVirtualManaPoolForCast(gd, opponentId);
            int bestIndex = -1;
            Card bestCard = null;
            for (int i = 0; i < hand.size(); i++) {
                Card card = hand.get(i);
                if (!card.hasType(CardType.CREATURE)) continue;
                if (gd.baseManaCostOf(card) == null) continue;
                if (card.isRequiresCreatureMana()) continue;
                if (EffectResolution.needsTarget(card) || card.isAura()) continue;
                ManaCost cost = gd.manaCostOf(card);
                if (cost.hasX()) continue;
                ManaSpendContext context = manaManager.contextFor(gd, opponentId, virtualPool,
                        new ManaPaidFor.Spell(card));
                if (!cost.canPay(virtualPool, context, 0)) continue;
                if (card.isRequiresBasicLandMana() && !cost.canPayBasicLandOnly(virtualPool, context, 0, 0)) continue;
                if (!castingCostService.canPayAdditionalSpellCosts(gd, opponentId, card, virtualPool, Zone.HAND)) continue;
                if (bestCard == null || gd.manaValueOf(card) > gd.manaValueOf(bestCard)) {
                    bestIndex = i;
                    bestCard = card;
                }
            }
            if (bestCard == null) return false;
            gameService.beginCast(gd, senderFor(gd, opponent), CastStart.fromHand(bestIndex));
            answerOwnCastSteps(gd, opponent);
            UUID castCardId = bestCard.getId();
            return gd.session.active().stack.stream()
                    .anyMatch(entry -> entry.getCard() != null && castCardId.equals(entry.getCard().getId()));
        } catch (Exception e) {
            log.trace("Simulated opponent spell cast failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Answers by policy every step of the cast {@code player} has just begun, so it is made or not before anything
     * else is decided; a cast still asking after that is given up, its card back where it was (CR 734.1).
     */
    private void answerOwnCastSteps(GameData gd, Player player) {
        for (int i = 0; i < MAX_CAST_STEP_ANSWERS; i++) {
            GameData active = gd.session.active();
            PendingInteraction asked = active.interaction.activeInteraction();
            if (asked == null || !player.getId().equals(asked.decidingPlayerId())
                    || CastStepPrompt.of(active) == null && !castStepPolicy.isPaymentInterrupted(active)) {
                return;
            }
            resolveInteraction(active, player, asked);
        }
        GameData active = gd.session.active();
        if (CastStepPrompt.of(active) != null) {
            gameService.cancelCast(active, senderFor(active, player));
        }
    }

    private boolean handNoLongerContains(GameData gd, UUID playerId, Card card) {
        List<Card> hand = gd.playerHands.get(playerId);
        if (hand == null) return true;
        for (Card c : hand) {
            if (c == card) return false;
        }
        return true;
    }

    /**
     * Declares the creatures at {@code attackerIndices} attacking the defending player, or the closest declaration the
     * engine's restrictions and requirements accept and {@code player} can pay for, and pays for it.
     */
    private void declareAttackers(GameData gd, Player player, List<Integer> attackerIndices) {
        boolean mayTap = player.getId().equals(gd.activePlayerId);
        Map<Integer, UUID> attackers = combatTax.affordableAttackers(gd, attackerIndices, mayTap);
        AiCombatTax.AttackPayment payment = combatTax.payForAttack(gd, attackers, mayTap,
                CastStepPolicy.tapsIn(gameService, gd, player));
        if (payment.result() != PaymentResult.ASKED) {
            Map<Integer, UUID> paid = payment.result() == PaymentResult.PAID ? payment.attackers()
                    : combatTax.legalAttackers(gd, List.of());
            gameService.declareAttackers(gd, senderFor(gd, player), List.copyOf(paid.keySet()), paid);
        }
    }

    /** Pays for the {@code assignments} the defending player can pay for, and declares them. */
    private void declareBlockers(GameData gd, Player player, List<BlockerAssignment> assignments) {
        UUID defenderId = getOpponentId(gd, gd.activePlayerId);
        boolean mayTap = player.getId().equals(defenderId);
        List<BlockerAssignment> blocks = combatTax.affordableBlocks(gd, defenderId, assignments, mayTap);
        AiCombatTax.BlockPayment payment = combatTax.payForBlocks(gd, defenderId, blocks, mayTap,
                CastStepPolicy.tapsIn(gameService, gd, player));
        if (payment.result() != PaymentResult.ASKED) {
            gameService.declareBlockers(gd, senderFor(gd, player),
                    payment.result() == PaymentResult.PAID ? payment.assignments() : List.of());
        }
    }

    /** What accepting {@code choice} costs, with the largest X its player can pay; {@code null} for no mana. */
    private ManaBill acceptanceBill(GameData gd, PendingInteraction.MayAbilityChoice choice) {
        ManaBill bill = costPayment.billOf(gd, choice);
        return bill == null || !bill.cost().hasX() ? bill
                : bill.withX(Math.max(1, manaManager.mostPayable(gd, choice.playerId(),
                manaManager.buildVirtualManaPool(gd, choice.playerId()).getMostMana(), bill::withX)));
    }

    private ManaBill ransomBill(GameData gd, UUID playerId, ChoiceContext.RansomChoice.Alternative way) {
        return costPayment.billOf(gd, playerId, way.question(), way.question().manaCost());
    }

    /** Answers a may question, no when its mana can't be paid. */
    private void answerMay(GameData gd, Player player, boolean accept) {
        ManaBill bill = accept && gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice choice
                ? acceptanceBill(gd, choice) : null;
        PaymentResult payment = bill == null ? PaymentResult.PAID
                : manaManager.pay(gd, player.getId(), bill, CastStepPolicy.tapsIn(gameService, gd, player));
        if (payment != PaymentResult.ASKED) {
            gameService.handleInteractionAnswer(gd, senderFor(gd, player),
                    new InteractionAnswer.MayAbilityChosen(accept && payment == PaymentResult.PAID));
        }
    }

    /** Pays the ransom asked for in the first of {@code ways} there is mana for, if it takes any; declines it with none. */
    private void payRansom(GameData gd, Player player, List<ChoiceContext.RansomChoice.Alternative> ways) {
        String answer = ChoiceContext.RansomChoice.DECLINE;
        for (ChoiceContext.RansomChoice.Alternative way : ways) {
            PaymentResult payment = way.question().manaCost() == null ? PaymentResult.PAID
                    : manaManager.pay(gd, player.getId(), ransomBill(gd, player.getId(), way),
                    CastStepPolicy.tapsIn(gameService, gd, player));
            if (payment == PaymentResult.ASKED) {
                return;
            }
            if (payment == PaymentResult.PAID) {
                answer = way.key();
                break;
            }
        }
        gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ListOptionChosen(answer));
    }

    /** Chooses as many of the permanents {@code choice} charges {@code manaCost} each for as {@code player} can pay. */
    private void choosePaidPermanents(GameData gd, Player player, PendingInteraction.MultiPermanentChoice choice,
                                      String manaCost) {
        IntFunction<ManaBill> bill = AiCostPayment.repeated(manaCost, new ManaPaidFor.ResolutionCost(),
                PaymentWorth.ONLY_TAPS);
        int number = manaManager.mostPayable(gd, player.getId(), Math.min(choice.maxCount(), choice.validIds().size()),
                bill);
        PaymentResult payment = number == 0 ? PaymentResult.UNPAID : manaManager.pay(gd, player.getId(),
                bill.apply(number), CastStepPolicy.tapsIn(gameService, gd, player));
        if (payment != PaymentResult.ASKED) {
            gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.PermanentsChosen(
                    choice.validIds().stream().limit(payment == PaymentResult.PAID ? number : 0).toList()));
        }
    }

    private void resolveInteraction(GameData gd, Player player, PendingInteraction awaiting) {
        CastStepPrompt castStep = CastStepPrompt.of(gd);
        if (castStep != null && castStepPolicy.answer(gd, player, castStep)) {
            return;
        }
        switch (awaiting) {
            case PendingInteraction.AttackerDeclaration ignored -> {
                UUID pid = player.getId();
                List<Integer> available = AiUtils.attackableIndices(gd, pid, combatAttackService);
                List<Integer> mustAttack = AiUtils.mustAttackIndices(gd, pid, available, combatAttackService);
                declareAttackers(gd, player, combatSimulator.findBestAttackers(gd, pid, available, mustAttack));
            }
            case PendingInteraction.BlockerDeclaration ignored -> {
                List<int[]> blockers = findLegalBlockerAssignments(gd, player.getId());
                List<BlockerAssignment> assignments = blockers.stream()
                        .map(a -> new BlockerAssignment(a[0], a[1]))
                        .toList();
                declareBlockers(gd, player, assignments);
            }
            // Kinds with a real heuristic (which card is worth least, keyword priorities,
            // punisher declines, damage-assignment math, ordering picks) keep their policy.
            case PendingInteraction.HandCardPick cc when ChosenCardUse.isCardChoiceStep(cc) ->
                    resolveHandCardChoice(gd, player, cc);
            case PendingInteraction.DiscardChoice cc -> resolveHandCardChoice(gd, player, cc);
            case PendingInteraction.MultiGraveyardChoice choice when ChosenCardUse.cardChoiceStep(gd) != null ->
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardsChosen(
                            ChosenCardUse.chosenFromList(gd, choice, gameQueryService)));
            case PendingInteraction.ColorChoice ccCtx -> {
                if (ccCtx.context() instanceof ChoiceContext.RansomChoice ransom) {
                    payRansom(gd, player, ransom.alternatives());
                } else if (ccCtx.context() instanceof ChoiceContext.KeywordGrantChoice kgc) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ListOptionChosen(kgc.options().getFirst().name()));
                } else if (ccCtx.context() instanceof ChoiceContext.StorageMatrixUntapChoice) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ListOptionChosen("LAND"));
                } else if (ccCtx.context() instanceof ChoiceContext.TeferisRealmTypeChoice) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ListOptionChosen("CREATURE"));
                } else if (ccCtx.context() instanceof ChoiceContext.ReplacementEffectOrder order) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ListOptionChosen(
                            ReplacementOrderChoice.choose(order, ccCtx.keys())));
                } else if (ccCtx.context() instanceof ChoiceContext.ChooseModeChoice
                        || ccCtx.context() instanceof ChoiceContext.GraveyardArrangement
                        || ccCtx.context() instanceof ChoiceContext.StackedModalTriggerModeChoice
                        || ccCtx.context() instanceof ChoiceContext.ZoneMoveChoice
                        || ccCtx.context() instanceof ChoiceContext.CastStepChoice) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player),
                            new InteractionAnswer.ListOptionChosen(ccCtx.keys().getFirst()));
                } else {
                    List<String> keys = ccCtx.keys();
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ListOptionChosen(
                            keys.isEmpty() || keys.contains("RED") ? "RED" : keys.getFirst()));
                }
            }
            case PendingInteraction.CombatDamageAssignment cda -> {
                Map<UUID, Integer> assignments = CombatDamageAssignmentHeuristic.assign(
                        cda, gd, gameQueryService);
                gameService.handleCombatDamageAssigned(gd, senderFor(gd, player), cda.attackerIndex(), assignments);
            }
            case PendingInteraction.Scry sc -> {
                if (sc.cards() != null) {
                    List<Integer> topOrder = new ArrayList<>();
                    for (int k = 0; k < sc.cards().size(); k++) topOrder.add(k);
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.ScryOrder(topOrder, List.of()));
                }
            }
            case PendingInteraction.LibraryReorder lr -> {
                if (lr.cards() != null) {
                    List<Integer> order = new ArrayList<>();
                    for (int k = 0; k < lr.cards().size(); k++) order.add(k);
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardOrder(order));
                }
            }
            case PendingInteraction.LookedAtCardsDistribution distribution -> {
                List<Integer> cardIndices = new ArrayList<>();
                for (int k = 0; k < distribution.cards().size(); k++) cardIndices.add(k);
                gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardDistribution(cardIndices));
            }
            case PendingInteraction.LibraryRevealChoice lrc -> {
                if (lrc.validCardIds() != null && !lrc.validCardIds().isEmpty()) {
                    if (lrc.lifeCostPerSelection() > 0) {
                        // Each card costs life (Moonlight Bargain): none is chosen, as LibraryRevealChoiceAiStrategy does.
                        gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardsChosen(List.of()));
                    } else {
                        // Normal library reveal: choose as many valid cards as the interaction allows.
                        gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardsChosen(
                                lrc.validCardIds().stream().limit(Math.max(0, lrc.maxCount())).toList()));
                    }
                }
            }
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.ActivatedAbilityCostPermanents cost
                    && cost.fewest() != null ->
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player),
                            new InteractionAnswer.PermanentsChosen(cost.fewest()));
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.StaticOrbUntap untap ->
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player),
                            new InteractionAnswer.PermanentsChosen(untap.withinCaps()));
            case PendingInteraction.MultiPermanentChoice choice when AiCostPayment.manaForEach(choice) != null ->
                    choosePaidPermanents(gd, player, choice, AiCostPayment.manaForEach(choice));
            case PendingInteraction.MayAbilityChoice ignored -> answerMay(gd, player, true);
            case PendingInteraction.CardPick pick -> gameService.handleInteractionAnswer(gd, senderFor(gd, player),
                    new InteractionAnswer.CardsChosen(ChosenCardUse.choosable(pick).stream()
                            .limit(pick.count().max()).map(Card::getId).toList()));
            case PendingInteraction.PermanentChoice choice
                    when AbilitySacrificeChoice.choose(gd, gameQueryService, choice) != null ->
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.PermanentChosen(
                            AbilitySacrificeChoice.choose(gd, gameQueryService, choice)));
            // How many counters a mana ability removes for a payment: as many as it may, for the most mana.
            case PendingInteraction.XValueChoice choice when castStepPolicy.isPaymentInterrupted(gd)
                    && choice.maxValue() != Integer.MAX_VALUE ->
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player),
                            new InteractionAnswer.NumberChosen(choice.maxValue()));
            // Everything else answers mechanically from the record's legal options
            // (first index / first permanent / up-to-max cards / minimum number / accept).
            default -> resolveWithOptions(gd, player, awaiting.legalOptions());
        }
    }

    /**
     * Maps an interaction's legal options onto candidate simulation actions. Only the shapes
     * with an existing {@link SimulationAction} wire mapping are enumerated (single index/ID
     * picks, list picks capped at {@link #MAX_LIST_OPTIONS}, accept/decline); the multi-pick,
     * numeric, and combinatorial shapes stay rollout-policy decisions (the caller falls back
     * to PassPriority when nothing is added here).
     */
    /**
     * The answer picking the list option {@code option}: by key for a {@link PendingInteraction.ColorChoice}, whose
     * listed options are keys and never rendered labels, else as the list value itself.
     */
    private static InteractionAnswer listAnswer(GameData gd, String option) {
        return gd.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice
                ? new InteractionAnswer.ListOptionChosen(option)
                : new InteractionAnswer.ListChoiceMade(option);
    }

    private static void addOptionsActions(List<SimulationAction> actions, InteractionOptions options) {
        switch (options) {
            case InteractionOptions.CardIndexPick p -> {
                if (p.validIndices() != null) {
                    for (int idx : p.validIndices()) {
                        actions.add(new SimulationAction.ChooseCard(idx));
                    }
                }
            }
            case InteractionOptions.PermanentPick p -> {
                for (UUID id : p.validIds()) {
                    actions.add(new SimulationAction.ChoosePermanent(id));
                }
            }
            case InteractionOptions.ListPick p -> {
                for (String option : p.options().stream().limit(MAX_LIST_OPTIONS).toList()) {
                    actions.add(new SimulationAction.ChooseColor(option));
                }
            }
            case InteractionOptions.AcceptDecline ignored -> {
                actions.add(new SimulationAction.MayAbilityChoice(true));
                actions.add(new SimulationAction.MayAbilityChoice(false));
            }
            case null, default -> {
            }
        }
    }

    /**
     * Rollout fallback: answers an interaction mechanically from its legal options — the
     * first legal index/ID, up to {@code maxCount} cards/permanents, the first list option,
     * the minimum number, or accept. Kinds needing a smarter pick keep explicit cases in
     * {@link #resolveInteraction}; unenumerated (combinatorial) shapes are skipped.
     */
    private void resolveWithOptions(GameData gd, Player player, InteractionOptions options) {
        switch (options) {
            case InteractionOptions.CardIndexPick p -> {
                if (p.validIndices() != null && !p.validIndices().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardIndexChosen(p.validIndices().getFirst()));
                }
            }
            case InteractionOptions.GraveyardIndexPick p -> {
                if (p.validIndices() != null && !p.validIndices().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.GraveyardCardChosen(p.validIndices().getFirst()));
                }
            }
            case InteractionOptions.LibraryIndexPick p -> {
                if (p.cardCount() > 0) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.LibraryCardChosen(0));
                }
            }
            case InteractionOptions.PermanentPick p -> {
                if (!p.validIds().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.PermanentChosen(p.validIds().getFirst()));
                }
            }
            case InteractionOptions.MultiCardPick p -> {
                if (p.validCardIds() != null) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardsChosen(
                            p.validCardIds().stream().limit(p.maxCount()).toList()));
                }
            }
            case InteractionOptions.MultiPermanentPick p -> {
                if (p.validIds() != null) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.PermanentsChosen(
                            p.validIds().stream().limit(p.maxCount()).toList()));
                }
            }
            case InteractionOptions.ListPick p -> {
                if (!p.options().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, senderFor(gd, player), listAnswer(gd, p.options().getFirst()));
                }
            }
            case InteractionOptions.NumberPick p -> gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.NumberChosen(
                    ExactXTargets.requiredX(gd, player.getId(), permanent -> gameService.getEffectiveActivatedAbilities(gd, permanent))
                            .orElse(p.min())));
            case InteractionOptions.AcceptDecline ignored -> gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.MayAbilityChosen(true));
            case null, default -> {
                // Unenumerated (ordering/combat) or unknown — skip
            }
        }
    }

    private void resolveHandCardChoice(GameData gd, Player player, PendingInteraction.HandChoice cc) {
        if (cc.validIndices() != null && !cc.validIndices().isEmpty()) {
            // The lowest value card, but the highest where the chosen card is put to use
            List<Card> hand = gd.playerHands.get(cc.playerId());
            int bestIdx = cc.validIndices().iterator().next();
            if (hand != null) {
                Comparator<Integer> bySpellValue = Comparator.comparingDouble(idx ->
                        spellEvaluator.estimateSpellValue(gd, hand.get(idx), cc.playerId()));
                bestIdx = (ChosenCardUse.wantsBestCard(gd, cc)
                        ? cc.validIndices().stream().max(bySpellValue) : cc.validIndices().stream().min(bySpellValue))
                        .orElse(bestIdx);
            }
            gameService.handleInteractionAnswer(gd, senderFor(gd, player), new InteractionAnswer.CardIndexChosen(bestIdx));
        }
    }

    private UUID getInteractionPlayer(GameData gd) {
        // The active interaction record carries the decider
        PendingInteraction active = gd.interaction.activeInteraction();
        return active != null ? active.decidingPlayerId() : null;
    }

    private UUID getPriorityPlayer(GameData gd) {
        return gd.currentPriorityPlayerId();
    }

    /**
     * Content-based equality for blocker assignment lists. {@code List.equals} on
     * {@code List<int[]>} compares the arrays by identity and never matches, so both
     * sides are compared in the canonical sorted (blockerIdx, attackerIdx) order that
     * {@code MCTSEngine.canonicalString} uses for {@code DeclareBlockers}.
     */
    private static boolean sameAssignments(List<int[]> a, List<int[]> b) {
        if (a.size() != b.size()) return false;
        Comparator<int[]> order = Comparator.<int[]>comparingInt(pair -> pair[0])
                .thenComparingInt(pair -> pair[1]);
        List<int[]> sortedA = new ArrayList<>(a);
        List<int[]> sortedB = new ArrayList<>(b);
        sortedA.sort(order);
        sortedB.sort(order);
        for (int i = 0; i < sortedA.size(); i++) {
            if (sortedA.get(i)[0] != sortedB.get(i)[0] || sortedA.get(i)[1] != sortedB.get(i)[1]) {
                return false;
            }
        }
        return true;
    }

    /** Whether the engine would accept {@code assignments} as this step's blocks, costs aside. */
    private boolean obeysBlockRules(GameData gd, List<int[]> assignments) {
        return combatBlockService.obeysRestrictionsAndRequirements(gd, assignments.stream()
                .map(a -> new BlockerAssignment(a[0], a[1]))
                .toList());
    }

    /**
     * The greedy blocks when the engine would accept them, else the exhaustive search's, which obeys block
     * requirements (it may still be refused, and the step's own fallback then decides).
     */
    private List<int[]> findLegalBlockerAssignments(GameData gd, UUID playerId) {
        List<int[]> greedy = findBestBlockerAssignments(gd, playerId);
        if (obeysBlockRules(gd, greedy)) {
            return greedy;
        }
        UUID opponentId = getOpponentId(gd, playerId);
        List<Permanent> oppBattlefield = gd.playerBattlefields.getOrDefault(opponentId, List.of());
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
        List<Integer> attackerIndices = new ArrayList<>();
        for (int i = 0; i < oppBattlefield.size(); i++) {
            if (oppBattlefield.get(i).isAttacking()) attackerIndices.add(i);
        }
        List<Integer> blockerIndices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (blockLegalityService.canBlock(gd, battlefield.get(i))) blockerIndices.add(i);
        }
        return combatSimulator.findBestBlockersExhaustive(gd, playerId, attackerIndices, blockerIndices);
    }

    private List<int[]> findBestBlockerAssignments(GameData gd, UUID playerId) {
        UUID opponentId = getOpponentId(gd, playerId);
        List<Permanent> oppBattlefield = gd.playerBattlefields.getOrDefault(opponentId, List.of());
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());

        List<Integer> attackerIndices = new ArrayList<>();
        for (int i = 0; i < oppBattlefield.size(); i++) {
            if (oppBattlefield.get(i).isAttacking()) attackerIndices.add(i);
        }
        List<Integer> blockerIndices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (blockLegalityService.canBlock(gd, battlefield.get(i))) {
                blockerIndices.add(i);
            }
        }
        return combatSimulator.findBestBlockers(gd, playerId, attackerIndices, blockerIndices);
    }

    private int findPermanentIndex(GameData gd, UUID playerId, UUID permanentId) {
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
        for (int i = 0; i < battlefield.size(); i++) {
            if (battlefield.get(i).getId().equals(permanentId)) return i;
        }
        return -1;
    }

    private UUID getOpponentId(GameData gd, UUID playerId) {
        for (UUID id : gd.orderedPlayerIds) {
            if (!id.equals(playerId)) return id;
        }
        return null;
    }
}
