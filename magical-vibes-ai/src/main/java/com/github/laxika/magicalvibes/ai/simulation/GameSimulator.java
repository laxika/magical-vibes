package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.ai.interaction.ReplacementOrderChoice;
import com.github.laxika.magicalvibes.ai.AiManaManager;
import com.github.laxika.magicalvibes.ai.AiUtils;
import com.github.laxika.magicalvibes.ai.GrantSubjectShapes;
import com.github.laxika.magicalvibes.ai.BoardEvaluator;
import com.github.laxika.magicalvibes.ai.CombatDamageAssignmentHeuristic;
import com.github.laxika.magicalvibes.ai.CombatSimulator;
import com.github.laxika.magicalvibes.ai.SizeGatedRemovalPump;
import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.ai.StaticBoostReading;
import com.github.laxika.magicalvibes.ai.TargetPolarity;
import com.github.laxika.magicalvibes.ai.TargetPolarityClassifier;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.CantBlockThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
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
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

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
    /** Caps list-pick enumeration so huge lists (e.g. card-name choices) don't blow up the tree. */
    private static final int MAX_LIST_OPTIONS = 8;

    private record BeholdSelection(UUID permanentId, Integer handCardIndex) {
    }

    private final GameService gameService;
    private final GameQueryService gameQueryService;
    private final BlockLegalityService blockLegalityService;
    private final CombatBlockService combatBlockService;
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

    GameSimulator(GameService gameService,
                  GameQueryService gameQueryService,
                  BlockLegalityService blockLegalityService,
                  GameActionAvailabilityService actionAvailabilityService,
                  com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService,
                  GameRegistry gameRegistry,
                  CombatAttackService combatAttackService,
                  ValidTargetService validTargetService,
                  CombatBlockService combatBlockService) {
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
                actionAvailabilityService.manaSpendRules());
        this.combatSimulator = new CombatSimulator(gameQueryService, blockLegalityService, boardEvaluator);
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        this.polarityClassifier = new TargetPolarityClassifier(amountEvaluationService);
        this.sizeGatedRemovalPump = new SizeGatedRemovalPump(gameQueryService, amountEvaluationService);
        this.validTargetService = validTargetService;
        this.combatBlockService = combatBlockService;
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
                actions.addAll(enumerateCastableSpells(gd, playerId));
            }
            actions.addAll(enumerateActivatedAbilities(gd, playerId));
            // Always can pass priority
            actions.add(new SimulationAction.PassPriority());
            return actions;
        }

        switch (awaitingInput) {
            case PendingInteraction.AttackerDeclaration ignored -> {
                List<Integer> availableIndices = combatAttackService.getAttackableCreatureIndices(gd, playerId);
                List<Integer> mustAttackIndices = combatAttackService.getMustAttackIndices(gd, playerId, availableIndices);
                // "All-in" excludes creatures that assign no combat damage (power <= 0, CR 510.1a)
                List<Integer> allInIndices = combatSimulator.filterZeroPowerAttackers(
                        gd, playerId, availableIndices, mustAttackIndices);
                // Use CombatSimulator to find best attackers, then also offer empty/must-only attack
                List<Integer> bestAttackers = combatSimulator.findBestAttackers(gd, playerId, availableIndices, mustAttackIndices);
                boolean forcedToAttack = combatAttackService.isOpponentForcedToAttack(gd, playerId);
                if (mustAttackIndices.isEmpty() && !forcedToAttack) {
                    actions.add(new SimulationAction.DeclareAttackers(List.of())); // no attack
                } else if (mustAttackIndices.isEmpty() && forcedToAttack) {
                    // Forced to attack with at least one — offer the first worth sending
                    List<Integer> forcedPool = allInIndices.isEmpty() ? availableIndices : allInIndices;
                    actions.add(new SimulationAction.DeclareAttackers(List.of(forcedPool.getFirst())));
                } else {
                    // Must-attack creatures must always be included
                    actions.add(new SimulationAction.DeclareAttackers(mustAttackIndices));
                }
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
     * Applies an action to the game state. The game state is mutated in place.
     * After applying, auto-resolves any pending decisions for other players.
     */
    public void applyAction(GameData gd, UUID playerId, SimulationAction action) {
        if (gd.session.active() != gd) { applyAction(gd.session.active(), playerId, action); return; }
        Player player = new Player(playerId, gd.playerIdToName.getOrDefault(playerId, "AI"));

        try {
            switch (action) {
                case SimulationAction.PlayCard pc -> executePlayCard(gd, player, pc);
                case SimulationAction.PassPriority ignored ->
                        gameService.passPriority(gd, player);
                case SimulationAction.DeclareAttackers da ->
                        gameService.declareAttackers(gd, player, da.attackerIndices(), null);
                case SimulationAction.DeclareBlockers db -> {
                    List<BlockerAssignment> assignments = db.blockerAssignments().stream()
                            .map(a -> new BlockerAssignment(a[0], a[1]))
                            .toList();
                    gameService.declareBlockers(gd, player, assignments);
                }
                case SimulationAction.ChooseCard cc ->
                        gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardIndexChosen(cc.cardIndex()));
                case SimulationAction.ChoosePermanent cp ->
                        gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.PermanentChosen(cp.permanentId()));
                case SimulationAction.ChooseColor col ->
                        gameService.handleInteractionAnswer(gd, player, listAnswer(gd, col.color()));
                case SimulationAction.MayAbilityChoice mac ->
                        gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.MayAbilityChosen(mac.accept()));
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
                        gameService.passPriority(gd, oppPlayer);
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
     * Enumerates the sorcery-speed spells the MCTS player could cast right now —
     * one action per candidate target (capped at {@link #MAX_TARGET_CANDIDATES}),
     * with the X value computed per target.
     */
    private List<SimulationAction.PlayCard> enumerateCastableSpells(GameData gd, UUID playerId) {
        List<SimulationAction.PlayCard> result = enumerateCastableSpellsFromSource(gd, playerId);
        UUID previousPlayer = gd.commandCastPlayerId, previousCard = gd.commandCastCardId;
        try {
            for (Card commander : gd.playerCommandZones.getOrDefault(playerId, List.of())) {
                if (!gd.isCommander(commander.getId()) || !gameQueryService.canCastSpellFromZone(
                        gd, commander, com.github.laxika.magicalvibes.model.Zone.COMMAND, playerId)) continue;
                gd.commandCastPlayerId = playerId; gd.commandCastCardId = commander.getId();
                result.addAll(enumerateCastableSpellsFromSource(gd, playerId));
            }
        } finally { gd.commandCastPlayerId = previousPlayer; gd.commandCastCardId = previousCard; }
        result.addAll(enumerateCastableSpellsFromHandOf(gd, playerId, gd.handPlayableBy(playerId)));
        return result;
    }

    /**
     * The spells {@code playerId} could cast from {@code handOwnerId}'s hand while Sen Triplets lets them, each
     * tagged with that hand's owner; empty without that permission or while another foreign-zone cast is open.
     */
    private List<SimulationAction.PlayCard> enumerateCastableSpellsFromHandOf(GameData gd, UUID playerId,
                                                                             UUID handOwnerId) {
        if (!gd.canPlayFromHandOf(playerId, handOwnerId) || gd.foreignHandPlayPlayerId != null
                || playerId.equals(gd.commandCastPlayerId)) {
            return List.of();
        }
        gd.foreignHandPlayPlayerId = playerId;
        gd.foreignHandOwnerId = handOwnerId;
        try {
            return enumerateCastableSpellsFromSource(gd, playerId);
        } finally {
            gd.foreignHandPlayPlayerId = null;
            gd.foreignHandOwnerId = null;
        }
    }

    private List<SimulationAction.PlayCard> enumerateCastableSpellsFromSource(GameData gd, UUID playerId) {
        List<SimulationAction.PlayCard> castable = new ArrayList<>();
        List<Card> hand = gd.castingSourceCards(playerId);
        if (hand == null) return castable;
        UUID handOwnerId = gd.isForeignHandPlay(playerId) ? gd.foreignHandOwnerId : null;

        ManaPool virtualPool = manaManager.buildVirtualManaPool(gd, playerId);
        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            // Policy (which legal moves to try): rollouts don't sequence land drops
            // here and only cast at sorcery speed, so lands and instants are skipped.
            if (card.hasType(CardType.LAND)) continue;
            if (card.hasType(CardType.INSTANT)) continue;
            // The simulator's downstream mana-payment / X helpers dereference the mana
            // cost, so costless alternate-cast cards are out of its scope.
            if (gd.baseManaCostOf(card) == null) continue;
            boolean hasX = gd.manaCostOf(card).hasX();
            // Legality/affordability is the engine's call: isCardPlayable covers mana
            // (every cost modifier / alternative-cost route, requiresCreatureMana),
            // timing, spell limits, target availability, ExileN and legendary-sorcery
            // rules. X>=1 stays AI policy — passed as the extra generic requirement,
            // mirroring AiDecisionEngine.canAffordSpell.
            int minXPolicy = hasX ? 1 : 0;
            if (!actionAvailabilityService.isCardPlayable(gd, playerId, card, virtualPool, minXPolicy)) {
                continue;
            }
            // Non-mana additional costs (sacrifice / graveyard-exile) must be payable.
            if (!castingCostService.canPayAdditionalSpellCosts(gd, playerId, card)) {
                continue;
            }
            // Policy: an extra-combat spell that grants no additional attacks (no
            // surviving attackers to untap, nothing held back after combat) is a dead
            // cast — the few rollout iterations can't reliably punish it, so skip it.
            if (card.getSpellEffects().stream()
                        .anyMatch(effect -> effect instanceof AdditionalCombatPhaseEffect extraCombat
                                && extraCombat.followedByMainPhase())
                    && spellEvaluator.extraCombatDamageGain(gd, card, playerId) <= 0) {
                continue;
            }
            // Policy: "can't block this turn" with no attackers (or no blockers to shut
            // off) is a dead cast — Panic Attack is legal with zero targets, and MCTS
            // would otherwise explore dumping it.
            if (card.getSpellEffects().stream()
                        .anyMatch(CantBlockThisTurnEffect.class::isInstance)
                    && spellEvaluator.estimateSpellValue(gd, card, playerId) <= 0) {
                continue;
            }
            // For targeted spells, enumerate candidate targets (policy: which targets
            // to offer) — one PlayCard per candidate so MCTS can compare targets
            // instead of trusting a fixed heuristic pick.
            if (EffectResolution.needsTarget(card) || card.isAura()) {
                List<UUID> candidates = findCandidateTargets(gd, card, playerId, MAX_TARGET_CANDIDATES);
                if (candidates.isEmpty()) continue; // no valid target
                for (UUID targetId : candidates) {
                    int xValue = 0;
                    if (hasX) {
                        // X depends on the target (lethal X vs a creature, max X to the face)
                        xValue = calculateSmartX(gd, card, targetId, virtualPool);
                        xValue = Math.min(xValue, getMaxXForDiscardCost(gd, playerId, card));
                        if (xValue <= 0) continue;
                    }
                    castable.add(new SimulationAction.PlayCard(i, targetId, xValue, gd.commandCastCardId, handOwnerId));
                }
                continue;
            }
            int xValue = 0;
            if (hasX) {
                xValue = calculateSmartX(gd, card, null, virtualPool);
                xValue = Math.min(xValue, getMaxXForDiscardCost(gd, playerId, card));
                if (xValue <= 0) continue;
            }
            castable.add(new SimulationAction.PlayCard(i, null, xValue, gd.commandCastCardId, handOwnerId));
        }
        return castable;
    }

    /**
     * Enumerates non-mana activated abilities as complete MCTS actions. Each legal target is a
     * separate action, so search evaluates the activation and target as one decision.
     */
    private List<SimulationAction.ActivateAbility> enumerateActivatedAbilities(GameData gd, UUID playerId) {
        List<SimulationAction.ActivateAbility> actions = new ArrayList<>();
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gd, playerId);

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

                int life = gd.getLife(playerId);
                boolean suicidalLifeCost = ability.getEffects().stream()
                        .filter(CostEffect.class::isInstance)
                        .map(CostEffect.class::cast)
                        .anyMatch(cost -> spellEvaluator.lifePaidForCost(gd, cost, playerId, source) >= life);
                if (suicidalLifeCost
                        || spellEvaluator.sacrificeCostConsumesOnlyBeneficiary(gd, ability, source, playerId)) {
                    continue;
                }

                if (!ability.isNeedsTarget() || ability.isSoleTargetChosenByOpponent()) {
                    actions.add(new SimulationAction.ActivateAbility(source.getId(), abilityIndex, null));
                    continue;
                }

                ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForAbility(
                        gd, source.getCard(), ability, playerId, permanentIndex);
                if (!validTargets.validGraveyardCardIds().isEmpty()) {
                    continue;
                }
                if (validTargets.minTargets() == 0) {
                    actions.add(new SimulationAction.ActivateAbility(source.getId(), abilityIndex, null));
                }
                int selectedAbilityIndex = abilityIndex;
                rankAbilityTargets(gd, playerId, source, ability, validTargets).stream()
                        .filter(targetId -> gameService.canActivateAbility(
                                gd, playerId, source, selectedAbilityIndex,
                                virtualPool, targetId, null))
                        .limit(MAX_TARGET_CANDIDATES)
                        .map(targetId -> new SimulationAction.ActivateAbility(
                                source.getId(), selectedAbilityIndex, targetId))
                        .forEach(actions::add);
            }
        }
        return actions;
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
        int additionalGenericCost =
                gameService.getActivatedAbilityAdditionalGenericCost(
                        gd, player.getId(), source, action.abilityIndex(),
                        action.targetId(), null);
        if (ability.getManaCost() != null || additionalGenericCost > 0) {
            manaManager.tapSourcesForAbilityCost(
                    gd, player.getId(), ability.getManaCost(), additionalGenericCost,
                    (index, manaAbilityIndex) -> {
                        if (manaAbilityIndex == null) {
                            gameService.tapPermanent(gd, player, index, ManaPaymentIntent.unspecified());
                        } else {
                            activateManaAbilityToPay(gd, player, index, manaAbilityIndex);
                        }
                    },
                    ability.isRequiresTap() ? source.getId() : null, ManaPaidFor.ability(source, ability));
            if (gd.interaction.isAwaitingInput()) {
                return;
            }
        }

        permanentIndex = findPermanentIndex(gd, player.getId(), action.permanentId());
        if (permanentIndex >= 0) {
            gameService.activateAbility(gd, player, permanentIndex, action.abilityIndex(),
                    0, action.targetId(), null);
        }
    }

    /**
     * Taps mana sources and plays the card from hand, paying any non-mana
     * additional costs (sacrifice / graveyard exile) heuristically.
     */
    private void executePlayCard(GameData gd, Player player, SimulationAction.PlayCard pc) {
        if (pc.commandCardId() != null) {
            gameService.castCommander(gd, player, pc.commandCardId(), () -> executePlayCard(gd, player,
                    new SimulationAction.PlayCard(0, pc.targetId(), pc.xValue())));
            return;
        }
        if (pc.handOwnerId() != null) {
            gameService.playFromHandOf(gd, player, pc.handOwnerId(), () -> executePlayCard(gd, player,
                    new SimulationAction.PlayCard(pc.handIndex(), pc.targetId(), pc.xValue())));
            return;
        }
        UUID playerId = player.getId();
        Card card = gd.castingSourceCards(playerId).get(pc.handIndex());
        BeholdSelection beholdSelection = computeBeholdSelection(gd, playerId, card);
        if (beholdSelection == null) {
            return;
        }
        tapLandsForCard(gd, playerId, card, pc.xValue());
        List<Integer> exileIndices = computeExileNGraveyardIndices(gd, playerId, card);
        UUID sacrificeId = computeSacrificeTarget(gd, playerId, card);
        List<UUID> multiSacrificeIds = computeMultiSacrificeTargets(gd, playerId, card);
        List<UUID> imposedSacrificeIds = computeImposedSacrificeTargets(
                gd, playerId, card, sacrificeId, multiSacrificeIds);
        if (imposedSacrificeIds == null) {
            return;
        }
        Integer discardIndex = computeDiscardCostIndex(gd, playerId, card);
        // A spell cast from the command zone or another player's hand isn't in the caster's own hand, so no index of
        // that hand is excluded from its discard costs.
        int handCostIndex = gd.isForeignHandPlay(playerId) || playerId.equals(gd.commandCastPlayerId)
                ? -1 : pc.handIndex();
        List<Integer> discardIndices = computeDiscardCostIndices(gd, playerId, card, handCostIndex, pc.xValue());
        UUID chosenAdditionalCostObjectId = computeOpponentOwnedExiledCard(gd, playerId, card);
        if (exileIndices != null || sacrificeId != null || discardIndex != null || discardIndices != null
                || !multiSacrificeIds.isEmpty()
                || !imposedSacrificeIds.isEmpty()
                || beholdSelection.permanentId() != null || beholdSelection.handCardIndex() != null
                || chosenAdditionalCostObjectId != null) {
            List<CastCosts.PayableCost> parts = castingCostService.additionalCostParts(gd, playerId, card);
            gameService.playCard(gd, player, CastRequest.forCard(pc.handIndex()).xValue(pc.xValue())
                    .targetId(pc.targetId())
                    .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.PERMANENT, listOf(sacrificeId),
                            List.of(), List.of()))
                    .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.GRAVEYARD_CARDS, List.of(),
                            List.of(), exileIndices))
                    .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.HAND_CARD, List.of(),
                            listOf(discardIndex), List.of()))
                    .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.HAND_CARDS, List.of(),
                            discardIndices, List.of()))
                    .pay(CostPayment.permanents(CastCosts.IMPOSED_SACRIFICE, imposedSacrificeIds))
                    .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.PERMANENTS, multiSacrificeIds,
                            List.of(), List.of()))
                    .pay(CastCosts.additionalPayment(parts, CastCosts.AdditionalSlot.BEHOLD,
                            listOf(beholdSelection.permanentId()), listOf(beholdSelection.handCardIndex()), List.of()))
                    .chosenAdditionalCostObjectId(chosenAdditionalCostObjectId).build());
        } else {
            gameService.playCard(gd, player, pc.handIndex(), pc.xValue(), pc.targetId(), null);
        }
    }

    /** {@code value} as a list of one, or an empty list when it is null. */
    private static <T> List<T> listOf(T value) {
        return value == null ? List.of() : List.of(value);
    }

    private UUID computeOpponentOwnedExiledCard(GameData gd, UUID playerId, Card card) {
        boolean requiresChoice = card.getCastingCosts().stream()
                .anyMatch(PutOpponentOwnedExiledCardIntoGraveyardCost.class::isInstance);
        if (!requiresChoice) {
            return null;
        }
        return gd.exiledCards.stream()
                .filter(exiled -> gd.playerIds.contains(exiled.ownerId()))
                .filter(exiled -> !playerId.equals(exiled.ownerId()))
                .map(exiled -> exiled.card().getId())
                .findFirst()
                .orElse(null);
    }

    private BeholdSelection computeBeholdSelection(GameData gd, UUID playerId, Card card) {
        BeholdAndExileCost cost = card.getCastingCosts().stream()
                .filter(BeholdAndExileCost.class::isInstance)
                .map(BeholdAndExileCost.class::cast)
                .findFirst()
                .orElse(null);
        boolean chooseCreatureOrRevealCreatureCard = card.getCastingCosts().stream()
                .anyMatch(ChooseCreatureOrRevealCreatureCardCost.class::isInstance);
        if (cost == null && !chooseCreatureOrRevealCreatureCard) {
            return new BeholdSelection(null, null);
        }

        PermanentPredicate permanentFilter = cost == null ? null : new PermanentHasSubtypePredicate(cost.subtype());
        for (Permanent permanent : gd.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (gameQueryService.cantBeChosen(gd, permanent)) {
                continue;
            }
            if (chooseCreatureOrRevealCreatureCard
                    ? gameQueryService.isCreature(gd, permanent)
                    : predicateEvaluationService.matchesPermanentPredicate(gd, permanent, permanentFilter)) {
                return new BeholdSelection(permanent.getId(), null);
            }
        }

        CardSubtypePredicate cardFilter = cost == null ? null : new CardSubtypePredicate(cost.subtype());
        List<Card> hand = gd.playerHands.getOrDefault(playerId, List.of());
        for (int i = 0; i < hand.size(); i++) {
            Card candidate = hand.get(i);
            if (!candidate.getId().equals(card.getId())
                    && (chooseCreatureOrRevealCreatureCard
                    ? candidate.hasType(CardType.CREATURE)
                    : predicateEvaluationService.matchesCardPredicate(candidate, cardFilter, candidate.getId(), gd))) {
                return new BeholdSelection(null, i);
            }
        }
        return null;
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
                gameService.playCard(gd, opponent, i, 0, null, null);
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
            ManaPool virtualPool = manaManager.buildVirtualManaPool(gd, opponentId);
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
                if (!castingCostService.canPayAdditionalSpellCosts(gd, opponentId, card)) continue;
                if (bestCard == null || gd.manaValueOf(card) > gd.manaValueOf(bestCard)) {
                    bestIndex = i;
                    bestCard = card;
                }
            }
            if (bestCard == null) return false;
            executePlayCard(gd, opponent, new SimulationAction.PlayCard(bestIndex, null, 0));
            return handNoLongerContains(gd, opponentId, bestCard);
        } catch (Exception e) {
            log.trace("Simulated opponent spell cast failed: {}", e.getMessage());
            return false;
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

    private void resolveInteraction(GameData gd, Player player, PendingInteraction awaiting) {
        switch (awaiting) {
            case PendingInteraction.AttackerDeclaration ignored -> {
                UUID pid = player.getId();
                List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(pid, List.of());
                List<Integer> available = new ArrayList<>();
                for (int i = 0; i < battlefield.size(); i++) {
                    Permanent perm = battlefield.get(i);
                    if (!gameQueryService.isCreature(gd, perm)) continue;
                    if (perm.isTapped()) continue;
                    if (perm.isSummoningSick() && !gameQueryService.hasKeyword(gd, perm, Keyword.HASTE)) continue;
                    if (gameQueryService.hasKeyword(gd, perm, Keyword.DEFENDER)) continue;
                    available.add(i);
                }
                List<Integer> mustAttack = combatAttackService.getMustAttackIndices(gd, pid, available);
                List<Integer> attackers = combatSimulator.findBestAttackers(gd, pid, available, mustAttack);
                // Ensure at least one attacker when forced (e.g. Trove of Temptation)
                if (attackers.isEmpty() && !available.isEmpty()
                        && combatAttackService.isOpponentForcedToAttack(gd, pid)) {
                    attackers = List.of(available.getFirst());
                }
                gameService.declareAttackers(gd, player, attackers, null);
            }
            case PendingInteraction.BlockerDeclaration ignored -> {
                List<int[]> blockers = findLegalBlockerAssignments(gd, player.getId());
                List<BlockerAssignment> assignments = blockers.stream()
                        .map(a -> new BlockerAssignment(a[0], a[1]))
                        .toList();
                gameService.declareBlockers(gd, player, assignments);
            }
            // Kinds with a real heuristic (which card is worth least, keyword priorities,
            // punisher declines, damage-assignment math, ordering picks) keep their policy.
            case PendingInteraction.HandCardChoice cc -> resolveHandCardChoice(gd, player, cc);
            case PendingInteraction.DiscardChoice cc -> resolveHandCardChoice(gd, player, cc);
            case PendingInteraction.ColorChoice ccCtx -> {
                if (ccCtx.context() instanceof ChoiceContext.KeywordGrantChoice kgc) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen(kgc.options().getFirst().name()));
                } else if (ccCtx.context() instanceof ChoiceContext.StorageMatrixUntapChoice) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen("LAND"));
                } else if (ccCtx.context() instanceof ChoiceContext.TeferisRealmTypeChoice) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen("CREATURE"));
                } else if (ccCtx.context() instanceof ChoiceContext.ReplacementEffectOrder order) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen(
                            ReplacementOrderChoice.choose(order, ccCtx.keys())));
                } else if (ccCtx.context() instanceof ChoiceContext.ChooseModeChoice
                        || ccCtx.context() instanceof ChoiceContext.GraveyardArrangement
                        || ccCtx.context() instanceof ChoiceContext.StackedModalTriggerModeChoice
                        || ccCtx.context() instanceof ChoiceContext.DeathExileReplacementChoice
                        || ccCtx.context() instanceof ChoiceContext.GraveyardExileReplacementChoice
                        || ccCtx.context() instanceof ChoiceContext.CastStepChoice) {
                    // A simulated payment step taps no mana, so the cast isn't made unless it must be (CR 601.2g).
                    String key = ccCtx.context() instanceof ChoiceContext.CastStepChoice step
                            && step.step() == com.github.laxika.magicalvibes.model.CastStep.PAYMENT
                            && ccCtx.keys().contains(com.github.laxika.magicalvibes.service.spell.CastAnnouncer.DONT_PAY)
                            ? com.github.laxika.magicalvibes.service.spell.CastAnnouncer.DONT_PAY
                            : ccCtx.keys().getFirst();
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen(key));
                } else {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen("RED"));
                }
            }
            case PendingInteraction.CombatDamageAssignment cda -> {
                Map<UUID, Integer> assignments = CombatDamageAssignmentHeuristic.assign(
                        cda, gd, gameQueryService);
                gameService.handleCombatDamageAssigned(gd, player, cda.attackerIndex(), assignments);
            }
            case PendingInteraction.Scry sc -> {
                if (sc.cards() != null) {
                    List<Integer> topOrder = new ArrayList<>();
                    for (int k = 0; k < sc.cards().size(); k++) topOrder.add(k);
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.ScryOrder(topOrder, List.of()));
                }
            }
            case PendingInteraction.LibraryReorder lr -> {
                if (lr.cards() != null) {
                    List<Integer> order = new ArrayList<>();
                    for (int k = 0; k < lr.cards().size(); k++) order.add(k);
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardOrder(order));
                }
            }
            case PendingInteraction.LookedAtCardsDistribution distribution -> {
                List<Integer> cardIndices = new ArrayList<>();
                for (int k = 0; k < distribution.cards().size(); k++) cardIndices.add(k);
                gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardDistribution(cardIndices));
            }
            case PendingInteraction.LibraryRevealChoice lrc -> {
                if (lrc.validCardIds() != null && !lrc.validCardIds().isEmpty()) {
                    if (lrc.lifeCostPerSelection() > 0) {
                        // Punisher reveal (e.g. Sword-Point Diplomacy): deny nothing (don't pay life)
                        gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardsChosen(List.of()));
                    } else {
                        // Normal library reveal: choose as many valid cards as the interaction allows.
                        gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardsChosen(
                                lrc.validCardIds().stream().limit(Math.max(0, lrc.maxCount())).toList()));
                    }
                }
            }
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
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardIndexChosen(p.validIndices().getFirst()));
                }
            }
            case InteractionOptions.GraveyardIndexPick p -> {
                if (p.validIndices() != null && !p.validIndices().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.GraveyardCardChosen(p.validIndices().getFirst()));
                }
            }
            case InteractionOptions.LibraryIndexPick p -> {
                if (p.cardCount() > 0) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.LibraryCardChosen(0));
                }
            }
            case InteractionOptions.PermanentPick p -> {
                if (!p.validIds().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.PermanentChosen(p.validIds().getFirst()));
                }
            }
            case InteractionOptions.MultiCardPick p -> {
                if (p.validCardIds() != null) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardsChosen(
                            p.validCardIds().stream().limit(p.maxCount()).toList()));
                }
            }
            case InteractionOptions.MultiPermanentPick p -> {
                if (p.validIds() != null) {
                    gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.PermanentsChosen(
                            p.validIds().stream().limit(p.maxCount()).toList()));
                }
            }
            case InteractionOptions.ListPick p -> {
                if (!p.options().isEmpty()) {
                    gameService.handleInteractionAnswer(gd, player, listAnswer(gd, p.options().getFirst()));
                }
            }
            case InteractionOptions.NumberPick p -> gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.NumberChosen(p.min()));
            case InteractionOptions.AcceptDecline ignored -> gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.MayAbilityChosen(true));
            case null, default -> {
                // Unenumerated (ordering/combat) or unknown — skip
            }
        }
    }

    private void resolveHandCardChoice(GameData gd, Player player, PendingInteraction.HandChoice cc) {
        if (cc.validIndices() != null && !cc.validIndices().isEmpty()) {
            // Pick lowest value card
            List<Card> hand = gd.playerHands.get(player.getId());
            int bestIdx = cc.validIndices().iterator().next();
            if (hand != null) {
                bestIdx = cc.validIndices().stream()
                        .min(Comparator.comparingDouble(idx ->
                                spellEvaluator.estimateSpellValue(gd, hand.get(idx), player.getId())))
                        .orElse(bestIdx);
            }
            gameService.handleInteractionAnswer(gd, player, new InteractionAnswer.CardIndexChosen(bestIdx));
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

    private void tapLandsForCard(GameData gd, UUID playerId, Card card, int xValue) {
        if (gd.baseManaCostOf(card) == null) return;
        ManaCost cost = gd.manaCostOf(card);
        ManaPool currentPool = gd.playerManaPools.get(playerId);
        Player player = new Player(playerId, "sim");
        ManaPaidFor.Spell paidFor = ManaPaidFor.Spell.of(card, false, cost.hasX() ? xValue : 0);
        ManaSpendContext context = manaManager.contextFor(gd, playerId, currentPool, paidFor);

        if (card.isRequiresBasicLandMana()) {
            if (cost.canPayBasicLandOnly(currentPool, context, xValue, 0)) return;
            manaManager.tapBasicLandsForCost(gd, playerId, cost, xValue,
                    (index, abilityIndex) -> {
                        if (abilityIndex == null) {
                            gameService.tapPermanent(gd, player, index, ManaPaymentIntent.unspecified());
                        } else {
                            activateManaAbilityToPay(gd, player, index, abilityIndex);
                        }
                    }, paidFor);
            return;
        }
        if (card.isRequiresCreatureMana()) {
            if (cost.canPayCreatureOnly(currentPool, context, 0)) return;
            List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
            for (int i = 0; i < battlefield.size(); i++) {
                Permanent perm = battlefield.get(i);
                if (perm.isTapped()) continue;
                if (!gameQueryService.isCreature(gd, perm)) continue;
                if (perm.isSummoningSick()
                        && !gameQueryService.hasKeyword(gd, perm, Keyword.HASTE)) continue;
                if (!tapOrActivateMana(gd, player, perm, i, cost, currentPool)) continue;
                currentPool = gd.playerManaPools.get(playerId);
                if (cost.canPayCreatureOnly(currentPool, context, 0)) return;
            }
            return;
        }

        boolean alreadyPaid;
        if (cost.hasX() && card.hasXColorRestriction()) {
            alreadyPaid = cost.canPay(currentPool, context, xValue, card.getXColorRestrictions(), 0);
        } else {
            alreadyPaid = cost.canPay(currentPool, context, xValue);
        }
        if (alreadyPaid) return;

        if (cost.hasX() && card.hasXColorRestriction()) {
            // Restricted-X payment needs the card-specific color constraint, which the
            // general additional-generic planner cannot represent.
            List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
            for (int i = 0; i < battlefield.size(); i++) {
                Permanent perm = battlefield.get(i);
                if (perm.isTapped()) continue;
                if (gameQueryService.isCreature(gd, perm) && perm.isSummoningSick()
                        && !gameQueryService.hasKeyword(gd, perm, Keyword.HASTE)) continue;
                if (!tapOrActivateMana(gd, player, perm, i, cost, currentPool)) continue;
                currentPool = gd.playerManaPools.get(playerId);
                if (cost.canPay(currentPool, context, xValue, card.getXColorRestrictions(), 0)) return;
            }
            return;
        }

        manaManager.tapSourcesForCost(gd, playerId, cost, xValue,
                (index, abilityIndex) -> {
                    if (abilityIndex == null) {
                        gameService.tapPermanent(gd, player, index, ManaPaymentIntent.unspecified());
                    } else {
                        activateManaAbilityToPay(gd, player, index, abilityIndex);
                    }
                }, paidFor);
    }

    /**
     * Computes graveyard card indices to exile for a cost that exiles an exact number of
     * graveyard cards of a given type. Returns null if the card has no such cost.
     */
    private List<Integer> computeExileNGraveyardIndices(GameData gd, UUID playerId, Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof CostEffect cost && cost.consumedGraveyardCardCount() > 0) {
                int count = cost.consumedGraveyardCardCount();
                CardType requiredType = cost.consumedGraveyardCardType();
                ExileCardsFromGraveyardCost exactCost = effect instanceof ExileCardsFromGraveyardCost e
                        ? e : null;
                List<Card> graveyard = gd.playerGraveyards.getOrDefault(playerId, List.of());
                List<Integer> matchingIndices = new ArrayList<>();
                for (int i = 0; i < graveyard.size(); i++) {
                    Card c = graveyard.get(i);
                    if ((requiredType == null || c.hasType(requiredType))
                            && (exactCost == null || exactCost.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            c, exactCost.predicate(), c.getId(), gd))) {
                        matchingIndices.add(i);
                    }
                }
                if (matchingIndices.size() < count) return null;
                return new ArrayList<>(matchingIndices.subList(0, count));
            }
        }
        return null;
    }

    /**
     * Finds the first valid hand card to pay a card's single-card discard additional cast cost.
     * Returns null if the card has no such cost (or, defensively, no valid discard exists —
     * enumeration already filters unpayable casts via canPayAdditionalSpellCosts).
     */
    private Integer computeDiscardCostIndex(GameData gd, UUID playerId, Card card) {
        DiscardCardTypeCost fixedCost = findDiscardCardTypeCost(card);
        if (fixedCost != null && fixedCost.count() > 1) {
            return null;
        }
        List<Integer> valid = castingCostService.validDiscardCostIndices(gd, playerId, card);
        return valid == null || valid.isEmpty() ? null : valid.get(0);
    }

    /** Returns the number of cards available for a spell's X-discard additional cost. */
    private int getMaxXForDiscardCost(GameData gd, UUID playerId, Card card) {
        DiscardXCardsCost cost = card.getCastingCosts().stream()
                .filter(DiscardXCardsCost.class::isInstance)
                .map(DiscardXCardsCost.class::cast)
                .findFirst()
                .orElse(null);
        if (cost == null) {
            return Integer.MAX_VALUE;
        }
        List<Card> hand = gd.playerHands.getOrDefault(playerId, List.of());
        if (cost.predicate() == null) {
            return Math.max(0, hand.size() - 1);
        }
        long matching = hand.stream()
                .filter(candidate -> predicateEvaluationService.matchesCardPredicate(
                        candidate, cost.predicate(), candidate.getId(), gd))
                .count();
        if (predicateEvaluationService.matchesCardPredicate(card, cost.predicate(), card.getId(), gd)) {
            matching--;
        }
        return (int) Math.max(0, matching);
    }

    /** Selects pre-removal hand indices for a spell's fixed multi-card or X-discard cost. */
    private List<Integer> computeDiscardCostIndices(GameData gd, UUID playerId, Card card,
                                                    int spellIndex, int xValue) {
        DiscardCardTypeCost fixedCost = findDiscardCardTypeCost(card);
        if (fixedCost != null && fixedCost.count() > 1) {
            List<Integer> valid = castingCostService.validDiscardCostIndices(gd, playerId, card);
            if (valid == null || valid.size() < fixedCost.count()) {
                return null;
            }
            return new ArrayList<>(valid.subList(0, fixedCost.count()));
        }

        DiscardXCardsCost cost = card.getCastingCosts().stream()
                .filter(DiscardXCardsCost.class::isInstance)
                .map(DiscardXCardsCost.class::cast)
                .findFirst()
                .orElse(null);
        if (cost == null) {
            return null;
        }
        List<Card> hand = gd.playerHands.getOrDefault(playerId, List.of());
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size() && indices.size() < xValue; i++) {
            Card candidate = hand.get(i);
            if (i != spellIndex && (cost.predicate() == null
                    || predicateEvaluationService.matchesCardPredicate(candidate, cost.predicate(), candidate.getId(), gd))) {
                indices.add(i);
            }
        }
        return indices;
    }

    private DiscardCardTypeCost findDiscardCardTypeCost(Card card) {
        return card.getCastingCosts().stream()
                .filter(DiscardCardTypeCost.class::isInstance)
                .map(DiscardCardTypeCost.class::cast)
                .findFirst()
                .orElse(null);
    }

    /**
     * Finds the first valid sacrifice target for the card's sacrifice cost.
     * Returns null if the card has no sacrifice cost. Multi-permanent sacrifice costs are paid
     * through their own list field — see {@link #computeMultiSacrificeTargets}.
     */
    private UUID computeSacrificeTarget(GameData gd, UUID playerId, Card card) {
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof SacrificePermanentCost multipleSacrifice && multipleSacrifice.multiple()
                    || effect instanceof TapAnyNumberOfPermanentsCost
                    || effect instanceof TapMultiplePermanentsCost
                    || effect instanceof TeamworkCost
                    || effect instanceof WaterbendCost
                    || effect instanceof ReturnPermanentToHandCost anyNumberReturn && anyNumberReturn.anyNumber()) {
                continue;
            }
            if (effect instanceof CostEffect cost) {
                if (effect instanceof AnyOfCost anyOf
                        && anyOf.alternatives().stream().anyMatch(DiscardCardTypeCost.class::isInstance)
                        && !castingCostService.validDiscardCostIndices(gd, playerId, card).isEmpty()) {
                    continue;
                }
                PermanentPredicate filter = cost.consumedPermanentFilter();
                if (filter != null) {
                    return battlefield.stream()
                            .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, filter))
                            .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                            .findFirst().map(Permanent::getId).orElse(null);
                }
            }
        }
        return null;
    }

    /**
     * Finds the permanents to pay a multi-permanent additional cast cost (Phyrexian Tribute's
     * "sacrifice two creatures", Burn at the Stake's "tap any number", Infernal Harvest's
     * "return any number"). Returns an empty list when the card has no such cost or too few
     * matching permanents — the engine rejects the cast unless the required count of ids arrive,
     * and enumeration already filters unpayable casts via {@code canPayAdditionalSpellCosts}.
     */
    private List<UUID> computeMultiSacrificeTargets(GameData gd, UUID playerId, Card card) {
        List<Permanent> battlefield = gd.playerBattlefields.getOrDefault(playerId, List.of());
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof SacrificePermanentCost cost && cost.multiple()) {
                // The all form needs no ids (every matching permanent is sacrificed) and the X form is an activation
                // cost only.
                if (cost.allForm() || cost.xForm()) {
                    continue;
                }
                if (cost.anyNumberForm()) {
                    return battlefield.stream()
                            .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                            .limit(cost.count())
                            .map(Permanent::getId)
                            .toList();
                }
                if (cost.halfForm()) {
                    List<Permanent> matching = battlefield.stream()
                            .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                            .toList();
                    int required = cost.halfOf(matching.size());
                    List<UUID> chosen = matching.stream()
                            .limit(required)
                            .map(Permanent::getId)
                            .toList();
                    return chosen.size() == required ? chosen : List.of();
                }
                List<UUID> chosen = battlefield.stream()
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                        .limit(cost.count())
                        .map(Permanent::getId)
                        .toList();
                return chosen.size() == cost.count() ? chosen : List.of();
            }
            if (effect instanceof TapMultiplePermanentsCost cost
                    && cost.count() instanceof Fixed fixed) {
                List<UUID> chosen = battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                        .limit(fixed.value())
                        .map(Permanent::getId)
                        .toList();
                return chosen.size() == fixed.value() ? chosen : List.of();
            }
            if (effect instanceof WaterbendCost cost) {
                return battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                        .filter(p -> gameQueryService.isArtifact(gd, p)
                                || gameQueryService.isCreature(gd, p))
                        .limit(cost.amount())
                        .map(Permanent::getId)
                        .toList();
            }
            if (effect instanceof TapAnyNumberOfPermanentsCost cost) {
                return battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                        .map(Permanent::getId)
                        .toList();
            }
            if (effect instanceof TapMultiplePermanentsCost cost && cost.count() instanceof Fixed fixed) {
                List<UUID> chosen = battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                        .limit(fixed.value())
                        .map(Permanent::getId)
                        .toList();
                return chosen.size() == fixed.value() ? chosen : List.of();
            }
            if (effect instanceof TeamworkCost cost) {
                int totalPower = 0;
                List<UUID> chosen = new ArrayList<>();
                List<Permanent> candidates = battlefield.stream()
                        .filter(p -> !p.isTapped())
                        .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                        .filter(p -> gameQueryService.isCreature(gd, p))
                        .sorted(Comparator.comparingInt(
                                (Permanent p) -> gameQueryService.getEffectivePower(gd, p)).reversed())
                        .toList();
                for (Permanent candidate : candidates) {
                    chosen.add(candidate.getId());
                    totalPower += gameQueryService.getEffectivePower(gd, candidate);
                    if (totalPower >= cost.requiredPower()) {
                        return chosen;
                    }
                }
                return List.of();
            }
            if (effect instanceof ReturnPermanentToHandCost cost && cost.anyNumber()) {
                return battlefield.stream()
                        .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gd, p, cost.filter()))
                        .filter(p -> !gameQueryService.cantBeChosen(gd, p))
                        .map(Permanent::getId)
                        .toList();
            }
        }
        return List.of();
    }

    private List<UUID> computeImposedSacrificeTargets(
            GameData gd, UUID playerId, Card card, UUID singleConsumedPermanentId,
            List<UUID> otherConsumedPermanentIds) {
        com.github.laxika.magicalvibes.service.cast.CastingCostService.ImposedSacrificeRequirement requirement =
                castingCostService.getImposedSacrificeRequirementForSpell(gd, card);
        if (requirement == null || requirement.isEmpty()) {
            return List.of();
        }

        Set<UUID> unavailableIds = new HashSet<>();
        if (singleConsumedPermanentId != null) {
            unavailableIds.add(singleConsumedPermanentId);
        }
        unavailableIds.addAll(otherConsumedPermanentIds);

        List<UUID> selectedIds = gd.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !unavailableIds.contains(permanent.getId()))
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gd, permanent, requirement.filter()))
                .limit(requirement.count())
                .map(Permanent::getId)
                .toList();
        return selectedIds.size() == requirement.count() ? selectedIds : null;
    }

    /** Activates a mana ability to pay for the simulated action, so its triggers wait for it (CR 603.3). */
    private void activateManaAbilityToPay(GameData gd, Player player, int index, int abilityIndex) {
        gameService.activateAbility(gd, player, index, abilityIndex, null, null, null, null, null,
                ManaPaymentIntent.unspecified());
    }

    /**
     * Taps a permanent for mana or activates its mana ability in simulation.
     * Returns true if the permanent was tapped, false if it has no mana production.
     */
    private boolean tapOrActivateMana(GameData gd, Player player, Permanent perm, int index, ManaCost cost, ManaPool currentPool) {
        // Check activated mana abilities (basic lands, dual lands, pain lands, etc.)
        var abilities = manaManager.activatedAbilitiesFor(gd, perm);
        Integer bestIndex = null;
        int bestScore = -1;
        for (int j = 0; j < abilities.size(); j++) {
            if (!manaManager.canTapForManaNow(abilities.get(j), j, perm, gd, player.getId())) continue;
            int score = scoreAbilityForSim(abilities.get(j), cost, currentPool);
            if (score > bestScore) {
                bestScore = score;
                bestIndex = j;
            }
        }
        if (bestIndex == null) return false;
        activateManaAbilityToPay(gd, player, index, bestIndex);
        return true;
    }

    private int scoreAbilityForSim(com.github.laxika.magicalvibes.model.ActivatedAbility ability, ManaCost cost, ManaPool pool) {
        boolean hasSideEffects = ability.getEffects().stream()
                .anyMatch(e -> e instanceof DealDamageEffect dmg
                        && dmg.players() instanceof PlayerSubject.You);
        var coloredCosts = cost.getColoredCosts();
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof ManaProducingEffect mp) {
                ManaColor color = mp.estimatedManaColor();
                if (color != null) {
                    int needed = coloredCosts.getOrDefault(color, 0);
                    int have = pool.get(color);
                    if (needed > have) return hasSideEffects ? 15 : 20;
                    return hasSideEffects ? 1 : 5;
                }
                if (mp.estimatedCountsAllColors()) return hasSideEffects ? 1 : 5;
            }
        }
        return 0;
    }

    private int calculateSmartX(GameData gd, Card card, UUID targetId, ManaPool virtualPool) {
        ManaCost cost = gd.manaCostOf(card);
        int costModifier = castingCostService.getCastCostModifier(gd, gd.activePlayerId, card);
        int maxX = manaManager.calculateMaxAffordableX(gd, gd.activePlayerId, card, virtualPool, costModifier);
        maxX = manaManager.clampByXValueCap(gd, gd.activePlayerId, card, maxX);
        if (maxX <= 0) {
            return 0;
        }

        Permanent target = targetId == null ? null : gameQueryService.findPermanentById(gd, targetId);
        if (target != null) {
            // "Target creature with mana value X" (Entrancing Melody, Detonate): X is dictated by
            // the target, not chosen. Announcing anything else makes the cast illegal, and the
            // failure is silent here — executePlayCard taps the mana before the engine rejects it,
            // so the search would learn the spell burns mana for nothing and stop casting it.
            // 0 drops the target from enumeration when its mana value is out of reach.
            if (AiUtils.hasManaValueEqualsXTarget(card)) {
                int manaValue = gameQueryService.getPermanentManaValue(gd, target);
                return manaValue >= 1 && manaValue <= maxX ? manaValue : 0;
            }
            if (AiUtils.hasManaValueAtMostXTarget(card)) {
                int manaValue = gameQueryService.getPermanentManaValue(gd, target);
                return manaValue <= maxX ? Math.max(1, manaValue) : 0;
            }
            if (gameQueryService.isCreature(gd, target)) {
                int toughness = gameQueryService.getEffectiveToughness(gd, target);
                return Math.min(toughness, maxX);
            }
        }

        return maxX;
    }

    /**
     * Ranked, distinct target candidates for a spell or aura, best first, capped at
     * {@code maxCandidates}. Player-only and graveyard targeting stay single-candidate
     * to limit root branching; creature targeting offers the top two plus (for
     * "any target" spells) the opponent's face.
     */
    private List<UUID> findCandidateTargets(GameData gd, Card card, UUID playerId, int maxCandidates) {
        UUID opponentId = getOpponentId(gd, playerId);

        // Handle player-only targeting (e.g. Haunting Echoes, Mind Rot)
        Set<TargetType> allowedTargets = EffectResolution.computeAllowedTargets(card);
        if (allowedTargets.contains(TargetType.PLAYER) && !allowedTargets.contains(TargetType.PERMANENT)) {
            return List.of(opponentId);
        }

        // Handle graveyard targeting (e.g. Unburial Rites, Gruesome Encore)
        if (allowedTargets.contains(TargetType.GRAVEYARD)) {
            UUID graveyardTarget = findBestGraveyardTarget(gd, card, playerId, opponentId);
            return graveyardTarget == null ? List.of() : List.of(graveyardTarget);
        }

        // Handle auras — beneficial auras target own creatures, detrimental target opponent's
        if (card.isAura()) {
            // Controller-beneficial land auras (mana ramp like Wild Growth / Fertile Ground) help
            // whoever controls the enchanted land — enchant one of the AI's own lands, preferring
            // untapped ones so the extra mana is usable this turn.
            if (isControllerBeneficialLandAura(card)) {
                return gd.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .filter(p -> passesTargetFilter(gd, card, p, playerId))
                        .sorted(Comparator.comparing(Permanent::isTapped))
                        .limit(Math.min(2, maxCandidates))
                        .map(Permanent::getId)
                        .toList();
            }
            boolean isBeneficial = false;
            for (CardEffect effect : card.getStaticEffects()) {
                PermanentSubject boosted = StaticBoostReading.boostSubject(effect);
                if ((boosted != null && GrantSubjectShapes.namesAttachedCreature(boosted))
                        || (effect instanceof KeywordGrantingEffect grant
                        && GrantSubjectShapes.namesAttachedCreature(grant.subject()))) {
                    isBeneficial = true;
                    break;
                }
            }
            if (isBeneficial) {
                return gd.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .filter(p -> gameQueryService.isCreature(gd, p))
                        .filter(p -> passesTargetFilter(gd, card, p, playerId))
                        .sorted(Comparator.comparingInt(
                                (Permanent p) -> gameQueryService.getEffectiveToughness(gd, p)).reversed())
                        .limit(Math.min(2, maxCandidates))
                        .map(Permanent::getId)
                        .toList();
            }
            // Detrimental aura — fall through to opponent's battlefield targeting below
        }

        // Beneficial non-aura spells (pumps, keyword grants, untaps, …) normally aim at the
        // caster's own board. Exception: pumping an undersized opponent creature so a
        // size-gated removal in hand / on board (Smite the Monstrous, Intrepid Hero, …)
        // becomes legal — MCTS must be able to explore that line.
        TargetPolarity polarity = polarityClassifier.classifyCard(gd, card, playerId);
        if (polarity == TargetPolarity.BENEFICIAL) {
            List<UUID> candidates = new ArrayList<>();
            gd.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(p -> passesTargetFilter(gd, card, p, playerId))
                    .sorted(Comparator.comparingInt((Permanent p) ->
                            gameQueryService.getEffectivePower(gd, p)
                                    + gameQueryService.getEffectiveToughness(gd, p)).reversed())
                    .limit(Math.min(2, maxCandidates))
                    .map(Permanent::getId)
                    .forEach(candidates::add);

            if (candidates.size() < maxCandidates) {
                sizeGatedRemovalPump.findEnabledOpponentCreatures(
                                gd, card, playerId, opponentId)
                        .stream()
                        .filter(p -> passesTargetFilter(gd, card, p, playerId))
                        .sorted(Comparator.comparingInt((Permanent p) ->
                                gameQueryService.getEffectivePower(gd, p)).reversed())
                        .map(Permanent::getId)
                        .filter(id -> !candidates.contains(id))
                        .limit((long) maxCandidates - candidates.size())
                        .forEach(candidates::add);
            }
            return candidates;
        }

        List<Permanent> oppBattlefield = gd.playerBattlefields.getOrDefault(opponentId, List.of());
        List<UUID> candidates = new ArrayList<>();

        // Prefer creatures that pass the target filter, biggest power first
        oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gd, p))
                .filter(p -> passesTargetFilter(gd, card, p, playerId))
                .sorted(Comparator.comparingInt(
                        (Permanent p) -> gameQueryService.getEffectivePower(gd, p)).reversed())
                .limit(Math.min(2, maxCandidates))
                .map(Permanent::getId)
                .forEach(candidates::add);

        // "Any target" spells (creature/planeswalker/player) can also go to the opponent's
        // face. The permanent fallback below must stay out of reach for them: it would pick
        // illegal targets like lands (a null target filter passes everything).
        if (allowedTargets.contains(TargetType.PLAYER) && candidates.size() < maxCandidates) {
            candidates.add(opponentId);
        }

        // Fall back to any permanent that passes the target filter (e.g., artifacts/enchantments for Naturalize)
        if (candidates.isEmpty()) {
            oppBattlefield.stream()
                    .filter(p -> passesTargetFilter(gd, card, p, playerId))
                    .findFirst()
                    .map(Permanent::getId)
                    .ifPresent(candidates::add);
        }
        return candidates;
    }

    /**
     * True for an aura whose only benefit accrues to the controller of the enchanted land — a
     * mana-ramp land aura like Wild Growth, Fertile Ground, or Overgrowth (an
     * {@link AddManaOnEnchantedLandTapEffect} in the land-tap slot), or one that grants the enchanted
     * land a mana ability (Grafted Growth). Such auras must be attached to one of the AI's own
     * lands; enchanting the opponent's land would ramp the opponent.
     */
    private static boolean isControllerBeneficialLandAura(Card card) {
        return card.isAura() && (WatchedAbilities.rawEffects(
                WatchedAbilities.printed(card, Triggers.playerTapsLandForMana(), Zone.BATTLEFIELD)).stream()
                .anyMatch(AddManaOnEnchantedLandTapEffect.class::isInstance)
                || card.getStaticEffects().stream().anyMatch(GrantSubjectShapes::grantsManaAbilityToAttached));
    }

    private UUID findBestGraveyardTarget(GameData gd, Card card, UUID playerId, UUID opponentId) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (!effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)) continue;

            List<Card> candidates;
            if (effect instanceof ReturnCardFromGraveyardEffect rge) {
                candidates = getSimGraveyardCandidates(gd, rge.source(), playerId, opponentId);
                if (rge.filter() != null) {
                    candidates = candidates.stream()
                            .filter(c -> predicateEvaluationService.matchesCardPredicate(c, rge.filter(), card.getId(), gd))
                            .toList();
                }
            } else {
                candidates = getSimGraveyardCandidates(
                        gd, effect.targetSpec().graveyardScope().orElseThrow(), playerId, opponentId);
            }

            if (!candidates.isEmpty()) {
                return candidates.stream()
                        .max(Comparator.comparingInt((Card ranked) -> gd.manaValueOf(ranked)))
                        .map(Card::getId)
                        .orElse(null);
            }
        }
        return null;
    }

    private List<Card> getSimGraveyardCandidates(GameData gd, GraveyardSearchScope scope,
                                                  UUID playerId, UUID opponentId) {
        List<Card> candidates = new ArrayList<>();
        switch (scope) {
            case CONTROLLERS_GRAVEYARD -> candidates.addAll(
                    gd.playerGraveyards.getOrDefault(playerId, List.of()));
            case OPPONENT_GRAVEYARD -> candidates.addAll(
                    gd.playerGraveyards.getOrDefault(opponentId, List.of()));
            case ALL_GRAVEYARDS -> {
                for (UUID pid : gd.orderedPlayerIds) {
                    candidates.addAll(gd.playerGraveyards.getOrDefault(pid, List.of()));
                }
            }
        }
        return candidates;
    }

    private boolean passesTargetFilter(GameData gd, Card card, Permanent target, UUID controllerId) {
        if (card.getTargetFilter() == null) {
            return true;
        }
        try {
            predicateEvaluationService.validateTargetFilter(card.getTargetFilter(), target,
                    FilterContext.of(gd)
                            .withSourceCardId(card.getId())
                            .withSourceControllerId(controllerId));
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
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
