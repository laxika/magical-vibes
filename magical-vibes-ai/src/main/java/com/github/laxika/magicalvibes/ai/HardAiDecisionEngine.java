package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.UnlessAnswer;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TriggeredManaAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastForMadnessCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastForMiracleCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ControlStealingEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CreatureBoostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RegenerationEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalKind;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityContext;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hard difficulty AI that uses Information Set Monte Carlo Tree Search (IS-MCTS)
 * to make decisions. Falls back to SpellEvaluator/CombatSimulator-based logic
 * (same as Medium) when MCTS is not applicable (0-1 options) or fails.
 */
@Slf4j
public class HardAiDecisionEngine extends AiDecisionEngine {

    private static final int MCTS_BUDGET = 50000;

    private final SpellEvaluator spellEvaluator;
    private final BoardEvaluator boardEvaluator;
    private final CombatSimulator combatSimulator;
    private MCTSEngine mctsEngine;
    private final GameSimulator gameSimulator;
    private final RaceEvaluator raceEvaluator;
    private final AmountEvaluationService amountEvaluationService;

    /** Derived values shared only while one unchanged game state is being evaluated. */
    private final class DecisionContext {
        private final GameData gameData;
        private VirtualManaPool virtualManaPool;
        private long virtualManaPoolStateVersion = -1;

        private DecisionContext(GameData gameData) {
            this.gameData = gameData;
        }

        private VirtualManaPool virtualManaPool() {
            long stateVersion = gameData.domainStateVersion();
            if (virtualManaPool == null || virtualManaPoolStateVersion != stateVersion) {
                virtualManaPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
                virtualManaPoolStateVersion = stateVersion;
            }
            return virtualManaPool;
        }
    }

    public HardAiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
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

    public HardAiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
                                AiGameActions gameActions, GameQueryService gameQueryService,
                                BlockLegalityService blockLegalityService,
                                CombatAttackService combatAttackService,
                                GameActionAvailabilityService actionAvailabilityService,
                                CastingCostService castingCostService,
                                CastingPermissionService castingPermissionService,
                                TargetValidationService targetValidationService,
                                TargetLegalityService targetLegalityService) {
        super(gameId, aiPlayer, gameRegistry, gameActions, gameQueryService, blockLegalityService, combatAttackService, actionAvailabilityService, castingCostService, castingPermissionService, targetValidationService, targetLegalityService);
        this.boardEvaluator = new BoardEvaluator(gameQueryService);
        this.spellEvaluator = new SpellEvaluator(gameQueryService, boardEvaluator,
                actionAvailabilityService.manaSpendRules());
        this.combatSimulator = new CombatSimulator(gameQueryService, blockLegalityService, boardEvaluator);
        this.gameSimulator = HeadlessSimulationContext.getSimulator();
        this.mctsEngine = new MCTSEngine(gameSimulator);
        this.raceEvaluator = new RaceEvaluator(gameQueryService);
        this.amountEvaluationService = new AmountEvaluationService(
                new PredicateEvaluationService(gameQueryService), gameQueryService);
    }

    /** Package-private setter for injecting a deterministic MCTSEngine in tests. */
    void setMctsEngine(MCTSEngine mctsEngine) {
        this.mctsEngine = mctsEngine;
    }

    /** Overrides the MCTS per-decision think time (see {@code ai.mcts.time-budget-ms}). */
    public void setMctsTimeBudgetMs(long timeBudgetMs) {
        this.mctsEngine.setTimeBudgetMs(timeBudgetMs);
    }

    /** Overrides the MCTS parallel worker count (see {@code ai.mcts.parallelism}). */
    public void setMctsParallelism(int parallelism) {
        this.mctsEngine.setParallelism(parallelism);
    }

    // ===== Smart Land Selection =====

    /**
     * When multiple lands are in hand, picks the land that maximizes the total
     * value of castable spells this turn. Ties are broken by color coverage —
     * how many colored mana requirements in hand the land helps satisfy.
     */
    @Override
    protected boolean tryPlayLand(GameData gameData) {
        int landsPlayed = gameData.landDropsUsedThisTurn(aiPlayer.getId());
        if (landsPlayed >= gameQueryService.getMaxLandsThisTurn(gameData, aiPlayer.getId())) {
            return false;
        }

        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) {
            return false;
        }

        // Collect all land indices in hand
        List<Integer> landIndices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).hasType(CardType.LAND)) {
                landIndices.add(i);
            }
        }

        if (landIndices.isEmpty()) {
            return false;
        }

        // If only one land, play it directly
        if (landIndices.size() == 1) {
            return super.tryPlayLand(gameData);
        }

        // Multiple lands: evaluate which one enables the most valuable spells
        VirtualManaPool basePool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

        // Collect non-land spells for evaluation
        List<Card> spells = new ArrayList<>();
        for (Card card : hand) {
            if (!card.hasType(CardType.LAND) && gameData.baseManaCostOf(card) != null) {
                spells.add(card);
            }
        }

        int bestLandIndex = landIndices.getFirst();
        double bestSpellValue = -1;
        int bestColorCoverage = -1;

        for (int landIdx : landIndices) {
            Card landCard = hand.get(landIdx);

            // Build hypothetical pool with this land's mana added
            VirtualManaPool hypotheticalPool = new VirtualManaPool(basePool);
            manaManager.addCardManaToPool(gameData, landCard, hypotheticalPool);

            // Primary score: total value of castable spells
            double spellValue = 0;
            for (Card spell : spells) {
                if (isSpellCastable(gameData, spell, hypotheticalPool)) {
                    spellValue += spellEvaluator.estimateSpellValue(gameData, spell, aiPlayer.getId());
                }
            }

            // Tiebreaker: how many colored requirements in hand this land helps satisfy
            int colorCoverage = computeColorCoverage(gameData, landCard, basePool, spells);

            if (spellValue > bestSpellValue
                    || (spellValue == bestSpellValue && colorCoverage > bestColorCoverage)) {
                bestSpellValue = spellValue;
                bestColorCoverage = colorCoverage;
                bestLandIndex = landIdx;
            }
        }

        Card landCard = hand.get(bestLandIndex);
        log.info("AI (Hard): Playing land {} (best of {} options, spell value={}, coverage={}) in game {}",
                landCard.getName(), landIndices.size(),
                String.format("%.1f", bestSpellValue), bestColorCoverage, gameId);
        final int idx = bestLandIndex;
        send(() -> gameActions.handlePlayCard(
                PlayCardRequest.forCard(idx).build()));
        // Identity check: hand size alone is unreliable because landfall/ETB triggers
        // can add cards to hand (e.g. "draw a card" effects), masking a successful play.
        if (hand.contains(landCard)) {
            log.warn("AI: Land play failed silently in game {}", gameId);
            return false;
        }
        return true;
    }

    /**
     * Counts how many colored mana requirements across all spells in hand
     * this land card helps satisfy beyond what the current pool provides.
     */
    private int computeColorCoverage(GameData gameData, Card landCard, ManaPool currentPool, List<Card> spells) {
        Set<ManaColor> producedColors = manaManager.getProducedColors(landCard);
        int coverage = 0;
        for (Card spell : spells) {
            ManaCost cost = gameData.manaCostOf(spell);
            for (Map.Entry<ManaColor, Integer> entry : cost.getColoredCosts().entrySet()) {
                if (producedColors.contains(entry.getKey())) {
                    int needed = entry.getValue();
                    int have = currentPool.get(entry.getKey());
                    if (have < needed) {
                        coverage += (needed - have);
                    }
                }
            }
        }
        return coverage;
    }

    // ===== Priority / Main Phase =====

    @Override
    protected void handleGameState(GameData gameData) {
        if (!hasPriority(gameData)) {
            return;
        }

        DecisionContext decisionContext = new DecisionContext(gameData);

        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean isActivePlayer = aiPlayer.getId().equals(gameData.activePlayerId);

        if (isMainPhase && isActivePlayer && gameData.stack.isEmpty()) {
            if (tryPlayLand(gameData)) {
                return;
            }

            if (gameData.currentStep == TurnStep.PRECOMBAT_MAIN) {
                // Before normal spell casting, check if burn spells in hand can deal lethal
                if (tryBurnToFaceLethal(gameData, decisionContext)) {
                    return;
                }

                // Check if alpha strike + burn would be lethal. If so, only cast
                // combat-relevant spells (removal to clear blockers, lords, haste
                // creatures) and preserve remaining mana for post-combat burn.
                if (isAlphaStrikePlusBurnLethalPrecombat(gameData)) {
                    log.info("AI (Hard): Alpha strike + burn plan detected precombat — " +
                            "only casting combat-relevant spells in game {}", gameId);
                    if (tryCastPrecombatPrioritySpell(gameData, decisionContext)) {
                        return;
                    }
                    if (tryCastCombatRelevantSpellPrecombat(gameData, decisionContext)) {
                        return;
                    }
                    // Skip non-combat spells — proceed to combat to execute the plan
                } else {
                    // Explicit precombat heuristics: removal to clear blockers for lethal,
                    // lords to pump attackers, haste creatures that can join the attack
                    if (tryCastPrecombatPrioritySpell(gameData, decisionContext)) {
                        return;
                    }

                    // Broader combat-relevant spells: removal for damage gain (not just lethal),
                    // lords/anthems that meaningfully pump, any haste creature.
                    // Non-combat spells (card draw, non-haste creatures, enchantments) are
                    // deferred to postcombat main where they don't delay the attack.
                    if (tryCastCombatRelevantSpellPrecombat(gameData, decisionContext)) {
                        return;
                    }

                    // If we have potential attackers, defer non-combat spells to postcombat
                    // so we don't waste time before combat. If we have no attackers, combat
                    // is irrelevant and we can cast everything now.
                    if (hasPotentialAttackers(gameData)) {
                        // Skip general sorcery casting — defer to postcombat
                    } else {
                        if (tryCastSpellWithInstantAwareness(gameData, decisionContext)) {
                            return;
                        }
                    }
                }
            } else {
                // Postcombat: cast all remaining spells
                if (tryCastSpellWithInstantAwareness(gameData, decisionContext)) {
                    return;
                }
            }
        }

        // Try casting instants with timing evaluation
        if (tryCastInstantWithTimingEvaluation(gameData, decisionContext)) {
            return;
        }

        // Try activated abilities on controlled permanents
        if (tryActivateAbility(gameData, decisionContext)) {
            return;
        }

        send(() -> gameActions.handlePassPriority(new PassPriorityRequest()));
    }

    // ===== Precombat vs Postcombat Timing =====

    /**
     * Combat relevance categories for sorcery-speed spells, used to decide
     * whether to cast a spell precombat or defer to postcombat.
     */
    private enum CombatRelevance {
        /** Removal that clears blockers or steals creatures */
        REMOVAL,
        /** Lord/anthem that pumps existing attackers */
        PUMP,
        /** Creature with haste that can attack immediately */
        HASTE_CREATURE,
        /** Not directly combat-relevant — better cast postcombat */
        NON_COMBAT
    }

    /**
     * Tries to cast a combat-relevant spell before combat using explicit heuristics
     * that complement MCTS. Checks three scenarios in order:
     * <ol>
     *   <li>Removal that clears a blocker for a lethal or near-lethal attack</li>
     *   <li>Lord/anthem creature that pumps existing attackers toward lethal</li>
     *   <li>Haste creature whose power pushes the attack to lethal or near-lethal</li>
     * </ol>
     */
    private boolean tryCastPrecombatPrioritySpell(GameData gameData, DecisionContext decisionContext) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null || hand.isEmpty()) return false;

        ManaPool virtualPool = decisionContext.virtualManaPool();
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        int opponentLife = gameData.getLife(opponentId);

        // Gather attackers: untapped, non-defender, combat-ready creatures
        List<Permanent> attackers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
            if (perm.isTapped()) continue;
            if (perm.isSummoningSick()
                    && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) continue;
            attackers.add(perm);
        }

        // Gather opponent's potential blockers: untapped creatures
        List<Permanent> blockers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (perm.isTapped()) continue;
            blockers.add(perm);
        }

        // Tally castable burn damage for near-lethal checks (attack + burn = lethal)
        int burnInHand = 0;
        for (Card card : hand) {
            if (gameData.baseManaCostOf(card) == null) continue;
            burnInHand += raceEvaluator.getBurnToFaceDamage(card);
        }

        // 1. Removal that clears a blocker for lethal / near-lethal attack
        if (!attackers.isEmpty() && !blockers.isEmpty()) {
            if (tryRemovalForLethal(gameData, hand, virtualPool, attackers, blockers,
                    opponentLife, burnInHand)) {
                return true;
            }
        }

        // 2. Lord/anthem that pumps existing attackers toward lethal
        if (!attackers.isEmpty()) {
            if (tryLordBeforeCombat(gameData, hand, virtualPool, attackers, blockers,
                    opponentLife, burnInHand)) {
                return true;
            }
        }

        // 3. Haste creature whose power pushes attack to lethal / near-lethal
        if (tryHasteCreatureBeforeCombat(gameData, hand, virtualPool, attackers, blockers,
                opponentLife, burnInHand)) {
            return true;
        }

        return false;
    }

    /**
     * Casts the best combat-relevant sorcery-speed spell in precombat main,
     * even when it does not enable lethal. This covers three categories:
     * <ul>
     *   <li><b>Removal</b> — clears a blocker if the damage gain is significant
     *       (�A 2 extra damage through)</li>
     *   <li><b>Pump</b> — lord/anthem creature that boosts existing attackers by
     *       �A 2 total power</li>
     *   <li><b>Haste creature</b> — any haste creature that can join the attack</li>
     * </ul>
     * Non-combat spells (card draw, non-haste creatures, enchantments) are skipped
     * so they can be cast in postcombat main instead.
     */
    private boolean tryCastCombatRelevantSpellPrecombat(GameData gameData, DecisionContext decisionContext) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null || hand.isEmpty()) return false;

        ManaPool virtualPool = decisionContext.virtualManaPool();
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());

        // Gather combat state
        List<Permanent> attackers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
            if (perm.isTapped()) continue;
            if (perm.isSummoningSick()
                    && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) continue;
            attackers.add(perm);
        }
        List<Permanent> blockers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (perm.isTapped()) continue;
            blockers.add(perm);
        }

        record PrecombatCandidate(int handIndex, double value, CombatRelevance relevance,
                                  UUID targetId) {}
        List<PrecombatCandidate> candidates = new ArrayList<>();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (isInstantSpeedCard(card) || card.hasType(CardType.LAND)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            CombatRelevance relevance = classifyCombatRelevance(gameData, card);
            if (relevance == CombatRelevance.NON_COMBAT) continue;

            switch (relevance) {
                case REMOVAL -> {
                    if (attackers.isEmpty() || blockers.isEmpty()) break;
                    int currentUnblockable = estimateUnblockableDamage(gameData, attackers, blockers);
                    UUID bestBlockerTarget = null;
                    int bestDamageGain = 0;
                    for (Permanent blocker : blockers) {
                        if (!canEffectRemoveCreature(gameData, card, blocker)) continue;
                        List<Permanent> remaining = new ArrayList<>(blockers);
                        remaining.removeIf(b -> b.getId().equals(blocker.getId()));
                        int newUnblockable = estimateUnblockableDamage(gameData, attackers, remaining);
                        int gain = newUnblockable - currentUnblockable;
                        if (gain > bestDamageGain) {
                            bestDamageGain = gain;
                            bestBlockerTarget = blocker.getId();
                        }
                    }
                    if (bestDamageGain >= 2 && bestBlockerTarget != null) {
                        double value = spellEvaluator.estimateSpellValue(
                                gameData, card, aiPlayer.getId());
                        candidates.add(new PrecombatCandidate(i, value + bestDamageGain,
                                relevance, bestBlockerTarget));
                    }
                }
                case PUMP -> {
                    if (attackers.isEmpty()) break;
                    int totalBoost = powerBoostToAttackers(gameData, card, attackers);
                    if (totalBoost >= 2) {
                        double value = spellEvaluator.estimateSpellValue(
                                gameData, card, aiPlayer.getId());
                        candidates.add(new PrecombatCandidate(i, value, relevance, null));
                    }
                }
                case HASTE_CREATURE -> {
                    if (card.getPower() != null && card.getPower() >= 1) {
                        double value = spellEvaluator.estimateSpellValue(
                                gameData, card, aiPlayer.getId());
                        candidates.add(new PrecombatCandidate(i, value, relevance, null));
                    }
                }
                default -> { /* NON_COMBAT already skipped above */ }
            }
        }

        if (candidates.isEmpty()) return false;

        // Respect instant-holding: compare "cast precombat spell + hold remaining instants"
        // vs "skip spell and hold all instants". Considers multiple instants, not just the best.
        List<HeldInstantCandidate> heldInstants = evaluateHeldInstants(gameData, hand, virtualPool);
        candidates.sort(Comparator.comparingDouble(PrecombatCandidate::value).reversed());
        PrecombatCandidate best = candidates.getFirst();

        if (!heldInstants.isEmpty()) {
            Card card = hand.get(best.handIndex);
            int costModifier = castingCostService.getCastCostModifier(
                    gameData, aiPlayer.getId(), card);
            int spellCost = Math.max(0, gameData.manaValueOf(card) + costModifier);
            int totalMana = virtualPool.getTotal();

            // Value of skipping the spell: greedily fit the most valuable instants
            double holdOnlyValue = 0;
            int holdOnlyCost = 0;
            for (HeldInstantCandidate instant : heldInstants) {
                if (holdOnlyCost + instant.effectiveCost() <= totalMana) {
                    holdOnlyCost += instant.effectiveCost();
                    holdOnlyValue += instant.heldValue();
                }
            }

            // Value of casting the spell: spell value + greedily fit instants in remaining mana
            int manaAfterSpell = totalMana - spellCost;
            double castPlusHoldValue = best.value;
            int castPlusHoldCost = 0;
            for (HeldInstantCandidate instant : heldInstants) {
                if (castPlusHoldCost + instant.effectiveCost() <= manaAfterSpell) {
                    castPlusHoldCost += instant.effectiveCost();
                    castPlusHoldValue += instant.heldValue();
                }
            }

            // Discount held instant value by 0.8 (uncertain whether they'll be needed)
            double adjustedHoldOnly = holdOnlyValue * 0.8;
            double adjustedCastPlusHold = best.value + (castPlusHoldValue - best.value) * 0.8;

            if (adjustedHoldOnly > adjustedCastPlusHold) {
                int instantsHeld = (int) heldInstants.stream()
                        .filter(i -> i.effectiveCost() <= totalMana).count();
                log.info("AI (Hard): Holding mana for {} instant(s) instead of precombat {} in game {}",
                        instantsHeld, card.getName(), gameId);
                return false;
            }
        }

        log.info("AI (Hard): Casting {} precombat (combat-relevant: {}, value={}) in game {}",
                hand.get(best.handIndex).getName(), best.relevance,
                String.format("%.1f", best.value), gameId);
        return tryCastSpecificSpell(gameData, best.handIndex, best.targetId);
    }

    /**
     * Checks if a sorcery-speed removal spell can clear a blocker and enable lethal
     * (or near-lethal within burn range) combat damage. If so, casts the removal
     * targeting that specific blocker.
     */
    private boolean tryRemovalForLethal(GameData gameData, List<Card> hand, ManaPool virtualPool,
                                         List<Permanent> attackers, List<Permanent> blockers,
                                         int opponentLife, int burnInHand) {
        int currentUnblockable = estimateUnblockableDamage(gameData, attackers, blockers);
        // Already lethal without removal — just attack, don't waste removal
        if (currentUnblockable >= opponentLife) return false;

        record RemovalCandidate(int handIndex, Permanent targetBlocker, int damageGain) {}
        List<RemovalCandidate> candidates = new ArrayList<>();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (isInstantSpeedCard(card) || card.hasType(CardType.LAND)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;
            if (classifyCombatRelevance(gameData, card) != CombatRelevance.REMOVAL) continue;

            for (Permanent blocker : blockers) {
                if (!canEffectRemoveCreature(gameData, card, blocker)) continue;

                List<Permanent> remainingBlockers = new ArrayList<>(blockers);
                remainingBlockers.removeIf(b -> b.getId().equals(blocker.getId()));
                int newUnblockable = estimateUnblockableDamage(gameData, attackers, remainingBlockers);
                int damageGain = newUnblockable - currentUnblockable;

                // Cast if removal enables lethal (board alone or board + burn)
                if (newUnblockable >= opponentLife
                        || newUnblockable + burnInHand >= opponentLife) {
                    candidates.add(new RemovalCandidate(i, blocker, damageGain));
                }
            }
        }

        if (candidates.isEmpty()) return false;

        RemovalCandidate best = candidates.stream()
                .max(Comparator.comparingInt(RemovalCandidate::damageGain))
                .orElse(null);
        if (best == null) return false;

        log.info("AI (Hard): Casting removal precombat to clear {} for lethal attack " +
                        "(damage gain={}) in game {}",
                best.targetBlocker.getCard().getName(), best.damageGain, gameId);

        return tryCastSpecificSpell(gameData, best.handIndex, best.targetBlocker.getId());
    }

    /**
     * Checks if casting a lord/anthem creature precombat would pump existing attackers
     * enough to enable lethal or near-lethal damage. If so, casts the lord.
     */
    private boolean tryLordBeforeCombat(GameData gameData, List<Card> hand, ManaPool virtualPool,
                                         List<Permanent> attackers, List<Permanent> blockers,
                                         int opponentLife, int burnInHand) {
        int currentUnblockable = estimateUnblockableDamage(gameData, attackers, blockers);

        record LordCandidate(int handIndex, int totalPowerBoost) {}
        List<LordCandidate> candidates = new ArrayList<>();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (!card.hasType(CardType.CREATURE)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            // Check for static power boost effects (lord/anthem)
            int totalBoost = powerBoostToAttackers(gameData, card, attackers);

            if (totalBoost <= 0) continue;

            // If the lord has haste, its own power also contributes to the attack
            int lordAttackPower = 0;
            if (card.getKeywords().contains(Keyword.HASTE)
                    && card.getPower() != null && card.getPower() > 0) {
                lordAttackPower = card.getPower();
            }

            int projectedDamage = currentUnblockable + totalBoost;
            if (projectedDamage >= opponentLife
                    || projectedDamage + burnInHand >= opponentLife) {
                candidates.add(new LordCandidate(i, totalBoost + lordAttackPower));
            } else if (totalBoost >= 3) {
                // Significant pump even if not lethal (e.g. +1/+1 to 3+ creatures)
                candidates.add(new LordCandidate(i, totalBoost + lordAttackPower));
            }
        }

        if (candidates.isEmpty()) return false;

        LordCandidate best = candidates.stream()
                .max(Comparator.comparingInt(LordCandidate::totalPowerBoost))
                .orElse(null);
        if (best == null) return false;

        log.info("AI (Hard): Casting lord precombat to pump attackers " +
                "(total boost={}) in game {}", best.totalPowerBoost, gameId);

        return tryCastSpecificSpell(gameData, best.handIndex, null);
    }

    /**
     * Checks if a haste creature in hand would push attack damage to lethal or
     * near-lethal (within burn range). If so, casts it precombat.
     */
    private boolean tryHasteCreatureBeforeCombat(GameData gameData, List<Card> hand,
                                                  ManaPool virtualPool,
                                                  List<Permanent> attackers,
                                                  List<Permanent> blockers,
                                                  int opponentLife, int burnInHand) {
        int currentUnblockable = estimateUnblockableDamage(gameData, attackers, blockers);

        record HasteCandidate(int handIndex, int power) {}
        List<HasteCandidate> candidates = new ArrayList<>();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (!card.hasType(CardType.CREATURE)) continue;
            if (!card.getKeywords().contains(Keyword.HASTE)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;
            if (card.getPower() == null || card.getPower() <= 0) continue;

            int power = card.getPower();
            // Haste creature's power adds to the attack (opponent may block it,
            // but it frees up another attacker — net effect �? +power to face)
            int projectedDamage = currentUnblockable + power;
            if (projectedDamage >= opponentLife
                    || projectedDamage + burnInHand >= opponentLife) {
                candidates.add(new HasteCandidate(i, power));
            }
        }

        if (candidates.isEmpty()) return false;

        HasteCandidate best = candidates.stream()
                .max(Comparator.comparingInt(HasteCandidate::power))
                .orElse(null);
        if (best == null) return false;

        log.info("AI (Hard): Casting haste creature precombat to attack " +
                "(power={}) in game {}", best.power, gameId);

        return tryCastSpecificSpell(gameData, best.handIndex, null);
    }

    /**
     * Result of the greedy block estimation: face damage that gets through plus the
     * attackers that end up with no blocker assigned in the model (evasive ones and
     * those the opponent runs out of blockers for).
     */
    private record UnblockableAttackEstimate(int damage, List<Permanent> unblockedAttackers) {}

    private int estimateUnblockableDamage(GameData gameData,
                                           List<Permanent> attackers,
                                           List<Permanent> blockers) {
        return estimateUnblockableAttack(gameData, attackers, blockers).damage();
    }

    /**
     * Estimates how much combat damage would get through to the opponent's face.
     * Separates attackers into "guaranteed damage" (truly unblockable due to evasion,
     * protection, fear/intimidate, landwalk, menace with too few legal blockers, etc.)
     * and "blockable". The greedy blocking simulation only runs on blockable attackers.
     */
    private UnblockableAttackEstimate estimateUnblockableAttack(GameData gameData,
                                                                List<Permanent> attackers,
                                                                List<Permanent> blockers) {
        if (attackers.isEmpty()) return new UnblockableAttackEstimate(0, List.of());
        if (blockers.isEmpty()) {
            int damage = attackers.stream()
                    .mapToInt(p -> Math.max(0, gameQueryService.getEffectivePower(gameData, p)))
                    .sum();
            return new UnblockableAttackEstimate(damage, new ArrayList<>(attackers));
        }

        // Get the full defender battlefield (needed for landwalk checks in canBlockAttacker)
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);

        // Separate attackers into guaranteed damage vs blockable
        int guaranteedDamage = 0;
        List<Permanent> unblockedAttackers = new ArrayList<>();
        List<Permanent> blockableAttackers = new ArrayList<>();

        for (Permanent attacker : attackers) {
            // Count how many blockers can legally block this attacker
            int legalBlockerCount = 0;
            for (Permanent blocker : blockers) {
                if (blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
                    legalBlockerCount++;
                }
            }

            boolean hasMenace = gameQueryService.hasKeyword(gameData, attacker, Keyword.MENACE);
            int requiredBlockers = hasMenace ? 2 : 1;

            if (legalBlockerCount < requiredBlockers) {
                // No legal blockers (or not enough for menace) — guaranteed damage
                guaranteedDamage += Math.max(0, gameQueryService.getEffectivePower(gameData, attacker));
                unblockedAttackers.add(attacker);
            } else {
                blockableAttackers.add(attacker);
            }
        }

        if (blockableAttackers.isEmpty()) {
            return new UnblockableAttackEstimate(guaranteedDamage, unblockedAttackers);
        }

        // Filter blockers to only those that can actually block at least one blockable attacker
        List<Permanent> relevantBlockers = new ArrayList<>();
        for (Permanent blocker : blockers) {
            for (Permanent attacker : blockableAttackers) {
                if (blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
                    relevantBlockers.add(blocker);
                    break;
                }
            }
        }

        // Greedy blocking simulation on blockable attackers only
        // Sort attackers by power descending — opponent blocks strongest first
        blockableAttackers.sort(Comparator.comparingInt(
                (Permanent p) -> gameQueryService.getEffectivePower(gameData, p)).reversed());

        // Sort blockers by toughness descending (assigned to strongest attackers)
        relevantBlockers.sort(Comparator.comparingInt(
                (Permanent p) -> gameQueryService.getEffectiveToughness(gameData, p)).reversed());

        int blockerCount = Math.min(relevantBlockers.size(), blockableAttackers.size());
        int unblockableDamage = guaranteedDamage;

        // Unblocked attackers deal full damage to face
        for (int i = blockerCount; i < blockableAttackers.size(); i++) {
            unblockableDamage += Math.max(0,
                    gameQueryService.getEffectivePower(gameData, blockableAttackers.get(i)));
            unblockedAttackers.add(blockableAttackers.get(i));
        }

        // Blocked attackers with trample deal excess damage through
        for (int i = 0; i < blockerCount; i++) {
            Permanent attacker = blockableAttackers.get(i);
            if (gameQueryService.hasKeyword(gameData, attacker, Keyword.TRAMPLE)) {
                int attackerPower = gameQueryService.getEffectivePower(gameData, attacker);
                int blockerToughness = gameQueryService.getEffectiveToughness(
                        gameData, relevantBlockers.get(i));
                int trampleDamage = attackerPower - blockerToughness;
                if (trampleDamage > 0) {
                    unblockableDamage += trampleDamage;
                }
            }
        }

        return new UnblockableAttackEstimate(unblockableDamage, unblockedAttackers);
    }

    /**
     * Returns true if the AI controls at least one creature that could attack
     * this turn (untapped, not defender, not summoning sick unless it has haste).
     * Used to decide whether to defer non-combat spells to postcombat.
     */
    private boolean hasPotentialAttackers(GameData gameData) {
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
            if (perm.isTapped()) continue;
            if (perm.isSummoningSick()
                    && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) continue;
            return true;
        }
        return false;
    }

    /**
     * The power a lord or anthem creature card in hand would add to {@code attackers}: each of its static boosts over
     * creatures you control, read for each attacker it reaches ({@link StaticBoostReading}), counting positive power
     * boosts only.
     */
    private int powerBoostToAttackers(GameData gameData, Card card, List<Permanent> attackers) {
        int totalBoost = 0;
        for (CardEffect effect : card.getStaticEffects()) {
            StaticBoostReading nominal = StaticBoostReading.of(amountEvaluationService, gameData, effect, null,
                    aiPlayer.getId());
            if (nominal == null || !GrantSubjectShapes.namesCreaturesYouControl(nominal.subject())) {
                continue;
            }
            for (Permanent attacker : attackers) {
                if (nominal.filter() != null && !predicateEvaluationService.matchesPermanentPredicate(
                        gameData, attacker, nominal.filter())) {
                    continue;
                }
                int power = StaticBoostReading.of(amountEvaluationService, gameData, effect, null,
                        aiPlayer.getId(), attacker).powerBoost();
                if (power > 0) {
                    totalBoost += power;
                }
            }
        }
        return totalBoost;
    }

    /**
     * Classifies a sorcery-speed spell's combat relevance to determine whether it
     * should be cast precombat (affects the attack) or can wait until postcombat.
     */
    private CombatRelevance classifyCombatRelevance(GameData gameData, Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (isSingleEffectRemoval(effect)) return CombatRelevance.REMOVAL;
        }
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (isSingleEffectRemoval(effect)) return CombatRelevance.REMOVAL;
        }

        if (card.hasType(CardType.CREATURE)) {
            if (card.getKeywords().contains(Keyword.HASTE)) return CombatRelevance.HASTE_CREATURE;

            for (CardEffect effect : card.getStaticEffects()) {
                StaticBoostReading boost = StaticBoostReading.of(amountEvaluationService, gameData, effect, null,
                        aiPlayer.getId());
                if (boost != null && boost.powerBoost() > 0
                        && GrantSubjectShapes.namesCreaturesYouControl(boost.subject())) {
                    return CombatRelevance.PUMP;
                }
            }
        }

        return CombatRelevance.NON_COMBAT;
    }

    private boolean isSingleEffectRemoval(CardEffect effect) {
        if (effect instanceof ChooseOneEffect coe) {
            for (ChooseOneEffect.ChooseOneOption option : coe.options()) {
                for (CardEffect modeEffect : option.effects()) {
                    if (isSingleEffectRemoval(modeEffect)) return true;
                }
            }
            return false;
        }
        return (AiUtils.unconditional(effect) instanceof RemovalEffect removal && removal.removalKind() != null)
                || (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures())
                || (effect instanceof ControlStealingEffect steal
                        && (Duration.PERMANENT.equals(steal.controlDuration())
                                || Duration.UNTIL_END_OF_TURN.equals(steal.controlDuration())));
    }

    /**
     * Checks whether a removal spell's effects can remove a specific creature.
     * Accounts for hexproof, shroud, protection, targeting restrictions,
     * indestructible, and damage vs toughness.
     */
    private boolean canEffectRemoveCreature(GameData gameData, Card spell, Permanent creature) {
        if (gameQueryService.hasKeyword(gameData, creature, Keyword.HEXPROOF)) return false;
        if (gameQueryService.hasKeyword(gameData, creature, Keyword.SHROUD)) return false;
        if (gameQueryService.hasProtectionFromSource(gameData, creature, spell)) return false;
        if (gameData.colorsOf(spell).stream().anyMatch(color -> gameQueryService.cantBeTargetedBySpellColor(gameData, creature, color))) return false;
        if (gameQueryService.cantBeTargetedByNonColorSources(gameData, creature, spell, aiPlayer.getId())) return false;
        if (gameData.colorsOf(spell).stream().anyMatch(color -> gameQueryService.hasHexproofFromColor(gameData, creature, color))) return false;

        for (CardEffect effect : spell.getCastingCostsAndSpellEffects()) {
            if (canSingleEffectRemoveCreature(gameData, spell, effect, creature)) return true;
        }
        for (CardEffect effect : spell.getOwnEntryEffects()) {
            if (canSingleEffectRemoveCreature(gameData, spell, effect, creature)) return true;
        }
        return false;
    }

    private boolean canSingleEffectRemoveCreature(GameData gameData, Card spell, CardEffect effect,
                                                   Permanent creature) {
        if (effect instanceof ChooseOneEffect coe) {
            for (ChooseOneEffect.ChooseOneOption option : coe.options()) {
                for (CardEffect modeEffect : option.effects()) {
                    if (canSingleEffectRemoveCreature(gameData, spell, modeEffect, creature)) return true;
                }
            }
            return false;
        }
        if (AiUtils.unconditional(effect) instanceof RemovalEffect removal && removal.removalKind() != null) {
            if (removal.removalKind() == RemovalKind.DESTROY) {
                return !gameQueryService.hasKeyword(gameData, creature, Keyword.INDESTRUCTIBLE);
            }
            return true; // EXILE / BOUNCE always removes the creature from the battlefield
        }
        if (effect instanceof ControlStealingEffect steal
                && (Duration.PERMANENT.equals(steal.controlDuration())
                        || Duration.UNTIL_END_OF_TURN.equals(steal.controlDuration()))) return true;
        if (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures()) {
            int damage = spellEvaluator.estimateDamageAmount(gameData, spell, dmg.damageAmount(), aiPlayer.getId());
            int toughness = gameQueryService.getEffectiveToughness(gameData, creature);
            return damage >= toughness - creature.getMarkedDamage();
        }
        return false;
    }

    /**
     * Encapsulates all pre-cast preparation for a spell: modal handling, targeting,
     * costs, X-value calculation. Built by {@link #buildSpellCastingPlan}.
     */
    private record SpellCastingPlan(
            int handIndex,
            UUID handOwnerId,
            Card card,
            UUID targetId,
            List<UUID> multiTargetIds,
            Integer xValue,
            Map<UUID, Integer> damageAssignments,
            UUID sacrificePermanentId,
            List<Integer> exileGraveyardCardIndices,
            BeholdSelection beholdSelection,
            int targetingTax
    ) {}

    /**
     * Builds a SpellCastingPlan for the given card, handling modal spells, damage
     * distribution, targeting, sacrifice costs, graveyard exile, and X-value calculation.
     *
     * @param gameData         the current game state
     * @param handIndex        index of the card in the AI's hand
     * @param initialTargetId  pre-selected target (e.g. from MCTS or forced targeting), may be null
     * @param checkSpellTarget if true, checks EffectResolution.needsSpellTarget for counterspells
     * @return the plan, or null if any required step fails
     */
    private SpellCastingPlan buildSpellCastingPlan(GameData gameData, int handIndex,
                                                    UUID initialTargetId, boolean checkSpellTarget) {
        return buildSpellCastingPlan(gameData, null, handIndex, initialTargetId, checkSpellTarget);
    }

    /**
     * Like {@link #buildSpellCastingPlan(GameData, int, UUID, boolean)}, for the card at {@code handIndex} of
     * {@code handOwnerId}'s hand — another player's hand the AI may cast from (Sen Triplets) — or of the AI's own
     * hand when {@code handOwnerId} is null.
     */
    private SpellCastingPlan buildSpellCastingPlan(GameData gameData, UUID handOwnerId, int handIndex,
                                                    UUID initialTargetId, boolean checkSpellTarget) {
        List<Card> hand = gameData.playerHands.get(handOwnerId != null ? handOwnerId : aiPlayer.getId());
        if (hand == null || handIndex < 0 || handIndex >= hand.size()) return null;
        Card card = hand.get(handIndex);
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

        // 1. Modal spells
        ModalCastPlan modalPlan = prepareModalSpellCast(gameData, card);
        if (modalPlan == null && findChooseOneEffect(card) != null) {
            return null;
        }

        // 2. Damage distribution
        Map<UUID, Integer> damageAssignments = modalPlan != null ? modalPlan.damageAssignments() : null;
        if (modalPlan == null && EffectResolution.needsDamageDistribution(card)) {
            damageAssignments = targetSelector.buildDamageAssignments(gameData, card, aiPlayer.getId());
            if (damageAssignments == null) return null;
        }

        // 3. Targeting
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

        // 4. Targeting tax
        int targetingTax = computeTargetingTax(gameData, card, targetId, multiTargetIds);
        if (targetingTax > 0 && !castingCostService.hasTargetBasedCostIncrease(card)
                && !canAffordSpell(gameData, card, virtualPool, targetingTax)) {
            return null;
        }

        // 5. Sacrifice cost
        UUID sacrificePermanentId = selectSacrificeTarget(gameData, card);

        // 6. Graveyard exile cost
        List<Integer> exileGraveyardCardIndices = null;
        ExileCardsFromGraveyardCost exileXCost = findExileXGraveyardCost(card);
        if (exileXCost != null) {
            exileGraveyardCardIndices = selectExileXGraveyardIndices(gameData, exileXCost);
        } else if (findExileNGraveyardCost(card) != null) {
            exileGraveyardCardIndices = selectNGraveyardIndicesToExile(
                    gameData, findExileNGraveyardCost(card));
        }

        BeholdSelection beholdSelection = selectBeholdCost(gameData, card);
        if (beholdSelection == null) {
            return null;
        }

        // 7. X value
        ManaCost castCost = gameData.manaCostOf(card);
        Integer xValue = modalPlan != null ? modalPlan.modeIndex() : null;
        int costModifier = castingCostService.getCastCostModifier(
                gameData, aiPlayer.getId(), card) + targetingTax;
        if (castCost.hasX() && xValue == null) {
            if (hasPermanentManaValueEqualsXTarget(card) || hasPermanentManaValueAtMostXTarget(card)) {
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
            targetingTax = computeTargetingTax(gameData, card, null, multiTargetIds);
        } else if (xValue != null && targetSelector.hasOnlyGroupedGraveyardTargets(card)) {
            multiTargetIds = targetSelector.chooseMultiTargets(
                    gameData, card, aiPlayer.getId(), xValue);
            if (multiTargetIds == null) {
                return null;
            }
        }

        if (exileXCost != null && castCost.hasX() && modalPlan == null) {
            exileGraveyardCardIndices = selectExileXGraveyardIndices(gameData, exileXCost, xValue);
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

        if (!canAffordSelectedSpellTarget(
                gameData, card, virtualPool, targetId, multiTargetIds, targetingTax, xValue)) {
            return null;
        }

        return new SpellCastingPlan(handIndex, handOwnerId, card, targetId, multiTargetIds, xValue,
                damageAssignments, sacrificePermanentId, exileGraveyardCardIndices,
                beholdSelection, targetingTax);
    }

    /**
     * Executes a prepared spell casting plan: taps mana, sends the PlayCardRequest,
     * and verifies the cast succeeded.
     *
     * @return true if the spell was cast or a mana ability triggered a pending choice
     */
    private boolean executeSpellCast(GameData gameData, SpellCastingPlan plan, String logLabel) {
        List<Card> hand = gameData.playerHands.get(
                plan.handOwnerId != null ? plan.handOwnerId : aiPlayer.getId());
        int delveReduction = hasDelveCost(plan.card) && plan.exileGraveyardCardIndices != null
                ? plan.exileGraveyardCardIndices.size() : 0;
        CostReductionPlan costReductionPlan = selectCostReductionPlan(
                gameData, plan.card, plan.xValue, plan.targetingTax, delveReduction,
                manaManager.buildVirtualManaPool(gameData, aiPlayer.getId()));
        if (costReductionPlan == null) {
            return false;
        }
        Set<UUID> reservedPaymentPermanentIds = reservedSpellPaymentPermanentIds(
                plan.card, plan.targetId, plan.multiTargetIds, plan.damageAssignments,
                plan.sacrificePermanentId, plan.beholdSelection, costReductionPlan);
        if (!canPayManaForSpell(gameData, plan.card, plan.xValue, plan.targetingTax,
                delveReduction, costReductionPlan.reduction(), reservedPaymentPermanentIds)) {
            return false;
        }
        if (tapManaForSpell(gameData, plan.card, plan.xValue, plan.targetingTax, delveReduction,
                costReductionPlan.reduction(), reservedPaymentPermanentIds)) {
            return true;
        }
        List<UUID> convokeCreatureIds = selectConvokeCreatureIds(
                gameData, plan.card, plan.xValue, plan.targetingTax, delveReduction);
        if (convokeCreatureIds == null) {
            return false;
        }
        final int idx = plan.handIndex;
        final UUID fTargetId = plan.targetId;
        final Integer fXValue = plan.xValue;
        final Map<UUID, Integer> fDamage = plan.damageAssignments;
        final UUID fSacrifice = plan.sacrificePermanentId;
        final List<Integer> fExileIndices = plan.exileGraveyardCardIndices;
        final List<UUID> fMultiTargets = plan.multiTargetIds;
        // A spell cast from another player's hand isn't in the AI's own hand, so no own-hand index is excluded
        // from its discard costs.
        final int handCostIndex = plan.handOwnerId != null ? -1 : idx;
        final Integer fDiscardHandCardIndex = chooseDiscardCostIndex(
                gameData, plan.card, handCostIndex, fXValue, plan.targetingTax);
        final List<Integer> fDiscardHandCardIndices =
                chooseDiscardCostIndices(gameData, plan.card, handCostIndex, fXValue != null ? fXValue : 0);
        final List<UUID> fMultiSacrificeIds = selectMultiPermanentCostIds(gameData, plan.card);
        final List<UUID> fImposedSacrificeIds = selectImposedSacrificePermanentIds(
                gameData, plan.card, fSacrifice, fMultiSacrificeIds);
        if (fImposedSacrificeIds == null) {
            return false;
        }
        PlayCardRequest request = buildSpellPlayCardRequest(gameData, plan.card, idx, fXValue, fTargetId, fDamage,
                fMultiTargets, convokeCreatureIds, costReductionPlan.permanentIds(),
                fSacrifice, fExileIndices,
                fDiscardHandCardIndex, fDiscardHandCardIndices, fImposedSacrificeIds,
                fMultiSacrificeIds, plan.beholdSelection);
        PlayCardRequest finalRequest = plan.handOwnerId != null ? request.withHandOwner(plan.handOwnerId) : request;
        send(() -> gameActions.handlePlayCard(finalRequest));
        // Identity check: hand size alone is unreliable because ETB/cast triggers
        // can add cards back to hand (e.g. Explore), masking a successful cast.
        if (!spellCastStarted(gameData, hand, plan.card)) {
            ManaPool actualPool = gameData.playerManaPools.get(aiPlayer.getId());
            log.warn("{}: PlayCard failed silently in game {}. Card='{}' index={} step={} isActive={} stackEmpty={} pool={} priorityPassed={}",
                    logLabel, gameId, plan.card.getName(), idx,
                    gameData.currentStep, aiPlayer.getId().equals(gameData.activePlayerId),
                    gameData.stack.isEmpty(), actualPool != null ? actualPool.toMap() : "null",
                    gameData.priorityPassedBy);
            return false;
        }
        return true;
    }

    /**
     * Casts a specific spell from hand. Used by precombat heuristics that have
     * already decided which spell to cast. Handles targeting, modal spells,
     * X costs, sacrifice costs, etc.
     *
     * @param forcedTargetId if non-null, overrides targetSelector choice
     */
    private boolean tryCastSpecificSpell(GameData gameData, int handIndex, UUID forcedTargetId) {
        SpellCastingPlan plan = buildSpellCastingPlan(gameData, handIndex, forcedTargetId, false);
        if (plan == null) return false;
        return executeSpellCast(gameData, plan, "AI (Hard)");
    }

    /**
     * Wraps sorcery-speed casting with "hold up mana" reasoning. Ranks <em>all</em>
     * castable instants and finds the optimal split between sorceries cast now and
     * instants held for later. For example, with 7 mana, a 3-cost sorcery, a 2-cost
     * instant, and a 3-cost counterspell, the AI can reason about casting the sorcery
     * while holding mana for one instant, or holding all 5 mana for both instants if
     * their combined value exceeds the sorcery.
     */
    private boolean tryCastSpellWithInstantAwareness(GameData gameData, DecisionContext decisionContext) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) return false;

        ManaPool virtualPool = decisionContext.virtualManaPool();

        // Compute total value of ALL castable sorcery-speed spells (no reservation)
        double totalSorceryValue = estimateTotalCastableValue(gameData, hand, virtualPool, 0);

        // Evaluate all held instant candidates ranked by value descending
        List<HeldInstantCandidate> heldInstants = evaluateHeldInstants(gameData, hand, virtualPool);

        if (heldInstants.isEmpty()) {
            return tryCastSpellMCTS(gameData);
        }

        // Find the optimal split between sorceries and held instants.
        // For each number of instants to hold (1..N), compute:
        //   combined = sorcery value (with reserved mana) + cumulative instant held value
        // The instant values are discounted by 0.8 to bias toward casting now (uncertain
        // whether instants will actually be needed).
        double bestCombinedValue = totalSorceryValue; // baseline: hold 0 instants
        int bestReservedMana = 0;
        int bestInstantsHeld = 0;

        int cumulativeCost = 0;
        double cumulativeInstantValue = 0;

        for (int i = 0; i < heldInstants.size(); i++) {
            HeldInstantCandidate instant = heldInstants.get(i);
            cumulativeCost += instant.effectiveCost();
            cumulativeInstantValue += instant.heldValue();

            if (cumulativeCost > virtualPool.getTotal()) break;

            double sorceryValueWithReserve = estimateTotalCastableValue(
                    gameData, hand, virtualPool, cumulativeCost);
            // Discount held instant value to reflect uncertainty of casting them
            double combinedValue = sorceryValueWithReserve + cumulativeInstantValue * 0.8;

            if (combinedValue > bestCombinedValue) {
                bestCombinedValue = combinedValue;
                bestReservedMana = cumulativeCost;
                bestInstantsHeld = i + 1;
            }
        }

        if (bestInstantsHeld == 0) {
            return tryCastSpellMCTS(gameData);
        }

        // Check if we can still cast some sorceries while holding instant mana
        double sorceryWithReserve = estimateTotalCastableValue(
                gameData, hand, virtualPool, bestReservedMana);
        if (sorceryWithReserve > 0) {
            log.info("AI (Hard): Casting sorceries while reserving {} mana for {} instant(s) "
                            + "(reserve_value={}, instant_held={}) in game {}",
                    bestReservedMana, bestInstantsHeld,
                    String.format("%.1f", sorceryWithReserve),
                    String.format("%.1f", bestCombinedValue - sorceryWithReserve), gameId);
            // The search does not model reserved mana, so use the evaluator that enforces
            // the chosen reservation when selecting the sorcery-speed spell.
            return tryCastSpell(gameData, bestReservedMana);
        }

        log.info("AI (Hard): Holding mana for {} instant(s) (held={}, totalSorcery={}) in game {}",
                bestInstantsHeld,
                String.format("%.1f", bestCombinedValue),
                String.format("%.1f", totalSorceryValue), gameId);
        return false;
    }

    /** A held instant candidate with its timing-adjusted held value and effective mana cost. */
    private record HeldInstantCandidate(Card card, double heldValue, int effectiveCost) {}

    /**
     * Evaluates all castable instants in hand and returns them ranked by held value
     * descending. Each candidate includes the timing-adjusted held value (with category
     * multiplier) and the effective mana cost after cost modifiers. Used by both the
     * main-phase and precombat instant-holding logic to reason about multiple instants.
     */
    private List<HeldInstantCandidate> evaluateHeldInstants(GameData gameData, List<Card> hand,
                                                            ManaPool virtualPool) {
        List<HeldInstantCandidate> candidates = new ArrayList<>();
        for (Card card : hand) {
            if (!isInstantSpeedCard(card)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            InstantCategory category = card.hasType(CardType.INSTANT)
                    ? InstantCategoryClassifier.classify(card)
                    : InstantCategoryClassifier.classifyFlashCreature(card);

            double baseValue;
            if (category == InstantCategory.COUNTERSPELL) {
                // Counterspells have no board value when nothing is on the stack,
                // but holding mana for them is valuable — estimate based on the
                // counterspell's own mana cost as a proxy for expected threat neutralization.
                baseValue = gameData.manaValueOf(card) * 4.0;
            } else {
                baseValue = spellEvaluator.estimateSpellValue(gameData, card, aiPlayer.getId());
            }
            if (baseValue <= 0) continue;

            double multiplier = switch (category) {
                case REMOVAL -> 1.3;       // Removal in combat is very strong
                case COMBAT_TRICK -> 1.5;  // Combat tricks create blowouts
                case CARD_ADVANTAGE -> 1.1; // Slightly better to hold for end step
                case BURN_TO_FACE -> 1.0;   // Same value whenever cast
                case COUNTERSPELL -> 1.2;  // Holding counterspell mana is strong
                case FLASH_CREATURE -> 1.2; // Holding for end-of-turn flash is valuable
                case OTHER -> 0.8;          // Slight discount for unknown timing
            };

            double heldValue = baseValue * multiplier;
            int modifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
            int effectiveCost = Math.max(0, gameData.manaValueOf(card) + modifier);
            candidates.add(new HeldInstantCandidate(card, heldValue, effectiveCost));
        }

        candidates.sort(Comparator.comparingDouble(HeldInstantCandidate::heldValue).reversed());
        return candidates;
    }

    /**
     * Estimates the total value of all sorcery-speed spells the AI could cast this turn.
     * Uses a greedy approach: sorts spells by value descending and "casts" the most
     * valuable first until the mana budget is exhausted. Optionally reserves mana for
     * other uses (e.g. holding up instant mana).
     *
     * @param reservedMana mana to reserve (subtracted from available total)
     * @return total estimated value of castable spells within the budget
     */
    private double estimateTotalCastableValue(GameData gameData, List<Card> hand,
                                              ManaPool virtualPool, int reservedMana) {
        record SpellCandidate(Card card, double value) {}
        List<SpellCandidate> candidates = new ArrayList<>();

        for (Card card : hand) {
            if (card.hasType(CardType.LAND) || isInstantSpeedCard(card)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;
            double value = spellEvaluator.estimateSpellValue(gameData, card, aiPlayer.getId());
            if (value > 0) {
                candidates.add(new SpellCandidate(card, value));
            }
        }

        if (candidates.isEmpty()) return 0;

        // Greedy: cast the most valuable spells first
        candidates.sort(Comparator.comparingDouble(SpellCandidate::value).reversed());

        int availableMana = virtualPool.getTotal() - reservedMana;
        double totalValue = 0;
        int manaSpent = 0;

        for (SpellCandidate candidate : candidates) {
            int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), candidate.card);
            int effectiveCost = Math.max(0, gameData.manaValueOf(candidate.card) + costModifier);
            if (manaSpent + effectiveCost <= availableMana) {
                totalValue += candidate.value;
                manaSpent += effectiveCost;
            }
        }

        return totalValue;
    }

    /**
     * Uses MCTS to decide which spell to cast (or whether to pass).
     * Falls back to evaluator-based logic for 0-1 castable options.
     */
    private boolean tryCastSpellMCTS(GameData gameData) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) return false;

        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

        // Count castable spells (excludes instant-speed cards — those use timing evaluation)
        int castableCount = 0;
        for (Card card : hand) {
            if (card.hasType(CardType.LAND) || isInstantSpeedCard(card)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;
            // For X spells whose permanent target has a mana-value constraint (e.g. Entrancing
            // Melody or Dominate), verify valid targets exist for the affordable maxX. Without this check,
            // MCTS would wastefully simulate the spell when no targets can be hit.
            if ((hasPermanentManaValueEqualsXTarget(card) || hasPermanentManaValueAtMostXTarget(card))
                    && gameData.manaCostOf(card).hasX()) {
                int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
                int maxX = manaManager.calculateMaxAffordableX(gameData, aiPlayer.getId(), card, virtualPool, costModifier);
                maxX = manaManager.clampByXValueCap(gameData, aiPlayer.getId(), card, maxX);
                if (maxX <= 0 || targetSelector.findValidPermanentTargetsForManaValueX(
                        gameData, card, aiPlayer.getId(), maxX).isEmpty()) {
                    continue;
                }
            }
            castableCount++;
        }
        castableCount += castableSpellCountFromOpponentHand(gameData);

        if (castableCount == 0) {
            return false;
        }

        // In postcombat main with only 1 option, use evaluator (no sequencing benefit).
        // In precombat main, always use MCTS even with 1 option: the rollout spans through
        // combat, so it can evaluate "cast removal now to clear a blocker before attacking"
        // vs "pass to combat and cast postcombat".
        boolean isPrecombat = gameData.currentStep == TurnStep.PRECOMBAT_MAIN;
        if (castableCount == 1 && !isPrecombat) {
            return tryCastSpell(gameData);
        }

        // Use MCTS to decide
        try {
            List<SimulationAction> spellRootActions = gameSimulator.getLegalActions(
                            gameData, aiPlayer.getId()).stream()
                    .filter(action -> action instanceof SimulationAction.BeginCast
                            || action instanceof SimulationAction.PassPriority)
                    .toList();
            SimulationAction bestAction = mctsEngine.search(
                    gameData, aiPlayer.getId(), MCTS_BUDGET, spellRootActions);

            if (bestAction instanceof SimulationAction.BeginCast cast) {
                if (cast.commandCardId() != null) return tryCastCommander(gameData);
                SpellCastingPlan plan = buildSpellCastingPlan(gameData, cast.handOwnerId(), cast.handIndex(),
                        chosenTarget(mctsEngine.lastBestLine()), false);
                if (plan == null) return false;
                log.info("AI (Hard/MCTS): Casting {}{} in game {}", plan.card().getName(),
                        plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "", gameId);
                return executeSpellCast(gameData, plan, "AI (Hard/MCTS)");
            }

            if (bestAction instanceof SimulationAction.PassPriority) {
                log.info("AI (Hard/MCTS): MCTS recommends passing in game {}", gameId);
                return false; // Let handleGameState send the pass
            }
        } catch (Exception e) {
            log.warn("AI (Hard): MCTS failed, falling back to evaluator logic in game {}", gameId, e);
            return tryCastSpell(gameData);
        }

        return false;
    }

    /**
     * The single target the search chose for the cast it picked: its answer to the cast's targets step, or
     * {@code null} when that line names none (an untargeted spell, several targets, or a step the search never
     * reached), leaving the target to the casting plan.
     */
    private static UUID chosenTarget(List<SimulationAction> line) {
        for (SimulationAction action : line) {
            if (action instanceof SimulationAction.AnswerCastStep answer
                    && answer.step() == com.github.laxika.magicalvibes.model.CastStep.TARGETS
                    && answer.answer() instanceof InteractionAnswer.PermanentChosen chosen) {
                return chosen.permanentId();
            }
        }
        return null;
    }

    /**
     * How many sorcery-speed spells the AI could cast from another player's hand while Sen Triplets lets it, so
     * MCTS still runs when only those spells are castable.
     */
    private int castableSpellCountFromOpponentHand(GameData gameData) {
        UUID ownerId = gameData.handPlayableBy(aiPlayer.getId());
        if (!gameData.canPlayFromHandOf(aiPlayer.getId(), ownerId)) return 0;
        List<Card> ownerHand = gameData.playerHands.getOrDefault(ownerId, List.of());
        int count = 0;
        for (int index : actionAvailabilityService.getPotentialPlayableIndicesFromHandOf(
                gameData, aiPlayer.getId(), ownerId)) {
            if (index >= ownerHand.size()) continue;
            Card card = ownerHand.get(index);
            if (card.hasType(CardType.LAND) || isInstantSpeedCard(card) || gameData.baseManaCostOf(card) == null) continue;
            count++;
        }
        return count;
    }

    // ===== Spell Casting (evaluator-based fallback) =====

    boolean tryCastSpell(GameData gameData) {
        return tryCastSpell(gameData, 0);
    }

    /**
     * Evaluator-based spell casting. When {@code reservedMana} &gt; 0, only considers
     * spells that leave that much mana free (e.g. holding up instants).
     */
    boolean tryCastSpell(GameData gameData, int reservedMana) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) {
            return false;
        }

        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

        record CastCandidate(int index, double value, int effectiveCost) {}
        List<CastCandidate> candidates = new ArrayList<>();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (card.hasType(CardType.LAND)) continue;
            if (isInstantSpeedCard(card)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            double value = spellEvaluator.estimateSpellValue(gameData, card, aiPlayer.getId());
            if (value > 0) {
                // Slight priority for card-draw ETB: cast before other spells
                // to draw cards (and gain information) for subsequent decisions
                if (hasCardDrawEtb(card)) {
                    value += 0.5;
                }
                int costMod = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
                int effectiveCost = Math.max(0, gameData.manaValueOf(card) + costMod);
                ManaCost cost = gameData.manaCostOf(card);
                if (!cost.canPayWithConvoke(virtualPool, spellContext(gameData, virtualPool, card, 0), costMod,
                        List.of())) {
                    effectiveCost = Math.max(0,
                            effectiveCost - countUntappedConvokeCreatures(gameData, card));
                }
                candidates.add(new CastCandidate(i, value, effectiveCost));
            }
        }

        if (candidates.isEmpty()) {
            return false;
        }

        // "Curve out" logic: instead of always casting the single highest-value
        // spell, pick the spell that maximizes total sequence value — its own value
        // plus the greedy value of remaining castable spells within leftover mana.
        // E.g. with 4 mana: 3-drop(10) + 1-drop(5) = 15 beats 4-drop(12) alone.
        candidates.sort(Comparator.comparingDouble(CastCandidate::value).reversed());
        int totalMana = virtualPool.getTotal() - Math.max(0, reservedMana);

        CastCandidate best = null;
        double bestSequenceValue = 0;

        for (int c = 0; c < candidates.size(); c++) {
            CastCandidate first = candidates.get(c);
            if (first.effectiveCost() > totalMana) continue;

            int remainingMana = totalMana - first.effectiveCost();
            double sequenceValue = first.value();

            // Greedily pack remaining spells (already sorted by value desc)
            for (int r = 0; r < candidates.size(); r++) {
                if (r == c) continue;
                CastCandidate other = candidates.get(r);
                if (other.effectiveCost() <= remainingMana) {
                    sequenceValue += other.value();
                    remainingMana -= other.effectiveCost();
                }
            }

            if (best == null || sequenceValue > bestSequenceValue) {
                best = candidates.get(c);
                bestSequenceValue = sequenceValue;
            }
        }

        if (best == null) {
            return false;
        }

        SpellCastingPlan plan = buildSpellCastingPlan(gameData, best.index, null, false);
        if (plan == null) return false;
        log.info("AI (Hard): Casting {}{} (value={}) in game {}", plan.card().getName(),
                plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "",
                String.format("%.1f", best.value), gameId);
        return executeSpellCast(gameData, plan, "AI (Hard)");
    }

    /**
     * Returns true if the card can be cast at instant speed — either an actual Instant
     * or a card with flash (e.g. flash creatures).
     */
    private boolean isInstantSpeedCard(Card card) {
        return card.hasType(CardType.INSTANT) || card.getKeywords().contains(Keyword.FLASH);
    }

    // ===== Instant Casting with Timing Evaluation =====

    /**
     * Tries to cast the best instant-speed card (instants and flash creatures) using
     * category-based timing with value multipliers.
     * Only casts if the timing-adjusted value exceeds a minimum threshold.
     */
    private boolean tryCastInstantWithTimingEvaluation(GameData gameData, DecisionContext decisionContext) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) return false;

        ManaPool virtualPool = decisionContext.virtualManaPool();
        boolean isOpponentsTurn = !aiPlayer.getId().equals(gameData.activePlayerId);
        TurnStep step = gameData.currentStep;

        record TimedCandidate(int index, double adjustedValue) {}
        List<TimedCandidate> candidates = new ArrayList<>();

        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (!isInstantSpeedCard(card)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            InstantCategory category = card.hasType(CardType.INSTANT)
                    ? InstantCategoryClassifier.classify(card)
                    : InstantCategoryClassifier.classifyFlashCreature(card);
            if (!isGoodTimingForHard(category, step, isOpponentsTurn)) continue;

            // Counterspells need a valid target on the stack
            if (category == InstantCategory.COUNTERSPELL) {
                UUID spellTargetId = targetSelector.chooseSpellTarget(gameData, card, aiPlayer.getId());
                if (spellTargetId == null) continue;
                double baseValue = evaluateCounterspellValue(gameData, card, spellTargetId);
                if (baseValue <= 0) continue;
                double timingMultiplier = getTimingMultiplier(category, step);
                double adjustedValue = baseValue * timingMultiplier;
                if (adjustedValue >= 5.0) {
                    candidates.add(new TimedCandidate(i, adjustedValue));
                }
                continue;
            }

            // Combat tricks during combat get context-aware evaluation
            if (category == InstantCategory.COMBAT_TRICK
                    && (step == TurnStep.DECLARE_BLOCKERS || step == TurnStep.COMBAT_DAMAGE)) {
                double combatValue = evaluateCombatTrickInCombat(gameData, card, isOpponentsTurn);
                if (combatValue > 0) {
                    double timingMultiplier = getTimingMultiplier(category, step);
                    double adjustedValue = combatValue * timingMultiplier;
                    if (adjustedValue >= 5.0) {
                        candidates.add(new TimedCandidate(i, adjustedValue));
                    }
                    continue;
                }
                // Fall through to flat evaluation if no combat context
            }

            double baseValue = spellEvaluator.estimateSpellValue(gameData, card, aiPlayer.getId());
            if (baseValue <= 0) continue;

            double timingMultiplier = getTimingMultiplier(category, step);
            double adjustedValue = baseValue * timingMultiplier;

            // Only cast if the timing-adjusted value meets a minimum threshold
            if (adjustedValue >= 5.0) {
                candidates.add(new TimedCandidate(i, adjustedValue));
            }
        }

        if (candidates.isEmpty()) return false;

        candidates.sort(Comparator.comparingDouble(TimedCandidate::adjustedValue).reversed());
        TimedCandidate best = candidates.getFirst();
        return castInstantAtIndex(gameData, best.index, best.adjustedValue);
    }

    /**
     * Determines whether the current game state is a good time to cast an instant
     * of the given category. Same timing windows as Medium AI but with additional
     * flexibility (e.g. removal also good at end step as fallback).
     */
    private boolean isGoodTimingForHard(InstantCategory category, TurnStep step, boolean isOpponentsTurn) {
        return switch (category) {
            case REMOVAL -> isOpponentsTurn
                    && (step == TurnStep.BEGINNING_OF_COMBAT
                    || step == TurnStep.DECLARE_ATTACKERS
                    || step == TurnStep.DECLARE_BLOCKERS
                    || step == TurnStep.END_STEP);
            case BURN_TO_FACE -> isOpponentsTurn && step == TurnStep.END_STEP;
            case CARD_ADVANTAGE -> isOpponentsTurn && step == TurnStep.END_STEP;
            case COMBAT_TRICK -> step == TurnStep.DECLARE_BLOCKERS || step == TurnStep.COMBAT_DAMAGE;
            case COUNTERSPELL -> true; // Always ready — actual filtering is done by target selection
            case FLASH_CREATURE -> isOpponentsTurn && step == TurnStep.END_STEP; // Dodge sorcery-speed removal
            case OTHER -> step == TurnStep.PRECOMBAT_MAIN || step == TurnStep.POSTCOMBAT_MAIN
                    || (isOpponentsTurn && step == TurnStep.END_STEP);
        };
    }

    /**
     * Returns a timing multiplier that reflects how valuable it is to cast
     * an instant of the given category at the current step.
     */
    private double getTimingMultiplier(InstantCategory category, TurnStep step) {
        return switch (category) {
            case REMOVAL -> {
                if (step == TurnStep.DECLARE_BLOCKERS) yield 1.4; // Best: after blocks
                if (step == TurnStep.DECLARE_ATTACKERS) yield 1.3; // Good: kill attacker
                if (step == TurnStep.BEGINNING_OF_COMBAT) yield 1.2;
                yield 1.0; // End step fallback
            }
            case COMBAT_TRICK -> {
                if (step == TurnStep.DECLARE_BLOCKERS) yield 1.5; // Blowout potential
                yield 1.2;
            }
            case CARD_ADVANTAGE -> 1.1;
            case BURN_TO_FACE -> 1.0;
            case COUNTERSPELL -> 1.3; // Countering a spell is very high value
            case FLASH_CREATURE -> 1.3; // End-of-turn flash is a strong tempo play
            case OTHER -> 0.9;
        };
    }

    /**
     * Evaluates a combat trick by simulating the actual combat matchups with and without the
     * pump/debuff applied. Instead of the flat powerBoost * 2 + toughnessBoost formula, this
     * checks whether the trick flips a combat outcome — saving a creature that would die,
     * killing a creature that would survive, or pushing through lethal damage.
     *
     * Returns the best value delta across all potential target creatures, or -1 if no combat
     * is happening (caller should fall back to flat evaluation).
     */
    double evaluateCombatTrickInCombat(GameData gameData, Card card, boolean isOpponentsTurn) {
        CreatureBoostEffect boost = null;
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (CreatureBoostEffect.targetedBoost(effect) instanceof CreatureBoostEffect b) {
                boost = b;
                break;
            }
        }
        if (boost == null) return -1;

        AmountContext amountCtx = AmountContext.forEstimation(aiPlayer.getId());
        int powerBoost = amountEvaluationService.evaluate(gameData, boost.powerBoost(), amountCtx);
        int toughnessBoost = amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), amountCtx);

        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        List<Permanent> aiBf = gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of());
        List<Permanent> oppBf = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        // Determine attacker/defender based on whose turn it is
        List<Permanent> attackerBf = isOpponentsTurn ? oppBf : aiBf;
        List<Permanent> defenderBf = isOpponentsTurn ? aiBf : oppBf;
        UUID attackerId = isOpponentsTurn ? opponentId : aiPlayer.getId();
        UUID defenderId = isOpponentsTurn ? aiPlayer.getId() : opponentId;
        int defenderLife = gameData.getLife(defenderId);
        int defenderPoison = gameData.playerPoisonCounters.getOrDefault(defenderId, 0);

        // evaluateDefenderCombat scores from defender's perspective (higher = better for defender)
        // When AI defends: higher pumped score = better for AI → delta = pumped - normal
        // When AI attacks: lower pumped score = better for AI → delta = normal - pumped
        double aiSign = isOpponentsTurn ? 1.0 : -1.0;

        List<Integer> attackerIndices = new ArrayList<>();
        for (int i = 0; i < attackerBf.size(); i++) {
            if (attackerBf.get(i).isAttacking()) attackerIndices.add(i);
        }
        if (attackerIndices.isEmpty()) return -1;

        boolean isPump = powerBoost >= 0 && toughnessBoost >= 0;
        double bestDelta = 0;

        for (int atkIdx : attackerIndices) {
            CombatSimulator.CreatureInfo attackerInfo = combatSimulator.buildCreatureInfo(
                    gameData, attackerBf.get(atkIdx), atkIdx, attackerId, defenderId, defenderBf);

            List<CombatSimulator.CreatureInfo> blockerInfos = new ArrayList<>();
            for (int blkIdx = 0; blkIdx < defenderBf.size(); blkIdx++) {
                Permanent blocker = defenderBf.get(blkIdx);
                if (blocker.isBlocking() && blocker.getBlockingTargets().contains(atkIdx)) {
                    blockerInfos.add(combatSimulator.buildCreatureInfo(
                            gameData, blocker, blkIdx, defenderId, attackerId));
                }
            }

            // Baseline combat outcome for this matchup
            double normalScore = combatSimulator.evaluateDefenderCombat(
                    List.of(attackerInfo), mutableBlockAssignment(blockerInfos), defenderLife, defenderPoison);

            if (isPump) {
                // Pump our own creature in combat
                if (!isOpponentsTurn) {
                    // AI is attacking — pump our attacker
                    double pumpedScore = combatSimulator.evaluateDefenderCombat(
                            List.of(withBoost(attackerInfo, powerBoost, toughnessBoost)),
                            mutableBlockAssignment(blockerInfos), defenderLife, defenderPoison);
                    bestDelta = Math.max(bestDelta, aiSign * (pumpedScore - normalScore));
                } else {
                    // AI is defending — pump one of our blockers
                    for (int bi = 0; bi < blockerInfos.size(); bi++) {
                        List<CombatSimulator.CreatureInfo> pumpedBlockers = new ArrayList<>(blockerInfos);
                        pumpedBlockers.set(bi, withBoost(blockerInfos.get(bi), powerBoost, toughnessBoost));
                        double pumpedScore = combatSimulator.evaluateDefenderCombat(
                                List.of(attackerInfo), mutableBlockAssignment(pumpedBlockers),
                                defenderLife, defenderPoison);
                        bestDelta = Math.max(bestDelta, aiSign * (pumpedScore - normalScore));
                    }
                }
            } else {
                // Debuff opponent's creature in combat
                if (!isOpponentsTurn) {
                    // AI is attacking — debuff a blocker
                    for (int bi = 0; bi < blockerInfos.size(); bi++) {
                        List<CombatSimulator.CreatureInfo> debuffedBlockers = new ArrayList<>(blockerInfos);
                        debuffedBlockers.set(bi, withBoost(blockerInfos.get(bi), powerBoost, toughnessBoost));
                        double debuffedScore = combatSimulator.evaluateDefenderCombat(
                                List.of(attackerInfo), mutableBlockAssignment(debuffedBlockers),
                                defenderLife, defenderPoison);
                        bestDelta = Math.max(bestDelta, aiSign * (debuffedScore - normalScore));
                    }
                } else {
                    // AI is defending — debuff the attacker
                    double debuffedScore = combatSimulator.evaluateDefenderCombat(
                            List.of(withBoost(attackerInfo, powerBoost, toughnessBoost)),
                            mutableBlockAssignment(blockerInfos), defenderLife, defenderPoison);
                    bestDelta = Math.max(bestDelta, aiSign * (debuffedScore - normalScore));
                }
            }
        }

        return bestDelta > 0 ? bestDelta : -1;
    }

    /** Creates a CreatureInfo with modified power/toughness from a boost effect. */
    private CombatSimulator.CreatureInfo withBoost(CombatSimulator.CreatureInfo info,
                                                    int powerBoost, int toughnessBoost) {
        return new CombatSimulator.CreatureInfo(
                info.index(), info.id(), info.perm(),
                info.power() + powerBoost,
                info.toughness() + toughnessBoost,
                info.flying(), info.firstStrike(), info.doubleStrike(),
                info.trample(), info.lifelink(), info.indestructible(),
                info.menace(), info.fear(), info.intimidate(),
                info.reach(), info.defender(), info.cantBeBlocked(),
                info.isArtifact(), info.infect(), info.color(),
                info.creatureScore()
        );
    }

    /** Wraps a blocker list in a mutable assignment list for evaluateDefenderCombat. */
    private List<List<CombatSimulator.CreatureInfo>> mutableBlockAssignment(
            List<CombatSimulator.CreatureInfo> blockers) {
        List<List<CombatSimulator.CreatureInfo>> assignment = new ArrayList<>();
        assignment.add(new ArrayList<>(blockers));
        return assignment;
    }

    /**
     * Evaluates the value of countering a specific spell on the stack using effect-based
     * analysis. Instead of a flat mana-value score, runs SpellEvaluator from the opponent's
     * perspective so that board wipes threatening a full board, removal targeting our best
     * creature, and powerful ETB effects all score appropriately.
     *
     * Also applies a threat reservation threshold: when the AI has a strong board position,
     * it saves counterspells for high-impact spells rather than wasting them on mediocre threats.
     */
    private double evaluateCounterspellValue(GameData gameData, Card counterSpell, UUID spellTargetId) {
        return evaluateCounterspellValue(gameData, gameData.manaValueOf(counterSpell), spellTargetId);
    }

    /**
     * Overload for activated abilities that counter spells (e.g. Spiketail Hatchling).
     * Accepts the mana value of the counter source directly instead of extracting it from a Card.
     */
    private double evaluateCounterspellValue(GameData gameData, int counterManaValue, UUID spellTargetId) {
        for (StackEntry entry : gameData.stack) {
            if (entry.isIdentifiedBy(spellTargetId)) {
                Card targetCard = entry.getCard();
                int aiLife = gameData.playerLifeTotals.getOrDefault(aiPlayer.getId(), 20);

                // Evaluate from the opponent's perspective — how much does this spell help them?
                // Board wipes score huge when the AI has a big board, removal scores high when
                // the AI has a valuable creature, etc.
                UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
                double value = spellEvaluator.estimateSpellValue(gameData, targetCard, opponentId);

                // Fallback: if the spell evaluator can't assess the spell (unknown/unhandled
                // effects), use mana value as a baseline so we still counter expensive mysteries
                if (value <= 0 && gameData.manaValueOf(targetCard) > 0) {
                    value = gameData.manaValueOf(targetCard) * 3.0;
                }

                // Mana efficiency gate: don't counter cheap spells unless they have high impact.
                // A Doom Blade (MV=2) targeting our Serra Angel has high impact and should be
                // countered even though it costs less than Cancel. But a Llanowar Elves (MV=1)
                // is low-impact and not worth a 3-mana counter.
                if (aiLife > 5 && gameData.manaValueOf(targetCard) < counterManaValue && value < 15.0) {
                    return 0;
                }

                // Threat reservation: when the AI's board is strong, save counterspells for
                // high-impact spells. A 2/2 vanilla creature isn't worth countering when we
                // have a dominant board — but a board wipe absolutely is.
                if (aiLife > 5) {
                    List<Permanent> aiBattlefield = gameData.playerBattlefields
                            .getOrDefault(aiPlayer.getId(), List.of());
                    double aiBoardStrength = aiBattlefield.stream()
                            .filter(p -> gameQueryService.isCreature(gameData, p))
                            .mapToDouble(p -> boardEvaluator.creatureScore(
                                    gameData, p, aiPlayer.getId(), opponentId))
                            .sum();

                    // Stronger board = pickier about what to counter.
                    // At 30+ board strength, require value > 15; scales up with board strength.
                    if (aiBoardStrength > 30) {
                        double reservationThreshold = 15.0 + (aiBoardStrength - 30) * 0.3;
                        if (value < reservationThreshold) {
                            return 0;
                        }
                    }
                }

                return value;
            }
        }
        return 0;
    }

    /**
     * Casts the instant at the given hand index. Handles targeting, mana tapping,
     * sacrifice costs, graveyard exile, and X-value calculation.
     */
    private boolean castInstantAtIndex(GameData gameData, int cardIndex, double value) {
        SpellCastingPlan plan = buildSpellCastingPlan(gameData, cardIndex, null, true);
        if (plan == null) return false;
        log.info("AI (Hard): Casting {} at instant speed{} (value={}) in game {}", plan.card().getName(),
                plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "",
                String.format("%.1f", value), gameId);
        return executeSpellCast(gameData, plan, "AI (Hard)");
    }

    // ===== Activated Abilities =====

    /**
     * Tries to activate the best non-mana activated ability on any controlled permanent.
     * Checks timing restrictions, costs, targeting, and evaluates expected value.
     * Skips mana abilities (handled by AiManaManager) and variable loyalty cost abilities.
     * Supports planeswalker loyalty abilities (+N uptick, -N for value) with proper
     * sorcery-speed timing, once-per-turn limits, and loyalty counter management.
     * Uses timing awareness to only activate combat-oriented abilities during combat
     * and card-draw abilities at end of opponent's turn.
     */
    private boolean tryActivateAbility(GameData gameData, DecisionContext decisionContext) {
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of());
        if (battlefield.isEmpty()) return false;

        List<SimulationAction> abilityRootActions = gameSimulator.getLegalActions(
                        gameData, aiPlayer.getId()).stream()
                .filter(action -> action instanceof SimulationAction.PassPriority
                        || action instanceof SimulationAction.ActivateAbility activateAbility
                        && isMctsAbilityActionEligible(gameData, activateAbility))
                .toList();
        boolean hasMctsAbility = abilityRootActions.stream()
                .anyMatch(SimulationAction.ActivateAbility.class::isInstance);
        if (hasMctsAbility) {
            try {
                SimulationAction bestAction = mctsEngine.search(
                        gameData, aiPlayer.getId(), MCTS_BUDGET, abilityRootActions);
                if (bestAction instanceof SimulationAction.ActivateAbility activateAbility) {
                    if (executeMctsAbility(gameData, activateAbility)) {
                        return true;
                    }
                }
                if (bestAction instanceof SimulationAction.PassPriority) {
                    log.info("AI (Hard/MCTS): Passing ability choice to evaluator logic in game {}", gameId);
                }
            } catch (Exception e) {
                log.warn("AI (Hard): Ability MCTS failed, falling back to evaluator logic in game {}",
                        gameId, e);
            }
        }

        ManaPool virtualPool = decisionContext.virtualManaPool();

        record AbilityCandidate(int permanentIndex, int abilityIndex, ActivatedAbility ability,
                                Permanent permanent, double value, UUID targetId) {}

        List<AbilityCandidate> candidates = new ArrayList<>();

        for (int permIdx = 0; permIdx < battlefield.size(); permIdx++) {
            Permanent permanent = battlefield.get(permIdx);

            // Build the full ability list matching AbilityActivationService's logic
            List<ActivatedAbility> abilities = buildEffectiveAbilityList(gameData, permanent);

            for (int abilIdx = 0; abilIdx < abilities.size(); abilIdx++) {
                ActivatedAbility ability = abilities.get(abilIdx);

                // Skip mana abilities (already handled by AiManaManager)
                if (isManaAbility(ability)) continue;

                // Skip variable loyalty cost abilities (-X, too complex)
                if (ability.isVariableLoyaltyCost()) continue;

                // Assignment-backed abilities require a per-target amount map that this path
                // does not model. Treating them as ordinary single-target abilities produces an
                // incomplete activation announcement even when only one target is selected.
                if (EffectResolution.needsDamageDistribution(ability.getEffects())) continue;

                // Skip multi-target abilities (rare for activated abilities)
                if (ability.isMultiTarget()) continue;

                // Basic activation checks
                if (!canActivateAbility(gameData, permanent, ability, abilIdx, virtualPool)) continue;

                // Spell-targeting abilities (counterspell-type, e.g. Spiketail Hatchling):
                // use the same evaluation logic as hand counterspells
                if (ability.isNeedsSpellTarget()) {
                    UUID spellTargetId = targetSelector.chooseSpellTarget(
                            gameData, ability.getTargetFilter(), aiPlayer.getId());
                    if (spellTargetId == null) continue;
                    if (!canActivateAbility(
                            gameData, permanent, ability, abilIdx, virtualPool,
                            spellTargetId, null)) {
                        continue;
                    }

                    int abilityManaValue = ability.getManaCost() != null
                            ? new ManaCost(ability.getManaCost()).getManaValue() : 0;
                    double value = evaluateCounterspellValue(gameData, abilityManaValue, spellTargetId);
                    value -= spellEvaluator.evaluateAbilityCosts(
                            gameData, ability, permanent, aiPlayer.getId());
                    if (value <= 0) continue;

                    candidates.add(new AbilityCandidate(permIdx, abilIdx, ability,
                            permanent, value, spellTargetId));
                    continue;
                }

                // Find target before timing evaluation so pump abilities can verify that the
                // creature receiving the boost is actually participating in combat.
                // An opponent chooses the sole target of some abilities (Nova Pentacle), so the AI
                // announces none and the engine asks that opponent.
                UUID targetId = null;
                if (ability.isNeedsTarget() && !ability.isSoleTargetChosenByOpponent()) {
                    targetId = targetSelector.chooseAbilityTarget(
                            gameData, ability, aiPlayer.getId(), permanent);
                    if (targetId == null) continue;
                }
                if (!canActivateAbility(
                        gameData, permanent, ability, abilIdx, virtualPool, targetId, null)) {
                    continue;
                }

                // Timing-awareness: skip pump abilities outside useful combat/threat windows,
                // and draw abilities outside the opponent's end step. Loyalty abilities are
                // already gated to sorcery speed by canActivateAbility.
                if (ability.getLoyaltyCost() == null
                        && !isGoodTimingForAbility(gameData, ability, permanent, targetId)) continue;

                // Evaluate value (effects less costs, with the loyalty adjustments)
                double value = spellEvaluator.evaluateActivatedAbility(
                        gameData, ability, permanent, aiPlayer.getId());

                if (value <= 0) continue;

                candidates.add(new AbilityCandidate(permIdx, abilIdx, ability,
                        permanent, value, targetId));
            }
        }

        if (candidates.isEmpty()) return false;

        candidates.sort(Comparator.comparingDouble(AbilityCandidate::value).reversed());
        AbilityCandidate best = candidates.getFirst();

        // Tap mana for the ability cost; a {T}-ability's own source must not be tapped for mana
        int additionalGenericCost =
                gameActions.getActivatedAbilityAdditionalGenericCost(
                        gameData, best.permanent(), best.abilityIndex(), best.targetId(), null);
        if (best.ability().getManaCost() != null || additionalGenericCost > 0) {
            manaManager.tapSourcesForAbilityCost(
                    gameData, aiPlayer.getId(), best.ability().getManaCost(),
                    additionalGenericCost, manaTapAction(),
                    best.ability().isRequiresTap() ? best.permanent().getId() : null,
                    ManaPaidFor.ability(best.permanent(), best.ability()));
            if (gameData.interaction.isAwaitingInput()) {
                return true; // Mana ability triggered a pending choice
            }
        }

        // Re-verify with the engine against the ACTUAL pool: tapping can under-deliver
        // relative to the virtual-pool plan (e.g. the {T}-ability's own source was the
        // only untapped producer left), and a doomed request is rejected silently.
        if (!canActivateAbility(gameData, best.permanent(), best.ability(), best.abilityIndex(),
                gameData.playerManaPools.get(aiPlayer.getId()), best.targetId(), null)) {
            return false;
        }

        log.info("AI (Hard): Activating ability {} on {} (value={}) in game {}",
                best.abilityIndex(), best.permanent().getCard().getName(),
                String.format("%.1f", best.value()), gameId);

        final int permIdx = best.permanentIndex();
        final int abilIdx = best.abilityIndex();
        final UUID finalTargetId = best.targetId();
        send(() -> gameActions.handleActivateAbility(
                new ActivateAbilityRequest(permIdx, abilIdx, null, finalTargetId, null, null, null)));
        return true;
    }

    /**
     * Keeps MCTS ability choices within the same strategic timing policy as the deterministic
     * evaluator. The simulator owns rules legality; this gate prevents search from spending mana
     * on context-sensitive abilities such as idle pumps or pumps that cannot answer stack damage.
     */
    private boolean isMctsAbilityActionEligible(GameData gameData,
                                                SimulationAction.ActivateAbility action) {
        Permanent permanent = findPermanent(gameData, action.permanentId());
        if (permanent == null) {
            return false;
        }
        List<ActivatedAbility> abilities = buildEffectiveAbilityList(gameData, permanent);
        if (action.abilityIndex() < 0 || action.abilityIndex() >= abilities.size()) {
            return false;
        }
        ActivatedAbility ability = abilities.get(action.abilityIndex());
        return ability.getLoyaltyCost() != null
                || isGoodTimingForAbility(gameData, ability, permanent, action.targetId());
    }

    /**
     * Executes the exact permanent, ability, and target selected by MCTS. Target selection is not
     * repeated here: changing it after search would evaluate one action and perform another.
     */
    private boolean executeMctsAbility(GameData gameData,
                                       SimulationAction.ActivateAbility action) {
        List<Permanent> battlefield = gameData.playerBattlefields
                .getOrDefault(aiPlayer.getId(), List.of());
        int permanentIndex = -1;
        for (int i = 0; i < battlefield.size(); i++) {
            if (battlefield.get(i).getId().equals(action.permanentId())) {
                permanentIndex = i;
                break;
            }
        }
        if (permanentIndex < 0) {
            return false;
        }

        Permanent permanent = battlefield.get(permanentIndex);
        List<ActivatedAbility> abilities = buildEffectiveAbilityList(gameData, permanent);
        if (action.abilityIndex() < 0 || action.abilityIndex() >= abilities.size()) {
            return false;
        }
        ActivatedAbility ability = abilities.get(action.abilityIndex());
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        if (!canActivateAbility(
                gameData, permanent, ability, action.abilityIndex(), virtualPool,
                action.targetId(), null)) {
            return false;
        }

        int additionalGenericCost =
                gameActions.getActivatedAbilityAdditionalGenericCost(
                        gameData, permanent, action.abilityIndex(), action.targetId(), null);
        if (ability.getManaCost() != null || additionalGenericCost > 0) {
            manaManager.tapSourcesForAbilityCost(
                    gameData, aiPlayer.getId(), ability.getManaCost(), additionalGenericCost,
                    manaTapAction(),
                    ability.isRequiresTap() ? permanent.getId() : null,
                    ManaPaidFor.ability(permanent, ability));
            if (gameData.interaction.isAwaitingInput()) {
                return true;
            }
        }

        if (!canActivateAbility(gameData, permanent, ability, action.abilityIndex(),
                gameData.playerManaPools.get(aiPlayer.getId()), action.targetId(), null)) {
            return false;
        }

        int selectedPermanentIndex = permanentIndex;
        log.info("AI (Hard/MCTS): Activating ability {} on {} targeting {} in game {}",
                action.abilityIndex(), permanent.getCard().getName(), action.targetId(), gameId);
        send(() -> gameActions.handleActivateAbility(
                new ActivateAbilityRequest(selectedPermanentIndex, action.abilityIndex(), null,
                        action.targetId(), null, null, null)));
        return true;
    }

    /**
     * Determines whether the current game state is a good time to activate an ability
     * based on its effects. Pump abilities are best during combat, card draw is best
     * at opponent's end step, and most other abilities are fine at any priority.
     */
    private boolean isGoodTimingForAbility(GameData gameData, ActivatedAbility ability,
                                           Permanent source, UUID targetId) {
        List<CardEffect> nonCostEffects = AiUtils.withDrawsDelayedFromOwnLibrary(ability.getEffects()).stream()
                .filter(e -> !(e instanceof CostEffect))
                .toList();

        boolean isSelfPump = nonCostEffects.stream().anyMatch(effect -> selfBoost(effect) != null);
        // A boost reading its source that names no target (a Crown's "enchanted creature and the creatures that share
        // a creature type with it") is timed like a targeted pump: with no target it has no boosted permanent here. A
        // mass boost ("creatures you control get +1/+0") is neither.
        boolean isTargetedPump = nonCostEffects.stream().anyMatch(effect -> CreatureBoostEffect.targetedBoost(effect) != null
                || effect instanceof BoostEffect boost && boost.amountsRead() == BoostEffect.AmountsRead.SOURCE
                        && !boost.isMassBoost());
        boolean isPump = isSelfPump || isTargetedPump;
        boolean isDraw = nonCostEffects.stream().anyMatch(AiUtils::drawsForController);
        boolean isRegen = nonCostEffects.stream().anyMatch(e -> e instanceof RegenerationEffect);

        TurnStep step = gameData.currentStep;
        boolean isOpponentsTurn = !aiPlayer.getId().equals(gameData.activePlayerId);

        // Pump abilities are useful only when the creature receiving the boost is actually
        // involved in combat, or when added toughness can answer a lethal effect on the stack.
        // Merely being in a combat step (or being targeted by destroy/exile/bounce) is not enough.
        if (isPump) {
            Permanent boostedPermanent = isSelfPump ? source : findPermanent(gameData, targetId);
            if (boostedPermanent == null) {
                return false;
            }
            boolean combatPumpWindow = step == TurnStep.DECLARE_BLOCKERS
                    || step == TurnStep.COMBAT_DAMAGE;
            if (combatPumpWindow
                    && (boostedPermanent.isAttacking() || boostedPermanent.isBlocking())) {
                return true;
            }
            return canPumpPreventLethalStackEffect(gameData, ability, boostedPermanent);
        }

        // Card draw abilities: opponent's end step (to keep mana open)
        if (isDraw && !isRegen) {
            return isOpponentsTurn && step == TurnStep.END_STEP;
        }

        // Regenerate: keep available — activate preemptively is fine at most times
        // but avoid main phase when we could be casting spells instead
        if (isRegen) {
            return step == TurnStep.DECLARE_BLOCKERS
                    || step == TurnStep.COMBAT_DAMAGE
                    || step == TurnStep.DECLARE_ATTACKERS;
        }

        // Sorcery-speed abilities are already gated by canMeetAbilityTimingRestriction
        // Everything else (damage, tap, tokens, etc.) can be used at any priority
        return true;
    }

    /**
     * Returns true when one more activation's toughness boost can contribute to saving the
     * boosted permanent from targeted damage or a targeted toughness reduction on the stack.
     * Pump effects already above the threat are included so repeatable pumps stop as soon as
     * the projected toughness is sufficient.
     */
    private boolean canPumpPreventLethalStackEffect(GameData gameData, ActivatedAbility ability,
                                                    Permanent boostedPermanent) {
        int toughnessPerActivation = ability.getEffects().stream()
                .mapToInt(effect -> toughnessBoost(gameData, effect, null))
                .sum();
        if (toughnessPerActivation <= 0 || gameData.stack.isEmpty()) {
            return false;
        }

        int currentRemainingToughness = gameQueryService.getEffectiveToughness(gameData, boostedPermanent)
                - boostedPermanent.getMarkedDamage();

        for (int threatIndex = 0; threatIndex < gameData.stack.size(); threatIndex++) {
            StackEntry threat = gameData.stack.get(threatIndex);
            if (!targetsPermanent(threat, boostedPermanent.getId())) {
                continue;
            }

            int projectedRemainingToughness = currentRemainingToughness
                    + pendingToughnessBoostAbove(gameData, boostedPermanent, threatIndex);
            for (CardEffect effect : stackEffects(threat)) {
                if (effect instanceof DamageDealingEffect damage && damage.canDamageCreatures()) {
                    int amount = amountEvaluationService.evaluate(gameData, damage.damageAmount(),
                            AmountContext.forStackEntry(threat, null));
                    if (amount >= projectedRemainingToughness) {
                        return true;
                    }
                } else if (CreatureBoostEffect.targetedBoost(effect) != null) {
                    int toughnessChange = toughnessBoost(gameData, effect, threat);
                    if (projectedRemainingToughness + toughnessChange <= 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Adds toughness changes from entries that will resolve before the indexed threat. */
    private int pendingToughnessBoostAbove(GameData gameData, Permanent permanent, int threatIndex) {
        int boost = 0;
        for (int i = threatIndex + 1; i < gameData.stack.size(); i++) {
            StackEntry pending = gameData.stack.get(i);
            boolean selfEffect = permanent.getId().equals(pending.getSourcePermanentId());
            boolean targetedEffect = targetsPermanent(pending, permanent.getId());
            if (!selfEffect && !targetedEffect) {
                continue;
            }
            for (CardEffect effect : stackEffects(pending)) {
                if ((selfEffect && selfBoost(effect) != null)
                        || (targetedEffect && CreatureBoostEffect.targetedBoost(effect) != null)) {
                    boost += toughnessBoost(gameData, effect, pending);
                }
            }
        }
        return boost;
    }

    private int toughnessBoost(GameData gameData, CardEffect effect, StackEntry entry) {
        BoostEffect selfBoost = selfBoost(effect);
        if (selfBoost != null) {
            AmountContext context = entry == null
                    ? AmountContext.forEstimation(aiPlayer.getId())
                    : AmountContext.forStackEntry(entry, null);
            return amountEvaluationService.evaluate(gameData, selfBoost.toughnessBoost(), context);
        }
        if (CreatureBoostEffect.targetedBoost(effect) instanceof CreatureBoostEffect boost) {
            AmountContext context = entry == null
                    ? AmountContext.forEstimation(aiPlayer.getId())
                    : AmountContext.forStackEntry(entry, null);
            return amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), context);
        }
        return 0;
    }

    /** Keeps the AI's one sanctioned concrete self-pump dispatch in a single place. */
    private BoostEffect selfBoost(CardEffect effect) {
        return effect instanceof BoostEffect boost && boost.subject() instanceof PermanentSubject.Source ? boost : null;
    }

    private List<CardEffect> stackEffects(StackEntry entry) {
        List<CardEffect> resolving = entry.getEffectsToResolve();
        if (resolving != null && !resolving.isEmpty()) {
            return resolving;
        }
        return entry.getCard() != null ? entry.getCard().getCastingCostsAndSpellEffects() : List.of();
    }

    private boolean targetsPermanent(StackEntry entry, UUID permanentId) {
        return permanentId.equals(entry.getTargetId())
                || (entry.getTargetIds() != null && entry.getTargetIds().contains(permanentId));
    }

    private Permanent findPermanent(GameData gameData, UUID permanentId) {
        if (permanentId == null) {
            return null;
        }
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getId().equals(permanentId))
                .findFirst()
                .orElse(null);
    }

    // ===== Combat =====

    @Override
    protected void handleAttackers(GameData gameData) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        List<Integer> availableIndices = getAttackableIndicesForDecision(gameData, actingPlayerId);
        if (availableIndices.isEmpty()) {
            sendAttackerDeclaration(new DeclareAttackersRequest(List.of(), null));
            return;
        }

        List<Integer> mustAttackIndices = getMustAttackIndicesForDecision(
                gameData, actingPlayerId, availableIndices);

        // "All-in" means every creature whose attack accomplishes something — a creature
        // with power <= 0 assigns no combat damage (CR 510.1a) and just dies to a free block.
        List<Integer> allInIndices = combatSimulator.filterZeroPowerAttackers(
                gameData, actingPlayerId, availableIndices, mustAttackIndices);

        // Alpha strike + burn lethal: if attacking with everything and then burning
        // the opponent's face with remaining mana would kill them, go all-in.
        if (isAlphaStrikePlusBurnLethal(gameData, allInIndices)) {
            List<Integer> attackerIndices = new ArrayList<>(allInIndices);
            attackerIndices = enforceMustAttackWithAtLeastOne(gameData, attackerIndices, availableIndices);
            attackerIndices = prepareAttackersForTax(gameData, attackerIndices);
            log.info("AI (Hard): Alpha strike + burn is lethal! Declaring {} attackers in game {}",
                    attackerIndices.size(), gameId);
            sendAttackerDeclaration(new DeclareAttackersRequest(attackerIndices, null));
            return;
        }

        // Attack + pump lethal: pumping an unblocked attacker with an instant from hand
        // finishes the opponent. The carrier may be a creature the zero-power filter
        // would otherwise hold back (e.g. a -1/2 plus Giant Growth against 2 life).
        List<Integer> pumpLethalAttackers = findPumpLethalAttackers(gameData, availableIndices, allInIndices);
        if (!pumpLethalAttackers.isEmpty()) {
            List<Integer> attackerIndices = enforceMustAttack(pumpLethalAttackers, mustAttackIndices);
            attackerIndices = enforceMustAttackWithAtLeastOne(gameData, attackerIndices, availableIndices);
            attackerIndices = prepareAttackersForTax(gameData, attackerIndices);
            log.info("AI (Hard): Attack + pump is lethal! Declaring {} attackers in game {}",
                    attackerIndices.size(), gameId);
            sendAttackerDeclaration(new DeclareAttackersRequest(attackerIndices, null));
            return;
        }

        // Evaluate race state to adjust aggression
        RaceEvaluator.RaceState raceState = evaluateRace(gameData);

        // If winning the race, attack aggressively — trading is fine because we'll kill the
        // opponent first, so skip MCTS overhead. But a creature that just dies to a superior
        // blocker for zero value isn't a trade, it's a giveaway: filter those out while keeping
        // every attacker that deals damage or trades.
        if (raceState.aiWinningRace() && !raceState.aiLosingRace()) {
            log.info("AI (Hard): Winning the race (AI clock={}, opp clock={}), attacking aggressively in game {}",
                    raceState.aiClock(), raceState.opponentClock(), gameId);
            List<Integer> attackerIndices = combatSimulator.filterFreeGiveawayAttackers(
                    gameData, actingPlayerId, allInIndices, mustAttackIndices);
            attackerIndices = enforceMustAttackWithAtLeastOne(gameData, attackerIndices, availableIndices);
            attackerIndices = prepareAttackersForTax(gameData, attackerIndices);
            log.info("AI (Hard): Declaring {} aggressive attackers in game {}", attackerIndices.size(), gameId);
            sendAttackerDeclaration(new DeclareAttackersRequest(attackerIndices, null));
            return;
        }

        // If 0-1 attackers, use CombatSimulator (no need for MCTS)
        if (availableIndices.size() <= 1) {
            handleAttackersWithSimulator(gameData, availableIndices, mustAttackIndices);
            return;
        }

        // Use MCTS for attacker selection
        try {
            SimulationAction bestAction = mctsEngine.search(gameData, actingPlayerId, MCTS_BUDGET);

            if (bestAction instanceof SimulationAction.DeclareAttackers da) {
                // Ensure must-attack creatures are included in the MCTS result
                List<Integer> attackerIndices = enforceMustAttack(da.attackerIndices(), mustAttackIndices);
                // Ensure at least one attacker when forced (e.g. Trove of Temptation)
                attackerIndices = enforceMustAttackWithAtLeastOne(gameData, attackerIndices, availableIndices);
                // Cap attackers to what we can afford given attack tax, and tap mana to pay
                attackerIndices = prepareAttackersForTax(gameData, attackerIndices);
                log.info("AI (Hard/MCTS): Declaring {} attackers in game {}", attackerIndices.size(), gameId);
                sendAttackerDeclaration(new DeclareAttackersRequest(attackerIndices, null));
                return;
            }
        } catch (Exception e) {
            log.warn("AI (Hard): MCTS attacker search failed, falling back to evaluator logic", e);
        }

        // Fall back to CombatSimulator
        handleAttackersWithSimulator(gameData, availableIndices, mustAttackIndices);
    }

    private void handleAttackersWithSimulator(GameData gameData, List<Integer> availableIndices,
                                              List<Integer> mustAttackIndices) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        // Estimate opponent's combat trick threat from their open mana and hand size
        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        OpponentThreatEstimator.ThreatEstimate threatEstimate = OpponentThreatEstimator.ThreatEstimate.NONE;
        if (opponentId != null) {
            int oppHandSize = gameData.playerHands.getOrDefault(opponentId, List.of()).size();
            ManaPool oppMana = manaManager.buildVirtualManaPool(gameData, opponentId);
            threatEstimate = OpponentThreatEstimator.estimate(oppHandSize, oppMana);
            if (threatEstimate.hasThreat()) {
                log.info("AI (Hard): Opponent threat estimate — prob={}, pump=+{}/+{} in game {}",
                        String.format("%.0f%%", threatEstimate.trickProbability() * 100),
                        threatEstimate.estimatedPumpBoost(), threatEstimate.estimatedPumpBoost(), gameId);
            }
        }

        List<Integer> attackerIndices = combatSimulator.findBestAttackers(
                gameData, actingPlayerId, availableIndices, mustAttackIndices, threatEstimate);

        // Ensure at least one attacker when forced (e.g. Trove of Temptation)
        attackerIndices = enforceMustAttackWithAtLeastOne(gameData, attackerIndices, availableIndices);

        // Cap attackers to what we can afford given attack tax, and tap mana to pay
        attackerIndices = prepareAttackersForTax(gameData, attackerIndices);

        log.info("AI (Hard): Declaring {} attackers in game {}", attackerIndices.size(), gameId);
        sendAttackerDeclaration(new DeclareAttackersRequest(attackerIndices, null));
    }

    @Override
    protected void handleBlockers(GameData gameData) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        List<Permanent> opponentBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        if (battlefield == null) {
            send(() -> gameActions.handleDeclareBlockers(
                    new DeclareBlockersRequest(List.of())));
            return;
        }

        List<Integer> attackerIndices = new ArrayList<>();
        for (int i = 0; i < opponentBattlefield.size(); i++) {
            Permanent perm = opponentBattlefield.get(i);
            if (perm.isAttacking()) {
                attackerIndices.add(i);
            }
        }

        List<Integer> blockerIndices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (blockLegalityService.canBlock(gameData, battlefield.get(i))) {
                blockerIndices.add(i);
            }
        }

        // Evaluate race state to inform blocking strategy
        RaceEvaluator.RaceState raceState = evaluateRace(gameData);

        if (raceState.aiWinningRace()) {
            // Winning the race: don't block small damage, preserve creatures for attacking.
            // Only block if incoming damage is lethal or if we get a favorable trade.
            int totalIncoming = 0;
            for (int idx : attackerIndices) {
                totalIncoming += gameQueryService.getEffectivePower(gameData, opponentBattlefield.get(idx));
            }
            int aiLife = gameData.getLife(actingPlayerId);

            if (totalIncoming < aiLife) {
                // Not lethal — skip blocking entirely to keep creatures alive for the race.
                // Exception: still do mandatory blocks (lure, must-block-if-able) via the simulator.
                log.info("AI (Hard): Winning race (AI clock={}, opp clock={}), skipping non-lethal block ({} dmg vs {} life) in game {}",
                        raceState.aiClock(), raceState.opponentClock(), totalIncoming, aiLife, gameId);
                // Still run exhaustive search to handle mandatory block constraints
                List<int[]> assignments = combatSimulator.findBestBlockersExhaustive(
                        gameData, actingPlayerId, attackerIndices, blockerIndices);
                // Filter to only mandatory blocks (lure/must-block-if-able)
                List<int[]> mandatoryOnly = filterToMandatoryBlocks(gameData, assignments, opponentBattlefield);
                List<BlockerAssignment> blockerAssignments = mandatoryOnly.stream()
                        .map(a -> new BlockerAssignment(a[0], a[1]))
                        .toList();
                log.info("AI (Hard): Declaring {} mandatory-only blockers in game {}", blockerAssignments.size(), gameId);
                sendBlockerDeclaration(new DeclareBlockersRequest(blockerAssignments));
                return;
            }
        }

        // Losing the race or neutral — MCTS can evaluate "chump block now and cast a creature
        // next turn" vs "take damage but keep the blocker for a bigger threat."
        if (raceState.aiLosingRace()) {
            log.info("AI (Hard): Losing race (AI clock={}, opp clock={}), blocking defensively in game {}",
                    raceState.aiClock(), raceState.opponentClock(), gameId);
        }

        // If 0-1 blockers, use CombatSimulator directly (no need for MCTS)
        if (blockerIndices.size() <= 1) {
            handleBlockersWithSimulator(gameData, attackerIndices, blockerIndices);
            return;
        }

        // Use MCTS for blocker selection — it can "see" post-combat implications
        // (e.g. keeping a creature alive to cast next turn vs chump blocking now)
        try {
            SimulationAction bestAction = mctsEngine.search(gameData, actingPlayerId, MCTS_BUDGET);

            if (bestAction instanceof SimulationAction.DeclareBlockers db) {
                List<BlockerAssignment> blockerAssignments = db.blockerAssignments().stream()
                        .map(a -> new BlockerAssignment(a[0], a[1]))
                        .toList();
                log.info("AI (Hard/MCTS): Declaring {} blockers in game {}", blockerAssignments.size(), gameId);
                sendBlockerDeclaration(new DeclareBlockersRequest(blockerAssignments));
                return;
            }
        } catch (Exception e) {
            log.warn("AI (Hard): MCTS blocker search failed, falling back to exhaustive search", e);
        }

        // Fall back to CombatSimulator exhaustive search
        handleBlockersWithSimulator(gameData, attackerIndices, blockerIndices);
    }

    private void handleBlockersWithSimulator(GameData gameData, List<Integer> attackerIndices,
                                              List<Integer> blockerIndices) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        // Estimate opponent's combat trick threat from their open mana and hand size,
        // then let the exhaustive search "play around" pump spells the same way it
        // already does for attacker selection.
        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        OpponentThreatEstimator.ThreatEstimate threatEstimate = OpponentThreatEstimator.ThreatEstimate.NONE;
        if (opponentId != null) {
            int oppHandSize = gameData.playerHands.getOrDefault(opponentId, List.of()).size();
            ManaPool oppMana = manaManager.buildVirtualManaPool(gameData, opponentId);
            threatEstimate = OpponentThreatEstimator.estimate(oppHandSize, oppMana);
            if (threatEstimate.hasThreat()) {
                log.info("AI (Hard): Block-time opponent threat — prob={}, pump=+{}/+{} in game {}",
                        String.format("%.0f%%", threatEstimate.trickProbability() * 100),
                        threatEstimate.estimatedPumpBoost(), threatEstimate.estimatedPumpBoost(), gameId);
            }
        }

        List<int[]> assignments = combatSimulator.findBestBlockersExhaustive(
                gameData, actingPlayerId, attackerIndices, blockerIndices, threatEstimate);

        List<BlockerAssignment> blockerAssignments = assignments.stream()
                .map(a -> new BlockerAssignment(a[0], a[1]))
                .toList();

        log.info("AI (Hard): Declaring {} blockers (exhaustive search) in game {}", blockerAssignments.size(), gameId);
        sendBlockerDeclaration(new DeclareBlockersRequest(blockerAssignments));
    }

    /**
     * Filters blocker assignments to only include mandatory blocks: lure-required
     * blockers (per {@link GameQueryService#isRequiredToBlockByLure}, which respects
     * optional blocker filters such as Talruum Piper's flying) or "must be blocked
     * if able" attackers. Used when winning the race to avoid unnecessary blocking.
     */
    private List<int[]> filterToMandatoryBlocks(GameData gameData, List<int[]> assignments,
                                                 List<Permanent> opponentBattlefield) {
        List<Permanent> aiBattlefield = gameData.playerBattlefields.get(
                activeDecisionPlayerId(gameData));
        List<int[]> mandatory = new ArrayList<>();
        for (int[] assignment : assignments) {
            int blockerIdx = assignment[0];
            int attackerIdx = assignment[1];
            Permanent blocker = aiBattlefield.get(blockerIdx);
            Permanent attacker = opponentBattlefield.get(attackerIdx);
            if (gameQueryService.isRequiredToBlockByLure(gameData, attacker, blocker)
                    || gameQueryService.obeysAMustBeBlockedRequirement(gameData, attacker, blocker)) {
                mandatory.add(assignment);
            }
        }
        return mandatory;
    }

    // ===== Card Choice (context-aware discard) =====

    @Override
    protected void handleCardChoice(GameData gameData) {
        if (!(gameData.interaction.activeInteraction() instanceof PendingInteraction.HandChoice cardChoice)) return;

        UUID choicePlayerId = cardChoice.playerId();
        List<Integer> validIndices = cardChoice.validIndices();

        if (!AiUtils.isRespondingFor(gameData, aiPlayer.getId(), choicePlayerId)) return;

        List<Card> hand = gameData.playerHands.get(choicePlayerId);
        if (hand == null || validIndices == null || validIndices.isEmpty()) return;

        // Use context-aware evaluation that considers board state, removal needs,
        // mana development, castability, and redundancy
        int bestIndex = validIndices.stream()
                .min(Comparator.comparingDouble(i ->
                        spellEvaluator.evaluateCardForDiscard(gameData, hand.get(i), hand, choicePlayerId)))
                .orElse(validIndices.iterator().next());

        log.info("AI (Hard): Discarding card at index {} ({}) in game {}",
                bestIndex, hand.get(bestIndex).getName(), gameId);
        send(() -> gameActions.answerInteraction(new InteractionAnswer.CardIndexChosen(bestIndex)));
    }

    // ===== Mulligan (scoring-based) =====

    @Override
    protected boolean shouldKeepHand(GameData gameData) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null || hand.isEmpty()) return true;

        int mulliganCount = gameData.mulliganCounts.getOrDefault(aiPlayer.getId(), 0);
        if (mulliganCount >= 3) return true;

        long landCount = hand.stream().filter(c -> c.hasType(CardType.LAND)).count();

        if (landCount == 0 && mulliganCount < 2) return false;
        if (landCount > 5) return false;

        // Count how many lands produce each color
        Map<ManaColor, Integer> colorSourceCounts = new EnumMap<>(ManaColor.class);
        for (Card card : hand) {
            if (card.hasType(CardType.LAND)) {
                for (ManaColor color : manaManager.getProducedColors(card)) {
                    colorSourceCounts.merge(color, 1, Integer::sum);
                }
            }
        }

        // Count how many spells need each color (for demand pressure analysis)
        Map<ManaColor, Integer> colorDemandCounts = new EnumMap<>(ManaColor.class);
        for (Card card : hand) {
            if (card.hasType(CardType.LAND)) continue;
            if (gameData.baseManaCostOf(card) == null || gameData.baseManaCostOf(card).isEmpty()) continue;
            ManaCost cost = gameData.manaCostOf(card);
            for (ManaColor color : cost.getColoredCosts().keySet()) {
                colorDemandCounts.merge(color, 1, Integer::sum);
            }
        }

        Set<Integer> castableManaValues = new HashSet<>();
        boolean hasCastableRemoval = false;

        double handScore = 0;
        for (Card card : hand) {
            if (card.hasType(CardType.LAND)) {
                handScore += 1.5;
                continue;
            }

            int mv = gameData.manaValueOf(card);
            double penalty = colorDepthPenalty(gameData, card, colorSourceCounts, colorDemandCounts);

            if (penalty >= 1.0) {
                // Spell requires a color our lands can't produce — nearly dead card
                handScore += 0.25;
            } else {
                castableManaValues.add(mv);
                if (!hasCastableRemoval && spellEvaluator.hasRemovalEffects(card)) {
                    hasCastableRemoval = true;
                }

                double baseScore;
                if (mv <= landCount + 1) {
                    baseScore = 3.0;
                } else if (mv <= landCount + 3) {
                    baseScore = 1.5;
                } else {
                    baseScore = 0.5;
                }
                handScore += baseScore * (1.0 - penalty);
            }
        }

        // Mana curve diversity: a hand with 2-drop, 3-drop, 4-drop plays out
        // much better than three 4-drops
        if (castableManaValues.size() >= 3) {
            handScore += 2.0;
        } else if (castableManaValues.size() == 2) {
            handScore += 1.0;
        }

        // Removal in the opening hand is very valuable — you almost always want
        // at least one answer to an opponent's early threat
        if (hasCastableRemoval) {
            handScore += 1.5;
        }

        double threshold = 12.0 - mulliganCount * 3.0;
        return handScore >= threshold;
    }

    /**
     * Returns a penalty factor (0.0–1.0) based on how well the hand's color
     * sources support this spell. A penalty of 1.0 means totally uncastable
     * (a required color is completely absent). Considers both per-pip
     * requirements ({U}{U} needs at least 2 blue sources) and hand-wide
     * demand pressure (many spells competing for scarce sources).
     */
    private double colorDepthPenalty(GameData gameData, Card spell, Map<ManaColor, Integer> colorSourceCounts,
                                      Map<ManaColor, Integer> colorDemandCounts) {
        if (gameData.baseManaCostOf(spell) == null || gameData.baseManaCostOf(spell).isEmpty()) return 0.0;
        ManaCost cost = gameData.manaCostOf(spell);
        Map<ManaColor, Integer> coloredCosts = cost.getColoredCosts();
        if (coloredCosts.isEmpty()) return 0.0;

        double worstPenalty = 0.0;
        for (Map.Entry<ManaColor, Integer> entry : coloredCosts.entrySet()) {
            ManaColor color = entry.getKey();
            int pipsNeeded = entry.getValue();
            int sources = colorSourceCounts.getOrDefault(color, 0);

            if (sources == 0) {
                return 1.0; // completely uncastable
            }

            // Per-pip deficit: e.g. {U}{U} with only 1 Island can't be cast
            if (sources < pipsNeeded) {
                worstPenalty = Math.max(worstPenalty, 0.5);
            }

            // Hand-wide demand pressure: many spells fighting for few sources
            int demand = colorDemandCounts.getOrDefault(color, 1);
            if (sources < demand) {
                double strain = 1.0 - (double) sources / demand;
                worstPenalty = Math.max(worstPenalty, strain * 0.3);
            }
        }

        return Math.min(worstPenalty, 0.8);
    }

    /**
     * Returns true if the card has a draw for its controller ({@link AiUtils#drawsForController}) in its
     * enter-the-battlefield effects (useful for prioritizing draw-first casting).
     */
    private boolean hasCardDrawEtb(Card card) {
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (AiUtils.drawsForController(effect)) {
                return true;
            }
        }
        return false;
    }

    // ===== Race Evaluation & Burn-to-Face Lethal =====

    /**
     * Checks if the AI can deal lethal damage to the opponent right now using only
     * burn spells in hand. If so, casts burn spells targeting the opponent's face
     * until they're dead. This is checked before combat — no point attacking if we
     * can just burn them out.
     */
    private boolean tryBurnToFaceLethal(GameData gameData, DecisionContext decisionContext) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null || hand.isEmpty()) return false;

        ManaPool virtualPool = decisionContext.virtualManaPool();

        // Collect castable burn spells that can target a player
        List<Card> castableBurn = new ArrayList<>();
        for (Card card : hand) {
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;
            if (raceEvaluator.getBurnToFaceDamage(card) > 0) {
                castableBurn.add(card);
            }
        }

        if (castableBurn.isEmpty()) return false;

        RaceEvaluator.RaceState raceState = raceEvaluator.evaluate(gameData, aiPlayer.getId(), castableBurn);
        if (!raceState.burnLethal()) return false;

        // We have lethal burn! Cast the most efficient burn spells (highest damage first)
        // until the opponent is dead.
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        int opponentLife = gameData.getLife(opponentId);

        castableBurn.sort(Comparator.comparingInt(raceEvaluator::getBurnToFaceDamage).reversed());

        int damageDealt = 0;
        for (Card burnCard : castableBurn) {
            if (damageDealt >= opponentLife) break;

            int cardIndex = hand.indexOf(burnCard);
            if (cardIndex < 0) continue;

            BeholdSelection beholdSelection = selectBeholdCost(gameData, burnCard);
            if (beholdSelection == null) {
                continue;
            }

            log.info("AI (Hard): Burn-to-face lethal! Casting {} for {} damage in game {}",
                    burnCard.getName(), raceEvaluator.getBurnToFaceDamage(burnCard), gameId);

            List<Integer> delveIndices = hasDelveCost(burnCard)
                    ? selectDelveGraveyardIndices(gameData, burnCard, null, 0) : List.of();
            if (delveIndices == null) {
                continue;
            }
            int delveReduction = delveIndices.size();
            CostReductionPlan costReductionPlan = selectCostReductionPlan(
                    gameData, burnCard, null, 0, delveReduction,
                    decisionContext.virtualManaPool());
            if (costReductionPlan == null) {
                continue;
            }
            UUID sacrificePermanentId = selectSacrificeTarget(gameData, burnCard);
            Set<UUID> reservedPaymentPermanentIds = reservedSpellPaymentPermanentIds(
                    burnCard, opponentId, null, null,
                    sacrificePermanentId, beholdSelection, costReductionPlan);
            if (!canPayManaForSpell(gameData, burnCard, null, 0, delveReduction,
                    costReductionPlan.reduction(), reservedPaymentPermanentIds)) {
                continue;
            }

            // Cast the burn spell targeting the opponent player
            if (tapManaForSpell(gameData, burnCard, null, 0, delveReduction,
                    costReductionPlan.reduction(), reservedPaymentPermanentIds)) {
                return true; // Mana ability triggered a pending choice
            }
            List<UUID> imposedSacrificeIds = selectImposedSacrificePermanentIds(
                    gameData, burnCard, null, List.of());
            if (imposedSacrificeIds == null) {
                continue;
            }
            final int idx = cardIndex;
            final UUID targetId = opponentId;
            send(() -> gameActions.handlePlayCard(
                    buildSpellPlayCardRequest(gameData, burnCard, idx, null, targetId, null, null, null,
                            costReductionPlan.permanentIds(), sacrificePermanentId, delveIndices, null, null,
                            imposedSacrificeIds, List.of(), beholdSelection)));
            // Identity check: hand size alone is unreliable because ETB/cast triggers
            // can add cards back to hand, masking a successful cast.
            if (hand.contains(burnCard)) {
                log.warn("AI (Hard): Burn-to-face lethal cast failed in game {}", gameId);
                return false;
            }

            damageDealt += raceEvaluator.getBurnToFaceDamage(burnCard);
            return true; // Cast one spell at a time; will re-enter handleGameState
        }

        return false;
    }

    /**
     * Returns the current race state for use by combat decisions.
     */
    private RaceEvaluator.RaceState evaluateRace(GameData gameData) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        boolean evaluatingOwnChoices = actingPlayerId.equals(aiPlayer.getId());
        List<Card> hand = evaluatingOwnChoices
                ? gameData.playerHands.getOrDefault(actingPlayerId, List.of())
                : List.of();
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, actingPlayerId);

        List<Card> castableBurn = new ArrayList<>();
        for (Card card : hand) {
            if (gameData.baseManaCostOf(card) == null) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;
            if (raceEvaluator.getBurnToFaceDamage(card) > 0) {
                castableBurn.add(card);
            }
        }

        return raceEvaluator.evaluate(gameData, actingPlayerId, castableBurn);
    }

    /**
     * Precombat main phase variant of the alpha strike + burn check. Gathers potential
     * attackers directly from the battlefield (untapped, non-defender, combat-ready
     * creatures) since {@code CombatAttackService.getAttackableCreatureIndices} is only
     * available during the declare attackers step.
     *
     * @return true if an alpha strike + burn plan appears lethal
     */
    private boolean isAlphaStrikePlusBurnLethalPrecombat(GameData gameData) {
        UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
        if (opponentId == null) return false;
        int opponentLife = gameData.getLife(opponentId);
        if (opponentLife <= 0) return false;

        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        if (hand.isEmpty()) return false;

        // Gather potential attackers from battlefield
        List<Permanent> attackers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
            if (perm.isTapped()) continue;
            if (perm.isSummoningSick()
                    && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) continue;
            attackers.add(perm);
        }
        if (attackers.isEmpty()) return false;

        // Gather opponent's potential blockers
        List<Permanent> blockers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (perm.isTapped()) continue;
            blockers.add(perm);
        }

        int combatDamage = estimateUnblockableDamage(gameData, attackers, blockers);
        if (combatDamage >= opponentLife) return false; // Pure combat lethal — handled elsewhere

        VirtualManaPool landOnlyPool = manaManager.buildLandOnlyVirtualManaPool(gameData, aiPlayer.getId());
        int burnDamage = computeAffordableBurnDamage(gameData, hand, landOnlyPool);

        return burnDamage > 0 && combatDamage + burnDamage >= opponentLife;
    }

    /**
     * Checks whether an alpha strike (attacking with all available creatures) combined
     * with burn spells in hand would deal lethal damage to the opponent. Accounts for
     * the opponent's blockers via {@link #estimateUnblockableDamage} and ensures the AI
     * can actually afford the burn spells from its land-based mana pool (creature mana
     * producers will be tapped from attacking).
     *
     * <p>This catches scenarios that the separate burn-lethal and race checks miss:
     * a board of 3/3 + 2/2 against a 5/5 blocker might only push 2 damage through,
     * but 2 damage + Lightning Bolt (3) = 5, which is lethal against an opponent at 5 life.
     *
     * @param availableAttackerIndices indices of creatures that can attack
     * @return true if alpha strike + burn is lethal
     */
    private boolean isAlphaStrikePlusBurnLethal(GameData gameData, List<Integer> availableAttackerIndices) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        if (!actingPlayerId.equals(aiPlayer.getId())) return false;
        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        if (opponentId == null) return false;
        int opponentLife = gameData.getLife(opponentId);
        if (opponentLife <= 0) return false;

        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(actingPlayerId, List.of());
        List<Card> hand = gameData.playerHands.getOrDefault(actingPlayerId, List.of());
        if (hand.isEmpty()) return false;

        // Build the list of attacker permanents from indices
        List<Permanent> attackers = new ArrayList<>();
        for (int idx : availableAttackerIndices) {
            if (idx < aiBattlefield.size()) {
                attackers.add(aiBattlefield.get(idx));
            }
        }
        if (attackers.isEmpty()) return false;

        // Gather opponent's potential blockers (untapped creatures)
        List<Permanent> blockers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (perm.isTapped()) continue;
            blockers.add(perm);
        }

        // Estimate combat damage that would get through to the opponent's face
        int combatDamage = estimateUnblockableDamage(gameData, attackers, blockers);

        // If combat alone is lethal, no need for burn — the "winning the race" check
        // or MCTS will handle it. This method is specifically for combat + burn combos.
        if (combatDamage >= opponentLife) return false;

        // Calculate affordable burn damage from land-based mana only.
        // After the alpha strike, creature mana producers will be tapped, so we
        // build a virtual pool that excludes creature-based mana.
        VirtualManaPool landOnlyPool = manaManager.buildLandOnlyVirtualManaPool(gameData, actingPlayerId);

        // Greedily fit burn spells into the available mana, highest damage first
        int burnDamage = computeAffordableBurnDamage(gameData, hand, landOnlyPool);

        if (burnDamage <= 0) return false;
        if (combatDamage + burnDamage < opponentLife) return false;

        log.info("AI (Hard): Alpha strike + burn is lethal! combat={} + burn={} >= life={} in game {}",
                combatDamage, burnDamage, opponentLife, gameId);
        return true;
    }

    /**
     * Computes the maximum burn-to-face damage achievable by greedily fitting castable
     * burn spells from highest damage to lowest, respecting mana affordability.
     * Uses effective mana cost (including cost modifiers) to ensure accuracy.
     *
     * @param hand         the AI's current hand
     * @param virtualPool  the available mana pool (typically land-only after alpha strike)
     * @return total burn damage affordable within the mana budget
     */
    private int computeAffordableBurnDamage(GameData gameData, List<Card> hand, ManaPool virtualPool) {
        record BurnCandidate(Card card, int damage, int effectiveCost) {}
        List<BurnCandidate> candidates = new ArrayList<>();

        for (Card card : hand) {
            if (gameData.baseManaCostOf(card) == null) continue;
            int damage = raceEvaluator.getBurnToFaceDamage(card);
            if (damage <= 0) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
            int effectiveCost = Math.max(0, gameData.manaValueOf(card) + costModifier);
            candidates.add(new BurnCandidate(card, damage, effectiveCost));
        }

        if (candidates.isEmpty()) return 0;

        // Sort by damage descending — prioritize highest damage per spell
        candidates.sort(Comparator.comparingInt(BurnCandidate::damage).reversed());

        int totalDamage = 0;
        int manaSpent = 0;
        int totalMana = virtualPool.getTotal();

        for (BurnCandidate candidate : candidates) {
            if (manaSpent + candidate.effectiveCost() <= totalMana) {
                totalDamage += candidate.damage();
                manaSpent += candidate.effectiveCost();
            }
        }

        return totalDamage;
    }

    /**
     * Collects the power boosts of instant-speed pump spells in hand that the AI can
     * afford from the given mana pool, greedily fitted highest boost first (mirrors
     * {@link #computeAffordableBurnDamage}). Returns one entry per affordable spell.
     */
    private List<Integer> computeAffordablePumpBoosts(GameData gameData, List<Card> hand, ManaPool virtualPool) {
        record PumpCandidate(int boost, int effectiveCost) {}
        List<PumpCandidate> candidates = new ArrayList<>();
        AmountContext amountCtx = AmountContext.forEstimation(aiPlayer.getId());

        for (Card card : hand) {
            if (gameData.baseManaCostOf(card) == null) continue;
            // The pump is cast during combat, after attackers are declared — instant speed only
            if (!isInstantSpeedCard(card) || !card.hasType(CardType.INSTANT)) continue;
            int boost = 0;
            for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
                if (CreatureBoostEffect.targetedBoost(effect) instanceof CreatureBoostEffect b) {
                    boost = amountEvaluationService.evaluate(gameData, b.powerBoost(), amountCtx);
                    break;
                }
            }
            if (boost <= 0) continue;
            if (!isSpellCastable(gameData, card, virtualPool)) continue;

            int costModifier = castingCostService.getCastCostModifier(gameData, aiPlayer.getId(), card);
            int effectiveCost = Math.max(0, gameData.manaValueOf(card) + costModifier);
            candidates.add(new PumpCandidate(boost, effectiveCost));
        }

        if (candidates.isEmpty()) return List.of();

        candidates.sort(Comparator.comparingInt(PumpCandidate::boost).reversed());

        List<Integer> boosts = new ArrayList<>();
        int manaSpent = 0;
        int totalMana = virtualPool.getTotal();
        for (PumpCandidate candidate : candidates) {
            if (manaSpent + candidate.effectiveCost() <= totalMana) {
                boosts.add(candidate.boost());
                manaSpent += candidate.effectiveCost();
            }
        }
        return boosts;
    }

    /**
     * Checks whether attacking and then pumping unblocked attackers with instant-speed
     * pump spells from hand deals lethal damage — the pump analogue of
     * {@link #isAlphaStrikePlusBurnLethal}. Unlike the burn plan, the pump line can make
     * a creature with 0 or negative power worth sending in: on its own it assigns no
     * combat damage (CR 510.1a), but the pump raises it above zero. The returned attacker
     * set therefore may include creatures
     * {@link CombatSimulator#filterZeroPowerAttackers} would otherwise hold back.
     *
     * @return the attacker indices to declare for the pump-lethal line, or an empty
     *         list when no lethal pump line exists
     */
    private List<Integer> findPumpLethalAttackers(GameData gameData, List<Integer> availableIndices,
                                                  List<Integer> allInIndices) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        if (!actingPlayerId.equals(aiPlayer.getId())) return List.of();
        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        if (opponentId == null) return List.of();
        int opponentLife = gameData.getLife(opponentId);
        if (opponentLife <= 0) return List.of();

        List<Card> hand = gameData.playerHands.getOrDefault(actingPlayerId, List.of());
        if (hand.isEmpty()) return List.of();

        // Like the burn check, only land mana counts — creature mana producers may be
        // tapped from attacking by the time the pump is cast.
        VirtualManaPool landOnlyPool = manaManager.buildLandOnlyVirtualManaPool(gameData, actingPlayerId);
        List<Integer> pumpBoosts = computeAffordablePumpBoosts(gameData, hand, landOnlyPool);
        if (pumpBoosts.isEmpty()) return List.of();

        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(actingPlayerId, List.of());
        List<Permanent> attackers = new ArrayList<>();
        for (int idx : availableIndices) {
            if (idx < aiBattlefield.size()) {
                attackers.add(aiBattlefield.get(idx));
            }
        }
        if (attackers.isEmpty()) return List.of();

        // Gather opponent's potential blockers (untapped creatures)
        List<Permanent> blockers = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (perm.isTapped()) continue;
            blockers.add(perm);
        }

        UnblockableAttackEstimate estimate = estimateUnblockableAttack(gameData, attackers, blockers);
        List<Permanent> unblockedAttackers = estimate.unblockedAttackers();
        if (unblockedAttackers.isEmpty()) return List.of();
        // Pure combat lethal is handled by the race check / MCTS — this is pump-specific
        if (estimate.damage() >= opponentLife) return List.of();

        // Greedily assign each pump to the unblocked attacker where it adds the most face
        // damage. On a negative-power attacker only the part above zero counts, so the
        // greedy pick naturally prefers attackers that convert the full boost.
        List<Integer> unblockedPowers = new ArrayList<>(unblockedAttackers.size());
        for (Permanent perm : unblockedAttackers) {
            unblockedPowers.add(gameQueryService.getEffectivePower(gameData, perm));
        }
        int extraDamage = 0;
        List<Permanent> pumpCarriers = new ArrayList<>();
        for (int boost : pumpBoosts) {
            int bestIdx = -1;
            int bestDelta = 0;
            for (int i = 0; i < unblockedPowers.size(); i++) {
                int power = unblockedPowers.get(i);
                int delta = Math.max(0, power + boost) - Math.max(0, power);
                if (delta > bestDelta) {
                    bestDelta = delta;
                    bestIdx = i;
                }
            }
            if (bestIdx < 0) break;
            extraDamage += bestDelta;
            unblockedPowers.set(bestIdx, unblockedPowers.get(bestIdx) + boost);
            pumpCarriers.add(unblockedAttackers.get(bestIdx));
        }

        if (estimate.damage() + extraDamage < opponentLife) return List.of();

        // Declare the normally-worthwhile attackers plus the pump carriers (which may
        // include zero/negative-power creatures the all-in filter would drop). Dropping
        // the remaining weak attackers is safe: in the greedy model they were unblocked
        // and contributing 0, so their absence doesn't change any block assignment.
        List<Integer> attackerIndices = new ArrayList<>(allInIndices);
        for (Permanent carrier : pumpCarriers) {
            int idx = aiBattlefield.indexOf(carrier);
            if (idx >= 0 && !attackerIndices.contains(idx)) {
                attackerIndices.add(idx);
            }
        }
        attackerIndices.sort(Integer::compareTo);

        log.info("AI (Hard): Attack + pump is lethal! combat={} + pump={} >= life={} in game {}",
                estimate.damage(), extraDamage, opponentLife, gameId);
        return attackerIndices;
    }

    // ===== Smart Choice Overrides =====

    /**
     * The ransom {@code unless} asks for now: an any-of ransom ("sacrifice a nonland permanent or discard a card") is
     * asked one alternative at a time, the one the waiting resolution's {@code UnlessAnswer} names.
     */
    private static CostEffect askedRansom(GameData gameData, UnlessPaysEffect unless) {
        if (!(unless.ransom() instanceof AnyOfCost anyOf)) {
            return unless.ransom();
        }
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        UnlessAnswer state = entry == null ? null : entry.unlessAnswer(gameData.pendingEffectResolutionIndex);
        int asked = state == null ? 0 : Math.min(state.alternative(), anyOf.alternatives().size() - 1);
        return anyOf.alternatives().get(asked);
    }

    /**
     * What accepting {@code pending} gains this AI before its mana: an "unless" payment as the payer sees its branches
     * ({@link SpellEvaluator#unlessPaymentValue}); the cost-increase payment of a free cast, the spell it casts;
     * else the ability's effects.
     */
    private double mayAbilityValue(GameData gameData, PendingMayAbility pending) {
        // A triggered mana ability's "may add" (Snowfall): unspent mana is simply lost as the step ends (CR 106.4),
        // so adding it never hurts.
        if (pending.effects().stream().anyMatch(TriggeredManaAbilityEffect.class::isInstance)) {
            return 1.0;
        }
        if (pending.effects().size() == 1 && pending.effects().getFirst() instanceof UnlessPaysEffect unless) {
            return spellEvaluator.unlessPaymentValue(gameData, pending, unless, aiPlayer.getId());
        }
        // Paying a madness or miracle cost is worth what the spell is.
        if (pending.effects().size() == 1 && (pending.effects().getFirst() instanceof MayCastForMadnessCostEffect
                || pending.effects().getFirst() instanceof MayCastForMiracleCostEffect)) {
            return spellEvaluator.estimateSpellValue(gameData, pending.sourceCard(), aiPlayer.getId());
        }
        return spellEvaluator.evaluateAbilityEffects(gameData, pending.effects(), aiPlayer.getId());
    }

    /** A cast stopped at its payment step is worth paying for when the spell is worth something to this AI. */
    @Override
    protected boolean castPaymentWorthIt(GameData gameData, Card face) {
        return spellEvaluator.estimateSpellValue(gameData, face, aiPlayer.getId()) > 0;
    }

    /**
     * Evaluates "may" abilities using SpellEvaluator instead of always accepting.
     * Accepts the ability if the net value of its effects is positive, considering
     * the current board state. For example, a "may draw a card and lose 1 life"
     * trigger is evaluated as draw value minus life loss, and declined when the
     * AI is at very low life.
     */
    @Override
    protected void handleMayAbilityChoice(GameData gameData) {
        PendingInteraction.MayAbilityChoice mayChoice =
                gameData.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        if (mayChoice == null || !aiPlayer.getId().equals(mayChoice.playerId())) {
            choiceHandler.handleMayAbilityChoice(gameData);
            return;
        }

        if (anyPlayerManaPaymentAlreadyMade(gameData)) {
            log.info("AI (Hard): Declining a payment another player already made in game {}", gameId);
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.MayAbilityChosen(false)));
            return;
        }

        // Access the pending ability to evaluate its effects
        if (gameData.pendingMayAbilities.isEmpty()) {
            // No pending ability data — fall back to accepting
            log.info("AI (Hard): Accepting may ability (no pending data) in game {}", gameId);
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.MayAbilityChosen(true)));
            return;
        }

        PendingMayAbility pending = gameData.pendingMayAbilities.getFirst();
        double value = mayAbilityValue(gameData, pending);
        // An "unless" ransom other than mana (life, damage, a sacrifice, a discard) costs what it takes; life or damage
        // at or above the AI's life total is never paid. A mana ransom is weighed below from the mana itself.
        if (pending.manaCost() == null || pending.manaCost().isEmpty()) {
            for (CardEffect effect : pending.effects()) {
                if (effect instanceof UnlessPaysEffect unless && aiPlayer.getId().equals(pending.controllerId())) {
                    value -= spellEvaluator.ransomCost(gameData, askedRansom(gameData, unless), aiPlayer.getId());
                }
            }
        }

        // If the ability has a mana cost, factor that in — paying mana is a real cost. The question's own cost is the
        // one accepting charges: a madness or miracle offer shows its cost increases and reductions.
        ManaCost cost = mayChoice.manaCost() != null && !mayChoice.manaCost().isEmpty()
                ? new ManaCost(mayChoice.manaCost()) : null;
        if (cost != null) {
            ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
            if (!cost.canPay(virtualPool, manaManager.contextFor(gameData, aiPlayer.getId(), virtualPool,
                    mayCostPaidFor(gameData)), 0)) {
                // Can't afford it — decline
                log.info("AI (Hard): Declining may ability '{}' (can't afford mana cost {}) in game {}",
                        pending.description().renderPublic(), mayChoice.manaCost(), gameId);
                send(() -> gameActions.answerInteraction(
                        new InteractionAnswer.MayAbilityChosen(false)));
                return;
            }
            // Paying only has an opportunity cost when the mana competes with a spell the
            // AI could otherwise cast; spare mana that would go unspent anyway is free.
            if (manaPaymentDeniesACast(gameData, cost.getManaValue(), virtualPool)) {
                value -= cost.getManaValue() * 1.5;
            }
        }

        boolean accept = value > 0;
        if (accept && cost != null && !floatManaForMayCost(gameData)) {
            // The engine pays may-costs from the actual mana pool; when the cost could not
            // be floated (e.g. only color-choice sources were available), decline.
            accept = false;
        }
        boolean finalAccept = accept;
        log.info("AI (Hard): {} may ability '{}' (value={}) in game {}",
                accept ? "Accepting" : "Declining", pending.description().renderPublic(),
                String.format("%.1f", value), gameId);
        send(() -> gameActions.answerInteraction(
                new InteractionAnswer.MayAbilityChosen(finalAccept)));
    }

    /**
     * Board-aware scry that considers the AI's current mana situation.
     * Keeps lands on top when the AI needs more mana sources to cast spells in hand,
     * and puts lands on bottom only when mana-flooded (6+ sources and no expensive spells).
     * Spells are sorted by near-term castability: cheaper spells go on top.
     */
    @Override
    protected void handleScry(GameData gameData) {
        PendingInteraction.Scry scryContext = gameData.interaction.activeInteraction(PendingInteraction.Scry.class);
        if (scryContext == null || !aiPlayer.getId().equals(scryContext.playerId())) {
            choiceHandler.handleScry(gameData);
            return;
        }

        List<Card> cards = scryContext.cards();
        if (cards == null || cards.isEmpty()) {
            return;
        }

        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of());
        long manaSourceCount = aiBattlefield.stream()
                .filter(p -> p.getCard().hasType(CardType.LAND)
                        || PotentialManaService.hasFreeTapManaAbility(p.getCard()))
                .count();

        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        boolean hasExpensiveSpells = hand.stream()
                .filter(c -> !c.hasType(CardType.LAND) && gameData.baseManaCostOf(c) != null)
                .anyMatch(c -> gameData.manaValueOf(c) > manaSourceCount);

        // Need land: fewer than 4 sources, or has expensive spells we can't yet cast
        boolean needsLand = manaSourceCount < 4 || (manaSourceCount < 7 && hasExpensiveSpells);

        List<Integer> topOrder = new ArrayList<>();
        List<Integer> bottomOrder = new ArrayList<>();
        // Only the cards the scry offers may be cast with Scrycast.
        Integer scrycastIndex = scryContext.scrycastCardIndices().isEmpty()
                ? null
                : scryContext.scrycastCardIndices().getFirst();

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            if (Integer.valueOf(i).equals(scrycastIndex)) {
                continue;
            }
            if (card.hasType(CardType.LAND)) {
                if (needsLand) {
                    topOrder.add(i);
                } else {
                    bottomOrder.add(i);
                }
            } else {
                topOrder.add(i);
            }
        }

        // Sort spells on top by mana value ascending (play cheapest first)
        final List<Card> scryCards = cards;
        topOrder.sort(Comparator.comparingInt(i -> scryCards.get(i).hasType(CardType.LAND) ? 0 : gameData.manaValueOf(scryCards.get(i))));

        log.info("AI (Hard): Scry {} — keeping {} on top (needsLand={}), {} on bottom in game {}",
                cards.size(), topOrder.size(), needsLand, bottomOrder.size(), gameId);
        Integer finalScrycastIndex = scrycastIndex;
        send(() -> gameActions.answerInteraction(
                new InteractionAnswer.ScryOrder(topOrder, bottomOrder, finalScrycastIndex)));
    }

    /**
     * Smart creature type choice: picks the most common creature type among
     * creatures the AI controls, to maximize tribal synergy from the effect.
     */
    @Override
    protected void handleListChoice(GameData gameData) {
        PendingInteraction.ColorChoice colorChoice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (colorChoice == null || !aiPlayer.getId().equals(colorChoice.playerId())) {
            choiceHandler.handleColorChoice(gameData);
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.SubtypeChoice) {
            if (colorChoice.keys().isEmpty()) {
                return;
            }
            String bestSubtype = findMostCommonCreatureType(gameData);
            if (!colorChoice.keys().contains(bestSubtype)) {
                bestSubtype = colorChoice.keys().getFirst();
            }
            log.info("AI (Hard): Choosing creature type {} in game {}", bestSubtype, gameId);
            final String subtype = bestSubtype;
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.ListOptionChosen(subtype)));
            return;
        }

        if (colorChoice.context() instanceof ChoiceContext.BasicLandTypeChoice
                || colorChoice.context() instanceof ChoiceContext.AddBasicLandTypeChoice) {
            String bestLandType = findMostNeededBasicLandType(gameData);
            log.info("AI (Hard): Choosing basic land type {} in game {}", bestLandType, gameId);
            final String landType = bestLandType;
            send(() -> gameActions.answerInteraction(
                    new InteractionAnswer.ListOptionChosen(landType)));
            return;
        }

        // All other list choices (color, card name, permanent type, etc.) — delegate to base handler
        choiceHandler.handleColorChoice(gameData);
    }

    /**
     * Finds the most common creature type among creatures the AI controls.
     * Falls back to the most common type in hand if the battlefield is empty,
     * then to HUMAN as a last resort.
     */
    private String findMostCommonCreatureType(GameData gameData) {
        Map<CardSubtype, Integer> typeCounts = new EnumMap<>(CardSubtype.class);

        // Count subtypes on the battlefield (most relevant for tribal effects)
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of());
        for (Permanent perm : battlefield) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            for (CardSubtype subtype : perm.getCard().getSubtypes()) {
                if (isCreatureSubtype(subtype)) {
                    typeCounts.merge(subtype, 1, Integer::sum);
                }
            }
        }

        // Also consider hand creatures (less weight — they're not in play yet)
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        for (Card card : hand) {
            if (!card.hasType(CardType.CREATURE)) continue;
            for (CardSubtype subtype : card.getSubtypes()) {
                if (isCreatureSubtype(subtype)) {
                    typeCounts.merge(subtype, 1, Integer::sum);
                }
            }
        }

        return typeCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey().name())
                .orElse("HUMAN");
    }

    /**
     * Returns true if the subtype is a creature subtype (not a land subtype like ISLAND,
     * FOREST, etc. or a spell subtype like AURA, EQUIPMENT).
     */
    private static boolean isCreatureSubtype(CardSubtype subtype) {
        return switch (subtype) {
            case PLAINS, ISLAND, SWAMP, MOUNTAIN, FOREST,
                 AURA, EQUIPMENT, VEHICLE -> false;
            default -> true;
        };
    }

    /**
     * Determines the basic land type the AI needs most based on color demand analysis.
     * Compares the colored mana requirements of spells in hand and on the battlefield
     * (activated abilities) against the AI's current mana production to find the
     * biggest color gap.
     */
    private String findMostNeededBasicLandType(GameData gameData) {
        Map<ManaColor, Integer> demand = new EnumMap<>(ManaColor.class);
        Map<ManaColor, Integer> supply = new EnumMap<>(ManaColor.class);

        // Calculate demand from hand
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        for (Card card : hand) {
            if (card.hasType(CardType.LAND) || gameData.baseManaCostOf(card) == null) continue;
            ManaCost cost = gameData.manaCostOf(card);
            for (Map.Entry<ManaColor, Integer> entry : cost.getColoredCosts().entrySet()) {
                demand.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
        }

        // Calculate supply from battlefield
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of());
        for (Permanent perm : battlefield) {
            for (ManaColor color : manaManager.getProducedColors(perm.getCard())) {
                supply.merge(color, 1, Integer::sum);
            }
        }

        // Find the color with the largest deficit (demand - supply)
        ManaColor mostNeeded = null;
        int biggestDeficit = 0;
        for (Map.Entry<ManaColor, Integer> entry : demand.entrySet()) {
            ManaColor color = entry.getKey();
            if (color == ManaColor.COLORLESS) continue;
            int deficit = entry.getValue() - supply.getOrDefault(color, 0);
            if (deficit > biggestDeficit || mostNeeded == null) {
                biggestDeficit = deficit;
                mostNeeded = color;
            }
        }

        // If no demand detected, pick the color we produce least of
        if (mostNeeded == null) {
            mostNeeded = supply.entrySet().stream()
                    .filter(e -> e.getKey() != ManaColor.COLORLESS)
                    .min(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(ManaColor.BLUE);
        }

        return switch (mostNeeded) {
            case WHITE -> "PLAINS";
            case BLUE -> "ISLAND";
            case BLACK -> "SWAMP";
            case RED -> "MOUNTAIN";
            case GREEN -> "FOREST";
            default -> "ISLAND";
        };
    }
}
