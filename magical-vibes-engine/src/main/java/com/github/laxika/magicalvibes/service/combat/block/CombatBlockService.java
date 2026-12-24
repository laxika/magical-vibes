package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachAttackingCreatureThisTurnEffect;

import com.github.laxika.magicalvibes.model.effect.DeclarationReplacementEffect;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.rules.BlockEvent;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.PayBlockCostsEffect;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.BlockerDeclarationControlEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockAloneEffect;
import com.github.laxika.magicalvibes.model.effect.EachOpponentCreatureBlocksThisTurnIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockPerEquipmentEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.combat.CombatCompanionRestrictions;
import com.github.laxika.magicalvibes.service.combat.CombatHelper;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.combat.MaxGainFlow;
import com.github.laxika.magicalvibes.service.combat.CombatTriggerService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.effect.CombatCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectConditionResolver;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Handles declare-blockers step: computing legal blockers, validating blocker assignments
 * (evasion, menace, max-blockers, must-block), and collecting ON_BLOCK / ON_BECOMES_BLOCKED triggers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CombatBlockService {

    /** Flanking (CR 702.25a); its collector judges the blocking creature's flanking. */
    private static final TriggeredAbility FLANKING_ABILITY = new TriggeredAbility(Triggers.becomesBlocked(),
            BoostEffect.target(-1, -1));

    private final GameQueryService gameQueryService;
    private final BlockLegalityService blockLegalityService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final CombatAttackService combatAttackService;
    private final CombatTriggerService combatTriggerService;
    private final CombatCostPaymentService combatCostPaymentService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GraveyardTargetingService graveyardTargetingService;
    private final StaticEffectConditionResolver staticEffectConditionResolver;
    private final com.github.laxika.magicalvibes.service.target.TargetLegalityService targetLegalityService;
    private final PlayerInputService playerInputService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final CombatCompanionRestrictions combatCompanionRestrictions;

    @Autowired @Lazy
    private LifeSupport lifeSupport;

    @Autowired @Lazy
    private DepartureService departureService;

    @Autowired @Lazy
    private TurnProgressionService turnProgressionService;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.input.InputCompletionService inputCompletionService;

    /**
     * Returns the battlefield indices of creatures the given player can legally declare as blockers.
     */
    public List<Integer> getBlockableCreatureIndices(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return List.of();
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, battlefield);
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (blockLegalityService.canBlock(blockContext, battlefield.get(i))
                    && combatCostPaymentService.canPayBlockCost(gameData, battlefield.get(i))) {
                indices.add(i);
            }
        }
        // CR 509.1a: if only one creature can block and it has "can't block alone", remove it
        if (indices.size() == 1) {
            Permanent sole = battlefield.get(indices.getFirst());
            if (hasCantAttackOrBlockAlone(gameData, sole)) {
                return List.of();
            }
        }
        return indices;
    }

    /**
     * Computes which attackers each potential blocker can legally block.
     */
    public Map<Integer, List<Integer>> computeLegalBlockPairs(GameData gameData,
                                                              List<Integer> blockerIndices,
                                                              List<Integer> attackerIndices,
                                                              UUID defenderId,
                                                              UUID attackerId) {
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(
                gameData, gameData.playerBattlefields.get(defenderId));
        return computeLegalBlockPairs(gameData, blockContext, blockerIndices, attackerIndices, defenderId, attackerId);
    }

    private Map<Integer, List<Integer>> computeLegalBlockPairs(GameData gameData,
                                                               BlockLegalityContext blockContext,
                                                               List<Integer> blockerIndices,
                                                               List<Integer> attackerIndices,
                                                               UUID defenderId,
                                                               UUID attackerId) {
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(attackerId);
        Map<Integer, List<Integer>> pairs = new LinkedHashMap<>();
        for (int blockerIdx : blockerIndices) {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            List<Integer> legalAttackers = new ArrayList<>();
            for (int attackerIdx : attackerIndices) {
                Permanent attacker = attackerBattlefield.get(attackerIdx);
                if (blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
                    legalAttackers.add(attackerIdx);
                }
            }
            pairs.put(blockerIdx, legalAttackers);
        }
        return pairs;
    }

    /**
     * Initiates the declare-blockers step. Sends available blockers and legal block pairs
     * to the defending player. Skips if no blockers or no blockable attackers exist.
     */
    /**
     * The attacking creature indices the defender can legally be asked to block: the active
     * player's attackers filtered by every "can't be blocked" condition. Used by both the
     * declare-blockers step and the blocker-declaration prompt (including reconnect replay).
     */
    public List<Integer> getBlockableAttackerIndices(GameData gameData, UUID activeId, UUID defenderId) {
        List<Integer> attackerIndices = combatAttackService.getAttackingCreatureIndices(gameData, activeId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(activeId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Integer> blockableCreatureIndices = getBlockableCreatureIndices(gameData, defenderId);
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);
        return attackerIndices.stream()
                .filter(idx -> !gameQueryService.hasCantBeBlocked(gameData, attackerBattlefield.get(idx)))
                .filter(idx -> {
                    Permanent attacker = attackerBattlefield.get(idx);
                    if (!CombatHelper.isCantBeBlockedDueToDefenderCondition(gameQueryService, predicateEvaluationService,
                            gameData, attacker, defenderBattlefield)) {
                        return true;
                    }
                    return blockableCreatureIndices.stream()
                            .map(defenderBattlefield::get)
                            .anyMatch(blocker -> blockLegalityService.canBlockAttacker(blockContext, blocker, attacker));
                })
                .filter(idx -> !CombatHelper.isCantBeBlockedDueToAttackingAlone(gameQueryService, gameData, attackerBattlefield.get(idx)))
                .filter(idx -> blockLegalityService.canBeBlockedByAllDefendingCreatures(
                        blockContext, attackerBattlefield.get(idx)))
                .toList();
    }

    public CombatResult handleDeclareBlockersStep(GameData gameData) {
        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);
        var camouflage = gameData.declarationReplacements(DeclarationReplacementEffect.Kind.BLOCKERS_IN_PILES);
        if (!camouflage.isEmpty()) {
            List<Integer> attackerIndices = combatAttackService.getAttackingCreatureIndices(gameData, activeId);
            List<Permanent> defenderBattlefield = gameData.playerBattlefields.getOrDefault(defenderId, List.of());
            List<UUID> creatureIds = defenderBattlefield.stream()
                    .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                    .map(Permanent::getId)
                    .toList();
            if (!attackerIndices.isEmpty() && !creatureIds.isEmpty()) {
                Card sourceCard = ((DeclarationReplacementEffect) camouflage.getLast().effect()).sourceCard();
                return beginCamouflagePileSelection(gameData, defenderId, attackerIndices, creatureIds,
                        List.of(), sourceCard);
            }
        }
        List<Integer> blockable = getBlockableCreatureIndices(gameData, defenderId);
        List<Integer> attackerIndices = getBlockableAttackerIndices(gameData, activeId, defenderId);

        boolean hasLegalBlock = !blockable.isEmpty() && !attackerIndices.isEmpty()
                && computeLegalBlockPairs(gameData, blockable, attackerIndices, defenderId, activeId)
                .values().stream().anyMatch(pairs -> !pairs.isEmpty());
        if (!hasLegalBlock) {
            log.info("Game {} - Defending player has no creatures that can block or no blockable attackers", gameData.id);
            // No blocks are possible, so every attacking creature is unblocked: fire any
            // "attacks and isn't blocked" triggers before advancing to combat damage.
            List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(activeId);
            List<Permanent> unblockedAttackers = new ArrayList<>();
            if (attackerBattlefield != null) {
                for (Permanent attacker : attackerBattlefield) {
                    if (attacker.isAttacking()) {
                        unblockedAttackers.add(attacker);
                    }
                }
            }
            emitBlockEvent(gameData, BlockEvent.Kind.NONE_DECLARED, activeId, defenderId, List.of(), List.of(),
                    unblockedAttackers.stream().map(Permanent::getId).toList(), false, false);
            // CR 509.4: players still get priority during the declare blockers step even
            // when zero blocks were declared (e.g. the attacker may pump an unblocked
            // creature). AUTO_PASS_ONLY runs that priority round; when nobody can act,
            // auto-pass advances to combat damage exactly as the old direct advance did.
            return CombatResult.AUTO_PASS_ONLY;
        }

        interactionHandlerRegistry.begin(gameData, buildBlockerDeclaration(
                gameData, blockable, attackerIndices, defenderId, activeId,
                blockerDeclarationChooser(gameData, defenderId)));
        return CombatResult.DONE;
    }

    private CombatResult beginCamouflagePileSelection(GameData gameData, UUID defenderId,
                                                       List<Integer> attackerIndices,
                                                       List<UUID> creatureIds,
                                                       List<List<UUID>> piles,
                                                       Card sourceCard) {
        List<List<UUID>> updatedPiles = new ArrayList<>(piles);
        while (updatedPiles.size() < attackerIndices.size()) {
            List<UUID> selectable = camouflageSelectableCreatures(gameData, defenderId, creatureIds, updatedPiles);
            if (!selectable.isEmpty()) {
                int pileNumber = updatedPiles.size() + 1;
                // Separating into piles chooses no permanent, so one that can't be chosen still goes into a pile.
                playerInputService.beginRuleMultiPermanentChoice(gameData, defenderId, selectable, selectable.size(),
                        new MultiPermanentChoiceContext.CamouflagePileChoice(
                                defenderId, attackerIndices, creatureIds, updatedPiles, sourceCard),
                        "Camouflage: choose any number of creatures for pile " + pileNumber + ".");
                return CombatResult.DONE;
            }
            updatedPiles.add(List.of());
        }
        return finishCamouflage(gameData, defenderId, attackerIndices, updatedPiles);
    }

    /** Completes one pile choice and either opens the next pile or resolves the random assignment. */
    public CombatResult completeCamouflagePileChoice(GameData gameData,
                                                      MultiPermanentChoiceContext.CamouflagePileChoice choice,
                                                      List<UUID> selectedIds) {
        List<List<UUID>> piles = new ArrayList<>(choice.piles());
        piles.add(List.copyOf(selectedIds));
        return beginCamouflagePileSelection(gameData, choice.defenderId(), choice.attackerIndices(),
                choice.creatureIds(), piles, choice.sourceCard());
    }

    private List<UUID> camouflageSelectableCreatures(GameData gameData, UUID defenderId,
                                                      List<UUID> creatureIds,
                                                      List<List<UUID>> piles) {
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.getOrDefault(defenderId, List.of());
        Map<UUID, Integer> selectedCounts = new HashMap<>();
        for (List<UUID> pile : piles) {
            for (UUID creatureId : pile) {
                selectedCounts.merge(creatureId, 1, Integer::sum);
            }
        }
        return creatureIds.stream()
                .filter(creatureId -> {
                    Permanent creature = defenderBattlefield.stream()
                            .filter(permanent -> permanent.getId().equals(creatureId))
                            .findFirst().orElse(null);
                    return creature != null
                            && gameQueryService.isCreature(gameData, creature)
                            && selectedCounts.getOrDefault(creatureId, 0)
                            < getMaxBlocksForCreature(gameData, creature, defenderBattlefield);
                })
                .toList();
    }

    private CombatResult finishCamouflage(GameData gameData, UUID defenderId,
                                           List<Integer> attackerIndices,
                                           List<List<UUID>> piles) {
        UUID activeId = gameData.activePlayerId;
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.getOrDefault(activeId, List.of());
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.getOrDefault(defenderId, List.of());
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(
                gameData, defenderBattlefield);
        List<Integer> shuffledAttackers = new ArrayList<>(attackerIndices);
        Collections.shuffle(shuffledAttackers);
        List<BlockerAssignment> assignments = new ArrayList<>();
        for (int pileIndex = 0; pileIndex < piles.size(); pileIndex++) {
            int attackerIndex = shuffledAttackers.get(pileIndex);
            Permanent attacker = attackerBattlefield.get(attackerIndex);
            for (UUID creatureId : piles.get(pileIndex)) {
                int blockerIndex = -1;
                for (int i = 0; i < defenderBattlefield.size(); i++) {
                    if (defenderBattlefield.get(i).getId().equals(creatureId)) {
                        blockerIndex = i;
                        break;
                    }
                }
                if (blockerIndex < 0) continue;
                Permanent blocker = defenderBattlefield.get(blockerIndex);
                if (blockLegalityService.canBlock(blockContext, blocker)
                        && blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
                    assignments.add(new BlockerAssignment(blockerIndex, attackerIndex));
                }
            }
        }
        return declareCamouflageBlockers(gameData, assignments);
    }

    /**
     * Validates and processes a player's blocker declaration.
     */
    public CombatResult declareBlockers(GameData gameData, Player player, List<BlockerAssignment> blockerAssignments) {
        PendingInteraction.BlockerDeclaration pending =
                gameData.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class);
        if (pending == null) {
            throw new IllegalStateException("Not awaiting blocker declaration");
        }

        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);

        // Normally the defending player declares; Melee hands the declaration to its controller.
        if (!player.getId().equals(pending.chooserId())) {
            throw new IllegalStateException(pending.choosingForOpponent()
                    ? "Only the player choosing blockers can declare blockers"
                    : "Only the defending player can declare blockers");
        }

        return processBlockerDeclaration(gameData, activeId, defenderId, player.getUsername(), blockerAssignments);
    }

    /** Resumes a proposed declaration after its defending player accepts or declines block costs. */
    public CombatResult completeBlockCostPayment(GameData gameData, PayBlockCostsEffect payment,
                                                 boolean accepted) {
        interactionHandlerRegistry.begin(gameData, payment.declaration());
        if (!accepted) return CombatResult.DONE;
        List<BlockerAssignment> assignments = new ArrayList<>();
        for (int i = 0; i < payment.blockerIndices().size(); i++) {
            assignments.add(new BlockerAssignment(payment.blockerIndices().get(i), payment.attackerIndices().get(i)));
        }
        return processBlockerDeclaration(gameData, gameData.activePlayerId, payment.declaration().defenderId(),
                payment.declaringPlayerName(), assignments, true);
    }

    /**
     * CR 509.1f and CR 616.1: once a block declaration's costs are validated and before any is paid, asks the death
     * replacement questions of the Lich's Duel Mastery that paying {@code lifePayment} life would sacrifice instead
     * (paying life is losing it, CR 119.4). When one is asked, nothing is declared and {@code replay} is stored; the
     * declaration is made again once every answer is in ({@link #completeBlocksAfterLifeCostAnswers}), and the life
     * payment's sacrifice consumes the answers.
     *
     * @return {@code true} when the declaration stopped to ask
     */
    private boolean askBlockLifeCostFirst(GameData gameData, UUID defenderId, int lifePayment,
                                          GameData.BlockDeclarationReplay replay) {
        DepartureIntent sacrifice = lifePayment > 0
                ? lifeSupport.lifeLossSacrifice(gameData, defenderId, lifePayment) : null;
        if (sacrifice == null || !departureService.askBeforePayment(gameData, DepartureBatch.of(List.of(sacrifice)))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = replay;
        return true;
    }

    /**
     * Declares again the blocks {@link #askBlockLifeCostFirst} stopped, once every death replacement it asked about is
     * chosen, with their costs accepted.
     */
    public void completeBlocksAfterLifeCostAnswers(GameData gameData, GameData.BlockDeclarationReplay replay) {
        turnProgressionService.handleCombatResult(completeBlockCostPayment(gameData, replay.blocks(), true), gameData);
    }

    /** Processes Camouflage's randomly assigned blocks through the normal blocker pipeline. */
    public CombatResult declareCamouflageBlockers(GameData gameData, List<BlockerAssignment> blockerAssignments) {
        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);
        return processBlockerDeclaration(gameData, activeId, defenderId,
                gameData.playerIdToName.get(defenderId), blockerAssignments);
    }

    /**
     * Whether {@code blockerAssignments} would pass this step's block restrictions and requirements (CR 509.1b,
     * 509.1c), judged as {@link #declareBlockers} judges them but without declaring anything; the blocks' costs aren't
     * judged. For a caller weighing several declarations before it makes one (the hard AI's simulator).
     */
    public boolean obeysRestrictionsAndRequirements(GameData gameData, List<BlockerAssignment> blockerAssignments) {
        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(activeId);
        if (defenderBattlefield == null || attackerBattlefield == null) {
            return false;
        }
        List<Integer> blockable = getBlockableCreatureIndices(gameData, defenderId);
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);
        return checkBlockRestrictions(gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable,
                blockerAssignments).isEmpty()
                && checkBlockRequirements(gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable,
                blockerAssignments).isEmpty();
    }

    /**
     * {@code blockerAssignments} when {@link #obeysRestrictionsAndRequirements} accepts them, else a declaration it
     * accepts found by the requirement search {@link #declareBlockers} judges with: each pass finds one obeying more
     * requirements (CR 509.1c) until none obeys more. Blockers with a cost aren't added. For a caller whose declaration
     * was refused (the AI's fallback); {@code blockerAssignments} unchanged when the search's budget runs out first.
     */
    public List<BlockerAssignment> requirementObeyingDeclaration(GameData gameData,
                                                                 List<BlockerAssignment> blockerAssignments) {
        UUID activeId = gameData.activePlayerId;
        UUID defenderId = gameQueryService.getOpponentId(gameData, activeId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(activeId);
        if (defenderBattlefield == null || attackerBattlefield == null) {
            return blockerAssignments;
        }
        List<Integer> blockable = getBlockableCreatureIndices(gameData, defenderId);
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);
        List<BlockerAssignment> current = blockerAssignments;
        while (!obeysRestrictionsAndRequirements(gameData, current)) {
            int toBeat = checkBlockRestrictions(gameData, blockContext, attackerBattlefield, defenderBattlefield,
                    blockable, current).isEmpty()
                    ? obeyedBlockRequirements(gameData, attackerBattlefield, defenderBattlefield, current) : -1;
            BlockRequirementSearch search = new BlockRequirementSearch(gameData, blockContext, attackerBattlefield,
                    defenderBattlefield, blockable, toBeat);
            if (!search.findsMore()) {
                return blockerAssignments;
            }
            current = search.declaration;
        }
        return current;
    }

    /** The total mana the proposed blocks cost (CR 509.1d). */
    private int blockManaCost(GameData gameData, List<Permanent> attackerBattlefield,
                              List<Permanent> defenderBattlefield, List<BlockerAssignment> blockerAssignments) {
        int total = 0;
        Set<Integer> blockerIndices = new HashSet<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            Permanent attacker = attackerBattlefield.get(assignment.attackerIndex());
            Permanent blocker = defenderBattlefield.get(assignment.blockerIndex());

            // Additional cost to declare this block (e.g. Hipparion — {1} to block power 3+).
            total += gameQueryService.getBlockManaTax(gameData, blocker, attacker);
            if (blockerIndices.add(assignment.blockerIndex())) {
                // Board-wide mana tax to block at all (Archangel of Tithes, War Cadence): once per
                // unique blocker, however many attackers it blocks.
                total += gameQueryService.getGlobalBlockManaTax(gameData, blocker);
            } else {
                total -= gameQueryService.getEnchantedCreatureBlockerTax(gameData, blocker);
                total -= gameQueryService.getPerCreatureBlockTax(gameData, blocker);
            }
        }
        return total;
    }

    private CombatResult processBlockerDeclaration(GameData gameData, UUID activeId, UUID defenderId,
                                                    String playerName,
                                                    List<BlockerAssignment> blockerAssignments) {
        return processBlockerDeclaration(gameData, activeId, defenderId, playerName, blockerAssignments, false);
    }

    private CombatResult processBlockerDeclaration(GameData gameData, UUID activeId, UUID defenderId,
                                                    String playerName,
                                                    List<BlockerAssignment> blockerAssignments,
                                                    boolean defenderAcceptedCosts) {
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(activeId);
        // Asked before the blocks are validated, so an index that isn't legal costs nothing.
        gameData.declarationCostsMana = blockManaCost(gameData, attackerBattlefield, defenderBattlefield,
                blockerAssignments.stream()
                        .filter(assignment -> assignment.blockerIndex() >= 0 && assignment.attackerIndex() >= 0
                                && assignment.blockerIndex() < defenderBattlefield.size()
                                && assignment.attackerIndex() < attackerBattlefield.size())
                        .toList()) > 0;
        List<Integer> blockable = getBlockableCreatureIndices(gameData, defenderId);

        // One shared legality context for the whole validation pass (no game-state mutation
        // happens until every check below has passed).
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);

        GameActionException.throwIfPresent(checkBlockRestrictions(gameData, blockContext, attackerBattlefield,
                defenderBattlefield, blockable, blockerAssignments));
        GameActionException.throwIfPresent(checkBlockRequirements(gameData, blockContext, attackerBattlefield,
                defenderBattlefield, blockable, blockerAssignments));

        int blockTaxTotal = blockManaCost(gameData, attackerBattlefield, defenderBattlefield, blockerAssignments);
        Map<UUID, Integer> blockLifeTaxByBlocker = new HashMap<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            Permanent attacker = attackerBattlefield.get(assignment.attackerIndex());
            Permanent blocker = defenderBattlefield.get(assignment.blockerIndex());

            // Board-wide life tax (Heat Wave): once per unique qualifying blocker.
            int lifeTax = gameQueryService.getGlobalBlockLifeTax(gameData, blocker, attacker);
            if (lifeTax > 0) {
                blockLifeTaxByBlocker.merge(blocker.getId(), lifeTax, Math::max);
            }
        }
        int blockLifeTaxTotal = blockLifeTaxByBlocker.values().stream().mapToInt(Integer::intValue).sum();

        List<Permanent> declaredBlockers = blockerAssignments.stream()
                .map(assignment -> defenderBattlefield.get(assignment.blockerIndex()))
                .distinct()
                .toList();
        combatCostPaymentService.validateBlockCosts(gameData, defenderId, attackerBattlefield, declaredBlockers);

        // Block tax (e.g. Hipparion): the block is legal only if its additional cost can be paid.
        if (blockTaxTotal > 0) {
            if (!combatAttackService.canPayCombatMana(gameData, defenderId, gameData.playerManaPools.get(defenderId),
                    blockTaxTotal)) {
                throw new IllegalStateException("Not enough mana to pay block cost (" + blockTaxTotal + " required)");
            }
        }
        if (blockLifeTaxTotal > 0) {
            // A player who can't lose life can't pay life (CR 119.8).
            if (!gameQueryService.canPlayerLoseLife(gameData, defenderId)) {
                throw new IllegalStateException("Can't lose life to pay block life cost");
            }
            int currentLife = gameData.playerLifeTotals.getOrDefault(defenderId, 0);
            if (currentLife < blockLifeTaxTotal) {
                throw new IllegalStateException("Not enough life to pay block cost ("
                        + blockLifeTaxTotal + " required)");
            }
        }

        PendingInteraction.BlockerDeclaration declaration = gameData.interaction.activeInteraction(
                PendingInteraction.BlockerDeclaration.class);
        if (!defenderAcceptedCosts && declaration != null && declaration.choosingForOpponent()
                && (blockTaxTotal > 0 || blockLifeTaxTotal > 0
                        || combatCostPaymentService.hasBlockTapCosts(gameData, declaredBlockers))) {
            Card sourceCard = gameData.declarationReplacements(DeclarationReplacementEffect.Kind.CONTROLLER_CHOOSES_BLOCKERS)
                    .stream()
                    .filter(control -> control.controllerId().equals(declaration.chooserId()))
                    .map(control -> ((DeclarationReplacementEffect) control.effect()).sourceCard())
                    .reduce((first, last) -> last)
                    .orElse(attackerBattlefield.get(blockerAssignments.getFirst().attackerIndex()).getCard());
            PayBlockCostsEffect payment = new PayBlockCostsEffect(declaration,
                    blockerAssignments.stream().map(BlockerAssignment::blockerIndex).toList(),
                    blockerAssignments.stream().map(BlockerAssignment::attackerIndex).toList(), playerName);
            gameData.interaction.clearAwaitingInput();
            gameData.pendingMayAbilities.add(new PendingMayAbility(sourceCard, defenderId,
                    List.of(payment), GameText.plain("Pay the additional costs for the proposed blocks?")));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return CombatResult.DONE;
        }

        gameData.interaction.clearAwaitingInput();
        if (declaration != null && askBlockLifeCostFirst(gameData, defenderId, blockLifeTaxTotal,
                new GameData.BlockDeclarationReplay(new PayBlockCostsEffect(declaration,
                        blockerAssignments.stream().map(BlockerAssignment::blockerIndex).toList(),
                        blockerAssignments.stream().map(BlockerAssignment::attackerIndex).toList(), playerName)))) {
            return CombatResult.DONE;
        }

        // Pay the block tax now that all validation has passed.
        if (blockTaxTotal > 0) {
            combatAttackService.payCombatMana(gameData, defenderId, gameData.playerManaPools.get(defenderId),
                    blockTaxTotal, Map.of());
        }
        if (blockLifeTaxTotal > 0) {
            Map<Integer, Permanent> blockersByIndex = new HashMap<>();
            blockerAssignments.forEach(assignment -> blockersByIndex.put(assignment.blockerIndex(),
                    defenderBattlefield.get(assignment.blockerIndex())));
            lifeSupport.applyLifePayment(gameData, defenderId, blockLifeTaxTotal, "block tax");
            gameLogService.append(gameData, GameLog.text(
                    playerName + " pays " + blockLifeTaxTotal + " life to declare blockers."));
            // Sacrificing a Lich's Duel Mastery instead moved the blockers on the battlefield.
            blockerAssignments = blockerAssignments.stream()
                    .map(assignment -> new BlockerAssignment(
                            defenderBattlefield.indexOf(blockersByIndex.get(assignment.blockerIndex())),
                            assignment.attackerIndex()))
                    .toList();
        }

        combatCostPaymentService.payBlockCosts(gameData, defenderId, attackerBattlefield, declaredBlockers);

        // Mark creatures as blocking.
        for (BlockerAssignment assignment : blockerAssignments) {
            Permanent blocker = defenderBattlefield.get(assignment.blockerIndex());
            Permanent attacker = attackerBattlefield.get(assignment.attackerIndex());
            blocker.setBlocking(true);
            blocker.setBlockedThisTurn(true);
            blocker.addBlockingTargetId(attacker.getId());
            recordCombatOpponents(gameData, blocker, attacker);
        }
        gameData.clearDeclarationMana();

        // CR 702.22h: when a blocker blocks one member of an attacking band, every other creature in
        // that band becomes blocked by that same blocker (even one it couldn't otherwise block, e.g.
        // a flyer). Applied after validation, so these consequential blocks don't count against
        // max-blocks or menace.
        List<BlockerAssignment> declaredBlockerAssignments = blockerAssignments;
        blockerAssignments = applyBandSharedBlocking(
                gameData, attackerBattlefield, defenderBattlefield, blockerAssignments);

        if (!declaredBlockerAssignments.isEmpty()) {
            String logEntry = playerName + " declares " + declaredBlockerAssignments.size() +
                    " blocker" + (declaredBlockerAssignments.size() > 1 ? "s" : "") + ".";
            gameLogService.append(gameData, GameLog.text(logEntry));
        }

        // Collect all blocker-step triggers, then reorder per APNAP (CR 603.3b)
        int stackSizeBeforeBlockerTriggers = gameData.stack.size();
        Set<Integer> blockedAttackerIndices = new LinkedHashSet<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            blockedAttackerIndices.add(assignment.attackerIndex());
        }
        // CR 702.22h: a band-mate of any blocked attacker also became blocked.
        addBandMatesOfBlockedAttackers(attackerBattlefield, blockedAttackerIndices);
        List<Permanent> unblockedAttackers = new ArrayList<>();
        for (int i = 0; i < attackerBattlefield.size(); i++) {
            Permanent attacker = attackerBattlefield.get(i);
            if (attacker.isAttacking() && !blockedAttackerIndices.contains(i)) {
                unblockedAttackers.add(attacker);
            }
        }
        // Every block, becomes-blocked and unblocked ability triggers on the declaration (CR 509.2a, 509.3), matched by
        // the trigger pipeline as one occurrence.
        emitBlockEvent(gameData, BlockEvent.Kind.DECLARED, activeId, defenderId,
                blockerAssignments.stream().map(assignment -> block(gameData,
                        defenderBattlefield.get(assignment.blockerIndex()),
                        attackerBattlefield.get(assignment.attackerIndex()))).toList(),
                blockedAttackerIndices.stream().map(index -> attackerBattlefield.get(index).getId()).toList(),
                unblockedAttackers.stream().map(Permanent::getId).toList(), true, false);

        // Each flanking ability triggers separately for a blocker without flanking (CR 702.25a, 702.25b).
        for (BlockerAssignment assignment : blockerAssignments) {
            Permanent attacker = attackerBattlefield.get(assignment.attackerIndex());
            if (!gameQueryService.hasKeyword(gameData, attacker, Keyword.FLANKING)) {
                continue;
            }
            Permanent blocker = defenderBattlefield.get(assignment.blockerIndex());
            if (gameQueryService.hasKeyword(gameData, blocker, Keyword.FLANKING)) {
                continue;
            }
            putFlankingAbilities(gameData, activeId, attacker, blocker);
        }

        // APNAP: active player's triggers on bottom, non-active player's on top (resolves first)
        combatTriggerService.reorderTriggersAPNAP(gameData, stackSizeBeforeBlockerTriggers, activeId);

        log.info("Game {} - {} declares {} blockers", gameData.id, playerName, blockerAssignments.size());
        for (BlockerAssignment assignment : blockerAssignments) {
            Permanent blocker = defenderBattlefield.get(assignment.blockerIndex());
            Permanent attacker = attackerBattlefield.get(assignment.attackerIndex());
            int bp = gameQueryService.getEffectivePower(gameData, blocker);
            int bt = gameQueryService.getEffectiveToughness(gameData, blocker);
            List<String> kws = new ArrayList<>();
            for (Keyword kw : List.of(Keyword.FIRST_STRIKE, Keyword.DOUBLE_STRIKE, Keyword.DEATHTOUCH,
                    Keyword.FLYING, Keyword.REACH, Keyword.INDESTRUCTIBLE)) {
                if (gameQueryService.hasKeyword(gameData, blocker, kw)) kws.add(kw.name().toLowerCase());
            }
            log.info("Game {} -   Blocker [{}]: {} {}/{}{} blocks [{}]: {}", gameData.id,
                    assignment.blockerIndex(), blocker.getCard().getName(), bp, bt,
                    kws.isEmpty() ? "" : " (" + String.join(", ", kws) + ")",
                    assignment.attackerIndex(), attacker.getCard().getName());
        }

        return CombatResult.AUTO_PASS_ONLY;
    }

    /**
     * A resolving effect makes {@code blocker} block {@code attacker}, and so every other creature of the attacker's
     * band (CR 702.22h), and collects the triggers of the blocks it wasn't already making. The effect has already
     * checked the legality of the pair and pays no costs of a declaration.
     */
    public void applyBlockFromEffect(GameData gameData, Permanent blocker, Permanent attacker) {
        UUID defenderId = gameData.findControllerOf(blocker);
        UUID activeId = gameData.findControllerOf(attacker);
        if (defenderId == null || activeId == null) {
            return;
        }
        boolean blockerWasBlocking = blocker.isBlocking();
        blocker.setBlockedThisTurn(true);
        addBlocks(gameData, BlockEvent.Kind.EFFECT, blocker, defenderId, attacker, activeId, blockerWasBlocking);
    }

    /**
     * {@code blocker} blocks {@code attacker} and the rest of its band (CR 702.22h), each block that it isn't already
     * making a part of one event of {@code kind}, whose triggers and the flanking abilities of the attackers it
     * collects in APNAP order (CR 603.3b). The added blocks bypass the legality of blocks.
     */
    private void addBlocks(GameData gameData, BlockEvent.Kind kind, Permanent blocker, UUID defenderId,
                           Permanent attacker, UUID activeId, boolean blockerWasBlocking) {
        List<Permanent> attackers = withBand(gameData, attacker, activeId).stream()
                .filter(member -> !blocker.getBlockingTargetIds().contains(member.getId()))
                .toList();
        if (attackers.isEmpty()) {
            return;
        }
        // An attacker that was already blocked doesn't become blocked again (CR 509.3c).
        List<UUID> newlyBlockedIds = attackers.stream().filter(member -> !isBlocked(gameData, member))
                .map(Permanent::getId).toList();
        blocker.setBlocking(true);
        for (Permanent blocked : attackers) {
            blocker.addBlockingTargetId(blocked.getId());
            blocked.setBlockedWithoutBlockers(false);
            recordCombatOpponents(gameData, blocker, blocked);
        }

        int stackSizeBeforeTriggers = gameData.stack.size();
        emitBlockEvent(gameData, kind, activeId, defenderId,
                attackers.stream().map(blocked -> block(gameData, blocker, blocked)).toList(),
                newlyBlockedIds, List.of(), !newlyBlockedIds.isEmpty(), blockerWasBlocking);
        // An attacker becomes blocked by each creature that blocks it, an entering one too (CR 509.3d, 702.25a).
        for (Permanent blocked : attackers) {
            if (gameQueryService.hasKeyword(gameData, blocked, Keyword.FLANKING)
                    && !gameQueryService.hasKeyword(gameData, blocker, Keyword.FLANKING)) {
                putFlankingAbilities(gameData, activeId, blocked, blocker);
            }
        }
        combatTriggerService.reorderTriggersAPNAP(gameData, stackSizeBeforeTriggers, gameData.activePlayerId);
    }

    /** {@code attacker}, then every other attacking creature in its band. */
    private static List<Permanent> withBand(GameData gameData, Permanent attacker, UUID attackerControllerId) {
        List<Permanent> members = new ArrayList<>();
        members.add(attacker);
        if (attacker.getBandId() != null) {
            for (Permanent other : gameData.playerBattlefields.getOrDefault(attackerControllerId, List.of())) {
                if (other != attacker && other.isAttacking() && attacker.getBandId().equals(other.getBandId())) {
                    members.add(other);
                }
            }
        }
        return members;
    }

    private boolean isBlocked(GameData gameData, Permanent attacker) {
        return attacker.isBlockedWithoutBlockers() || gameQueryService.isBlockedByAnyCreature(gameData, attacker);
    }

    /**
     * Whether {@code playerId}'s creatures can block {@code attacker}: it attacks that player, a planeswalker they
     * control or a battle they protect (CR 509.1a), or a planeswalker or battle that has left the battlefield, after
     * which it may still be blocked (CR 506.4c).
     */
    public boolean isDefendingPlayerFor(GameData gameData, UUID playerId, Permanent attacker) {
        if (playerId == null) {
            return false;
        }
        UUID defendingPlayerId = gameQueryService.defendingPlayerOfAttackTarget(gameData, attacker.getAttackTarget());
        return defendingPlayerId != null ? playerId.equals(defendingPlayerId)
                : !playerId.equals(gameQueryService.findPermanentController(gameData, attacker.getId()));
    }

    /** Emits the block {@link BlockEvent} as an occurrence of its own, which the trigger pipeline matches at once. */
    private static void emitBlockEvent(GameData gameData, BlockEvent.Kind kind, UUID attackingPlayerId,
                                       UUID defendingPlayerId, List<BlockEvent.Block> blocks,
                                       List<UUID> blockedAttackerIds, List<UUID> unblockedAttackerIds,
                                       boolean newlyBlocked, boolean blockerWasBlocking) {
        BlockEvent event = new BlockEvent(kind, attackingPlayerId, defendingPlayerId, blocks, blockedAttackerIds,
                unblockedAttackerIds, newlyBlocked, blockerWasBlocking);
        gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(event));
    }

    /**
     * Each flanking ability of {@code attacker} for its block by {@code blocker}, a creature without flanking: "Whenever
     * this creature becomes blocked by a creature without flanking, the blocking creature gets -1/-1 until end of turn"
     * (CR 702.25a), each instance its own object (CR 702.25b), through the stack door. The blocking creature is the
     * entry's non-targeting "that creature".
     */
    private void putFlankingAbilities(GameData gameData, UUID activeId, Permanent attacker, Permanent blocker) {
        for (int instance = 0; instance < gameQueryService.flankingInstances(gameData, attacker); instance++) {
            boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                    FLANKING_ABILITY, attacker.getCard(), attacker, activeId,
                    FaceDownVisibility.ref(gameData, attacker).renderPublic() + "'s flanking trigger",
                    ConditionContext.forPermanent(attacker, activeId), entry -> {
                        entry.setTargetId(blocker.getId());
                        entry.setNonTargeting(true);
                    }));
            if (triggered) {
                gameLogService.append(gameData, GameLog.cardThen(attacker.getCard(), "'s flanking triggers."));
            }
        }
    }

    /**
     * Captures all finalized blocker legality metadata (must-be-blocked, menace, and
     * per-blocker must-block requirements) in the pending domain interaction.
     */
    private PendingInteraction.BlockerDeclaration buildBlockerDeclaration(
            GameData gameData,
            List<Integer> blockable,
            List<Integer> attackerIndices,
            UUID defenderId,
            UUID activeId,
            UUID chooserId) {
        List<Permanent> attackerBattlefield = gameData.playerBattlefields.get(activeId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);

        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, defenderBattlefield);
        Map<Integer, List<Integer>> legalPairs = computeLegalBlockPairs(gameData, blockContext, blockable, attackerIndices, defenderId, activeId);

        // Compute "must be blocked if able" attacker indices
        List<Integer> mustBeBlockedIndices = new ArrayList<>();
        for (int idx : attackerIndices) {
            Permanent attacker = attackerBattlefield.get(idx);
            if (mustBeBlockedIfAble(gameData, attacker)) {
                mustBeBlockedIndices.add(idx);
            }
        }

        // Compute menace attacker indices
        List<Integer> menaceIndices = new ArrayList<>();
        for (int idx : attackerIndices) {
            Permanent attacker = attackerBattlefield.get(idx);
            if (gameQueryService.hasKeyword(gameData, attacker, Keyword.MENACE)) {
                menaceIndices.add(idx);
            }
        }

        // Compute per-blocker must-block requirements (Provoke, MustBlockSource, etc.)
        Map<Integer, List<Integer>> mustBlockReqs = new LinkedHashMap<>();
        for (int blockerIdx : blockable) {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            Set<UUID> requiredBlockSourceIds = gameData.requiredBlockSourceIds(blocker.getId());
            if (requiredBlockSourceIds.isEmpty()) continue;
            List<Integer> requiredAttackerIndices = new ArrayList<>();
            for (UUID mustBlockId : requiredBlockSourceIds) {
                for (int atkIdx : attackerIndices) {
                    Permanent attacker = attackerBattlefield.get(atkIdx);
                    if (attacker.getId().equals(mustBlockId)
                            && blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
                        requiredAttackerIndices.add(atkIdx);
                    }
                }
            }
            if (!requiredAttackerIndices.isEmpty()) {
                mustBlockReqs.put(blockerIdx, requiredAttackerIndices);
            }
        }

        return new PendingInteraction.BlockerDeclaration(
                defenderId, blockable, attackerIndices, legalPairs,
                mustBeBlockedIndices, menaceIndices, mustBlockReqs, chooserId);
    }

    /**
     * Returns the player who declares this combat's blocks: the defending player, unless a
     * "you choose which creatures block this combat" effect (Melee) is in force, in which case the
     * most recently registered chooser takes over.
     */
    private UUID blockerDeclarationChooser(GameData gameData, UUID defenderId) {
        if (hasGlobalBlockerDeclarationControl(gameData)) {
            return gameData.activePlayerId;
        }
        var controls = gameData.declarationReplacements(DeclarationReplacementEffect.Kind.CONTROLLER_CHOOSES_BLOCKERS);
        return controls.isEmpty() ? defenderId : controls.getLast().controllerId();
    }

    private boolean hasGlobalBlockerDeclarationControl(GameData gameData) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(Collection::stream)
                .filter(permanent -> !gameQueryService.hasLostAllAbilities(gameData, permanent))
                .flatMap(permanent -> permanent.getCard().getStaticEffects().stream())
                .anyMatch(BlockerDeclarationControlEffect.class::isInstance);
    }

    /**
     * CR 702.22h: for each declared block of a band member, marks the blocker as also blocking every
     * other member of that band. These consequential blocks bypass block legality (a non-flyer can end
     * up "blocking" a flying band-mate) and are applied only after all declared blocks have been
     * validated, so they never count toward max-blocks or menace requirements.
     */
    private List<BlockerAssignment> applyBandSharedBlocking(GameData gameData,
                                                            List<Permanent> attackerBattlefield,
                                                            List<Permanent> defenderBattlefield,
                                                            List<BlockerAssignment> blockerAssignments) {
        Map<UUID, List<Integer>> bandMembers = groupAttackingBands(attackerBattlefield);
        if (bandMembers.isEmpty()) {
            return blockerAssignments;
        }
        List<BlockerAssignment> effectiveAssignments = new ArrayList<>(blockerAssignments);
        for (BlockerAssignment assignment : blockerAssignments) {
            Permanent attacker = attackerBattlefield.get(assignment.attackerIndex());
            UUID bandId = attacker.getBandId();
            if (bandId == null) {
                continue;
            }
            Permanent blocker = defenderBattlefield.get(assignment.blockerIndex());
            for (int memberIdx : bandMembers.getOrDefault(bandId, List.of())) {
                if (memberIdx == assignment.attackerIndex()) {
                    continue;
                }
                Permanent member = attackerBattlefield.get(memberIdx);
                if (!blocker.getBlockingTargetIds().contains(member.getId())) {
                    blocker.setBlocking(true);
                    blocker.addBlockingTargetId(member.getId());
                    member.setBlockedOrWasBlockedSinceLastUpkeep(true);
                    member.setAttackedOrBlockedSinceLastUpkeep(true);
                    recordCombatOpponents(gameData, blocker, member);
                    effectiveAssignments.add(new BlockerAssignment(
                            assignment.blockerIndex(), memberIdx));
                }
            }
        }
        return effectiveAssignments;
    }

    /**
     * CR 702.22h: expands {@code blockedAttackerIndices} to include every band-mate of an already
     * blocked attacker, since blocking one member of a band blocks the whole band.
     */
    private void addBandMatesOfBlockedAttackers(List<Permanent> attackerBattlefield,
                                                Set<Integer> blockedAttackerIndices) {
        Map<UUID, List<Integer>> bandMembers = groupAttackingBands(attackerBattlefield);
        if (bandMembers.isEmpty()) {
            return;
        }
        Set<Integer> additions = new LinkedHashSet<>();
        for (int idx : blockedAttackerIndices) {
            if (idx < 0 || idx >= attackerBattlefield.size()) {
                continue;
            }
            UUID bandId = attackerBattlefield.get(idx).getBandId();
            if (bandId != null) {
                additions.addAll(bandMembers.getOrDefault(bandId, List.of()));
            }
        }
        blockedAttackerIndices.addAll(additions);
    }

    /** Groups the currently attacking creatures by their band id (CR 702.22). */
    private Map<UUID, List<Integer>> groupAttackingBands(List<Permanent> attackerBattlefield) {
        Map<UUID, List<Integer>> bandMembers = new HashMap<>();
        for (int i = 0; i < attackerBattlefield.size(); i++) {
            Permanent atk = attackerBattlefield.get(i);
            if (atk.isAttacking() && atk.getBandId() != null) {
                bandMembers.computeIfAbsent(atk.getBandId(), k -> new ArrayList<>()).add(i);
            }
        }
        return bandMembers;
    }

    /**
     * {@code entered} entered the battlefield blocking {@code attacker}, and so blocks the rest of its band as well
     * (CR 702.22h). It isn't a blocking creature if the attacker is no longer attacking or its controller isn't a
     * defending player for it (CR 509.4a).
     */
    public void markTokenAsBlocking(GameData gameData, Permanent entered, Permanent attacker) {
        if (entered == null || attacker == null || !attacker.isAttacking()) {
            return;
        }
        UUID defenderId = gameData.findControllerOf(entered);
        UUID attackerControllerId = gameData.findControllerOf(attacker);
        if (attackerControllerId == null || !isDefendingPlayerFor(gameData, defenderId, attacker)) {
            return;
        }
        addBlocks(gameData, BlockEvent.Kind.ENTERED_BLOCKING, entered, defenderId, attacker, attackerControllerId,
                false);
    }

    /**
     * Makes an attacking creature, and with it its whole band (CR 702.22i), blocked without adding a creature that
     * blocks it. "Becomes blocked" abilities trigger for each that wasn't blocked yet, but not those that name a
     * blocker, as there is none (CR 509.1h, 509.3d, e.g. Dazzling Beauty).
     */
    public void makeAttackingCreatureBlockedWithoutBlockers(GameData gameData, Permanent attacker) {
        if (attacker == null || !attacker.isAttacking() || isBlocked(gameData, attacker)) {
            return;
        }
        List<Permanent> newlyBlocked = withBand(gameData, attacker, gameData.findControllerOf(attacker)).stream()
                .filter(member -> !isBlocked(gameData, member))
                .toList();
        for (Permanent blocked : newlyBlocked) {
            blocked.setBlockedWithoutBlockers(true);
            gameLogService.append(gameData, GameLog.cardThen(blocked.getCard(), " becomes blocked."));
            log.info("Game {} - {} becomes blocked with no blockers", gameData.id, blocked.getCard().getName());
        }
        emitBlockEvent(gameData, BlockEvent.Kind.WITHOUT_BLOCKERS, gameData.activePlayerId, null, List.of(),
                newlyBlocked.stream().map(Permanent::getId).toList(), List.of(), true, false);
    }

    public int getMaxBlocksForCreature(GameData gameData, Permanent creature, List<Permanent> battlefield) {
        // Check for "can block any number of creatures" on the creature itself
        if (gameQueryService.hasActiveStaticEffect(gameData, creature, CanBlockAnyNumberOfCreaturesEffect.class)) {
            return Integer.MAX_VALUE;
        }
        if (gameQueryService.hasAuraWithEffect(gameData, creature, CanBlockAnyNumberOfCreaturesEffect.class)) {
            return Integer.MAX_VALUE;
        }

        // One-shot "can block an additional creature this turn" grants (e.g. Act of Heroism).
        int additionalBlocks = gameData.additionalBlocksThisTurn(creature.getId());
        if (additionalBlocks == Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        List<Permanent> allPermanents = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .toList();
        for (Permanent p : allPermanents) {
            if (gameQueryService.hasLostAllAbilities(gameData, p)) {
                continue;
            }
            for (CardEffect effect : gameQueryService.asTextChanged(gameData, p, p.getCard().getStaticEffects())) {
                CardEffect effectiveEffect = staticEffectConditionResolver.resolve(gameData, p,
                        gameQueryService.findPermanentController(gameData, p.getId()), effect);
                if (effectiveEffect == null) {
                    continue;
                }
                if (effectiveEffect instanceof GrantAdditionalBlockEffect e) {
                    boolean isAttachable = p.getCard().getSubtypes().contains(CardSubtype.EQUIPMENT)
                            || p.getCard().isAura();
                    // An attached Equipment or Aura works from any battlefield, since its controller
                    // is separate from the equipped creature's controller; other sources only count
                    // while they are on the defender's battlefield.
                    if (!isAttachable && !battlefield.contains(p)) {
                        continue;
                    }
                    if (e.controlledFilter() != null) {
                        // Grant applies to each of the source controller's permanents matching the filter.
                        FilterContext ctx = FilterContext.of(gameData)
                                .withSourceCardId(p.getCard().getId())
                                .withSourceControllerId(gameQueryService.findPermanentController(gameData, p.getId()));
                        if (predicateEvaluationService.matchesPermanentPredicate(creature, e.controlledFilter(), ctx)) {
                            additionalBlocks += e.additionalBlocks();
                        }
                        continue;
                    }
                    if (isAttachable) {
                        if (creature.getId().equals(p.getAttachedTo())) {
                            additionalBlocks += e.additionalBlocks();
                        }
                    } else if (p.getCard().hasType(CardType.CREATURE)) {
                        // Creature with "can block an additional creature" — self-only
                        if (p.getId().equals(creature.getId())) {
                            additionalBlocks += e.additionalBlocks();
                        }
                    } else {
                        // Non-creature, non-attachable (e.g. enchantment) — global effect
                        additionalBlocks += e.additionalBlocks();
                    }
                } else if (effectiveEffect instanceof GrantAdditionalBlockPerEquipmentEffect
                        && p.getId().equals(creature.getId())) {
                    // Equipment counts while attached to the creature, whichever player controls it.
                    for (List<Permanent> controlledPermanents : gameData.playerBattlefields.values()) {
                        for (Permanent eq : controlledPermanents) {
                            if (creature.getId().equals(eq.getAttachedTo())
                                    && gameQueryService.hasEffectiveSubtype(gameData, eq, CardSubtype.EQUIPMENT)) {
                                additionalBlocks++;
                            }
                        }
                    }
                }
            }
        }
        return 1 + additionalBlocks;
    }

    /**
     * Upper bound on the flows one blocking-requirement search solves; past it the search logs a warning and settles
     * for what it found.
     */
    private static final int BRANCHING_FLOW_BUDGET = 10_000;

    /**
     * CR 509.1b: why {@code blockerAssignments} are illegal, empty when they disobey no restriction. The restrictions
     * are a creature that can't block, can't block that attacker or blocks more attackers than it may, how many creatures may block or block one attacker,
     * menace and "can't be blocked except by N or more creatures", "can't block alone", "can't block unless a creature
     * with greater power (or N other creatures) also blocks", and "can't be blocked unless all creatures defending
     * player controls block it".
     */
    private Optional<GameText> checkBlockRestrictions(GameData gameData, BlockLegalityContext blockContext,
                                                      List<Permanent> attackerBattlefield, List<Permanent> defenderBattlefield,
                                                      List<Integer> blockable, List<BlockerAssignment> blockerAssignments) {
        Map<Integer, Integer> blockerUsageCount = new HashMap<>();
        Set<String> blockerAttackerPairs = new HashSet<>();
        Map<Integer, Integer> blockersPerAttacker = new HashMap<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            int blockerIdx = assignment.blockerIndex();
            int attackerIdx = assignment.attackerIndex();

            if (!blockable.contains(blockerIdx)) {
                if (blockerIdx >= 0 && blockerIdx < defenderBattlefield.size()
                        && attackerIdx >= 0 && attackerIdx < attackerBattlefield.size()
                        && blockLegalityService.cantBlockAnyCreature(blockContext, defenderBattlefield.get(blockerIdx))) {
                    // A board-wide "can't block" names itself, as it does against each attacker.
                    Optional<GameText> boardWide = blockLegalityService.getBlockingIllegalityReason(blockContext,
                            defenderBattlefield.get(blockerIdx), attackerBattlefield.get(attackerIdx));
                    if (boardWide.isPresent()) {
                        return boardWide;
                    }
                }
                if (blockerIdx >= 0 && blockerIdx < defenderBattlefield.size()) {
                    // A lone creature that can't block alone is left out of the blockable set: its restriction names it.
                    if (blockerAssignments.stream().allMatch(other -> other.blockerIndex() == blockerIdx)) {
                        Optional<GameText> refusal =
                                checkCompanionsAlsoBlock(gameData, defenderBattlefield, blockerAssignments);
                        if (refusal.isPresent()) {
                            return refusal;
                        }
                    }
                    return Optional.of(GameText.builder().text("Invalid blocker index: " + blockerIdx + " (")
                            .ref(FaceDownVisibility.ref(gameData, defenderBattlefield.get(blockerIdx)))
                            .text(" can't block)").build());
                }
                return Optional.of(GameText.plain("Invalid blocker index: " + blockerIdx));
            }
            int usageCount = blockerUsageCount.merge(blockerIdx, 1, Integer::sum);
            int maxBlocks = getMaxBlocksForCreature(gameData, defenderBattlefield.get(blockerIdx), defenderBattlefield);
            if (usageCount > maxBlocks) {
                return Optional.of(GameText.plain("Blocker " + blockerIdx + " assigned too many times"));
            }
            if (!blockerAttackerPairs.add(blockerIdx + ":" + attackerIdx)) {
                return Optional.of(GameText.plain("Duplicate blocker-attacker pair: " + blockerIdx + " -> " + attackerIdx));
            }
            if (attackerIdx < 0 || attackerIdx >= attackerBattlefield.size() || !attackerBattlefield.get(attackerIdx).isAttacking()) {
                return Optional.of(GameText.plain("Invalid attacker index: " + attackerIdx));
            }

            Permanent attacker = attackerBattlefield.get(attackerIdx);
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            Optional<GameText> illegalPair = blockLegalityService.getBlockingIllegalityReason(blockContext, blocker,
                    attacker);
            if (illegalPair.isPresent()) {
                return illegalPair;
            }

            blockersPerAttacker.merge(attackerIdx, 1, Integer::sum);
        }
        int maximumBlockers = CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                controllerIdOf(gameData, defenderBattlefield));
        if (blockerUsageCount.size() > maximumBlockers) {
            return Optional.of(GameText.plain("No more than " + maximumBlockers
                    + " distinct creature" + (maximumBlockers == 1 ? "" : "s")
                    + " can block each combat"));
        }
        for (var entry : blockersPerAttacker.entrySet()) {
            int attackerIdx = entry.getKey();
            int blockerCount = entry.getValue();
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            if (gameQueryService.hasKeyword(gameData, attacker, Keyword.MENACE) && blockerCount == 1) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, attacker),
                        " can't be blocked except by two or more creatures"));
            }
            int maxBlockers = maxBlockersOn(gameData, attacker);
            if (blockerCount > maxBlockers) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, attacker),
                        " can't be blocked by more than " + maxBlockers
                        + " creature" + (maxBlockers == 1 ? "" : "s")));
            }
            int minBlockers = gameQueryService.getMinBlockersRequired(gameData, attacker);
            if (blockerCount < minBlockers) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, attacker),
                        " can't be blocked except by " + minBlockers + " or more creatures"));
            }
        }

        // CR 509.1b: "can't block alone", "can't block unless [N other creatures, a creature with greater power] also
        // block" (Okk, Orcish Conscripts)
        Optional<GameText> refusal = checkCompanionsAlsoBlock(gameData, defenderBattlefield, blockerAssignments);
        if (refusal.isPresent()) {
            return refusal;
        }

        return checkAllDefendingCreaturesMustBlockRequirements(
                gameData, blockContext, attackerBattlefield, defenderBattlefield, blockerAssignments);
    }

    /**
     * How many creatures may block {@code attacker} (CR 509.1b). A "blocks/is blocked by exactly one if able"
     * requirement is not obeyed by blocking with one creature when menace forbids it (CR 509.1c), so the cap its own
     * static implies does not apply then.
     */
    private int maxBlockersOn(GameData gameData, Permanent attacker) {
        boolean exactlyOneRequirementUnobeyable = gameQueryService.hasKeyword(gameData, attacker, Keyword.MENACE)
                && gameQueryService.hasActiveStaticEffect(gameData, attacker, MustBeBlockedIfAbleEffect.class,
                        requirement -> requirement.blockerFilter() == null);
        return exactlyOneRequirementUnobeyable
                ? gameQueryService.getMaxBlockersAllowedIgnoringOwnStatics(gameData, attacker)
                : gameQueryService.getMaxBlockersAllowed(gameData, attacker);
    }

    /**
     * CR 509.1c: why {@code blockerAssignments} are illegal, obeying fewer blocking requirements than
     * some declaration that disobeys no restriction and needs no cost to block could obey; empty otherwise. Each kind of requirement first checks the
     * declaration against the most of its own kind that could be obeyed; only when one says too few does a search
     * over the declarations weigh every kind together under the restrictions (how many creatures may block, for one),
     * and the declaration stands when no declaration obeys more of them in all. Every check only reads the game, so
     * they share one query scope.
     */
    private Optional<GameText> checkBlockRequirements(GameData gameData, BlockLegalityContext blockContext,
                                                      List<Permanent> attackerBattlefield, List<Permanent> defenderBattlefield,
                                                      List<Integer> blockable, List<BlockerAssignment> blockerAssignments) {
        return gameQueryService.withQueryScope(gameData, () -> checkBlockRequirementsInScope(gameData, blockContext,
                attackerBattlefield, defenderBattlefield, blockable, blockerAssignments));
    }

    private Optional<GameText> checkBlockRequirementsInScope(GameData gameData, BlockLegalityContext blockContext,
                                                             List<Permanent> attackerBattlefield,
                                                             List<Permanent> defenderBattlefield, List<Integer> blockable,
                                                             List<BlockerAssignment> blockerAssignments) {
        Optional<GameText> tooFewObeyed = checkEachBlockRequirement(gameData, blockContext, attackerBattlefield,
                defenderBattlefield, blockable, blockerAssignments);
        if (tooFewObeyed.isEmpty()) {
            return Optional.empty();
        }
        int obeyed = obeyedBlockRequirements(gameData, attackerBattlefield, defenderBattlefield, blockerAssignments);
        return new BlockRequirementSearch(gameData, blockContext, attackerBattlefield, defenderBattlefield,
                blockable, obeyed).findsMore() ? tooFewObeyed : Optional.empty();
    }

    /** The first kind of requirement {@code blockerAssignments} obey fewer of than the most of that kind possible. */
    private Optional<GameText> checkEachBlockRequirement(GameData gameData, BlockLegalityContext blockContext,
                                                         List<Permanent> attackerBattlefield,
                                                         List<Permanent> defenderBattlefield, List<Integer> blockable,
                                                         List<BlockerAssignment> blockerAssignments) {
        Optional<GameText> refusal =
                checkMaximumBlockRequirements(gameData, blockContext, attackerBattlefield, defenderBattlefield,
                blockable, blockerAssignments);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkPerCreatureMustBlockRequirements(gameData, blockContext, attackerBattlefield, defenderBattlefield,
                blockable, blockerAssignments);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkMustBeBlockedIfAbleRequirements(gameData, blockContext, attackerBattlefield, defenderBattlefield,
                blockable, blockerAssignments);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkMustBeBlockedByMatchingCreatureIfAbleRequirements(
                gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable, blockerAssignments);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkMustBlockIfAbleRequirements(gameData, blockContext, attackerBattlefield, defenderBattlefield,
                blockable, blockerAssignments);
        if (refusal.isPresent()) {
            return refusal;
        }
        return checkMustBlockEachAttackingCreatureRequirements(
                gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable, blockerAssignments);
    }

    /**
     * The number of blocking requirements {@code blockerAssignments} obey: each block of an attacker its blocker must
     * block (Lure and the like, one per requirement; provoke and "blocks target creature"; "blocks each attacking
     * creature"), each blocker that must block if able, each attacker that must be blocked if able and blocked, and each
     * "must be blocked by a [quality] creature if able" met.
     */
    private int obeyedBlockRequirements(GameData gameData, List<Permanent> attackerBattlefield,
                                        List<Permanent> defenderBattlefield,
                                        List<BlockerAssignment> blockerAssignments) {
        int obeyed = 0;
        Set<Integer> blockers = new HashSet<>();
        Set<Integer> blockedAttackers = new HashSet<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            obeyed += pairRequirementCount(gameData, defenderBattlefield.get(assignment.blockerIndex()),
                    attackerBattlefield.get(assignment.attackerIndex()));
            blockers.add(assignment.blockerIndex());
            blockedAttackers.add(assignment.attackerIndex());
        }
        for (int blockerIdx : blockers) {
            if (mustBlockIfAble(gameData, defenderBattlefield.get(blockerIdx))) {
                obeyed++;
            }
        }
        for (int attackerIdx : blockedAttackers) {
            if (mustBeBlockedIfAble(gameData, attackerBattlefield.get(attackerIdx))) {
                obeyed++;
            }
        }
        for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            if (!attacker.isAttacking()) continue;
            int currentAttackerIdx = attackerIdx;
            for (MustBeBlockedIfAbleEffect requirement
                    : gameQueryService.mustBeBlockedByMatchingCreatureRequirements(gameData, attacker)) {
                if (blockerAssignments.stream()
                        .filter(assignment -> assignment.attackerIndex() == currentAttackerIdx)
                        .map(assignment -> defenderBattlefield.get(assignment.blockerIndex()))
                        .anyMatch(blocker -> predicateEvaluationService.matchesPermanentPredicate(
                                gameData, blocker, requirement.blockerFilter()))) {
                    obeyed++;
                }
            }
        }
        return obeyed;
    }

    /**
     * The blocking requirements {@code blocker} blocking {@code attacker} obeys on its own: the attacker's Lure-like
     * requirements on it, each effect that makes it block the attacker (provoke, "target creature blocks it"), and its
     * "blocks each attacking creature if able".
     */
    private int pairRequirementCount(GameData gameData, Permanent blocker, Permanent attacker) {
        int count = gameQueryService.isRequiredToBlockByLure(gameData, attacker, blocker)
                ? gameQueryService.lureRequirementCount(gameData, attacker, blocker) : 0;
        count += gameData.requiredBlockSourceCounts(blocker.getId()).getOrDefault(attacker.getId(), 0);
        if (gameData.hasFloatingEffectOnPermanent(blocker.getId(), MustBlockEachAttackingCreatureThisTurnEffect.class)) {
            count++;
        }
        return count;
    }

    private boolean mustBeBlockedIfAble(GameData gameData, Permanent attacker) {
        return gameQueryService.mustBeBlockedIfAble(gameData, attacker);
    }

    /**
     * Decides for {@link #checkBlockRequirements} and {@link #requirementObeyingDeclaration} whether a declaration of
     * blockers that disobeys no restriction and needs no cost to block obeys more blocking requirements than
     * {@code toBeat} (CR 509.1c), and finds one. A maximum-gain flow ({@link #flowGain}) weighs every requirement under
     * the restrictions a flow can express — which creatures can block which attackers, how many attackers each blocks,
     * how many creatures may block each attacker and, counting each creature's first block, how many creatures may
     * block — so it obeys at least as many requirements as any declaration; when even it obeys no more than
     * {@code toBeat}, nothing does.
     *
     * <p>Branch and bound ({@link #branch}) meets the rest. Menace and "can't be blocked except by N or more creatures":
     * an attacker the flow gives too few blockers is left unblocked or given at least its minimum. "Can't be blocked
     * unless all creatures defending player controls block it": such an attacker is left unblocked or given them all as
     * its minimum. "Can't block alone" and "can't block unless [N other creatures, a creature with greater power] also
     * block": a creature the flow has block without its companions is made to block or kept from blocking, and once it
     * must block, so is one of the companions the flow leaves out. A creature the flow has block without counting toward
     * how many creatures may block is made to block or kept from blocking while more creatures block than may. And as
     * the flow counts "must be blocked by a [quality] creature" once per matching blocker, an attacker with several such
     * requirements that the flow counts high has a matching blocker made to block it, so the requirements it meets are
     * counted once, or kept from blocking it. A branch whose flow meets every restriction has that flow's blocks as its
     * best declaration. The branching stops after {@link #BRANCHING_FLOW_BUDGET} flows, logging a warning, and settles
     * for what it found by then.
     */
    private final class BlockRequirementSearch {

        private final GameData gameData;
        private final BlockLegalityContext blockContext;
        private final List<Permanent> attackerBattlefield;
        private final List<Permanent> defenderBattlefield;
        private final List<Integer> blockable;
        private final int toBeat;
        private final List<Integer> blockers = new ArrayList<>();
        private final List<BlockOptions> options = new ArrayList<>();
        private final List<Boolean> mustBlock = new ArrayList<>();
        private final List<Map<Integer, Integer>> pairCounts = new ArrayList<>();
        private final List<Map<Integer, boolean[]>> matchedRequirements = new ArrayList<>();
        private final boolean[] mustBeBlocked;
        private final int[] matchingRequirementCounts;
        private final int[] attackerCaps;
        private final int[] minimumBlockers;
        private final int maximumBlockers;
        private final int bonus;
        private final List<List<CantAttackOrBlockAloneEffect>> companionRestrictions = new ArrayList<>();
        private final List<List<boolean[]>> companions = new ArrayList<>();
        /**
         * Per attacker that can't be blocked unless all creatures defending player controls block it, how many those
         * are, or -1 when one of them can't block it in a declaration without costs; 0 for every other attacker.
         */
        private final int[] allMustBlock;
        /**
         * The creatures the last flow that listed its blocks had block without a first block through the cap on how
         * many creatures may block, so without counting toward it.
         */
        private final boolean[] uncountedBlockers;
        private int flows;
        private boolean found;
        private List<BlockerAssignment> declaration = List.of();

        /** The attackers a creature can block without a cost, and how many of them it may block at once. */
        private record BlockOptions(List<Integer> attackers, int maxBlocks) {
        }

        /**
         * One branch's choices: each attacker blocked by at least {@code atLeast} creatures (0 for no minimum) or
         * {@code unblocked}; each creature by position made to block (1), kept from blocking (-1) or left free
         * ({@code blockerChoice}); and each creature by position made to block an attacker (1), kept from blocking it
         * (-1) or left free ({@code pairChoice}, by position then attacker index).
         */
        private record Choices(int[] atLeast, boolean[] unblocked, int[] blockerChoice, int[][] pairChoice) {
        }

        private BlockRequirementSearch(GameData gameData, BlockLegalityContext blockContext,
                                       List<Permanent> attackerBattlefield, List<Permanent> defenderBattlefield,
                                       List<Integer> blockable, int toBeat) {
            this.gameData = gameData;
            this.blockContext = blockContext;
            this.attackerBattlefield = attackerBattlefield;
            this.defenderBattlefield = defenderBattlefield;
            this.blockable = blockable;
            this.toBeat = toBeat;
            this.mustBeBlocked = new boolean[attackerBattlefield.size()];
            this.matchingRequirementCounts = new int[attackerBattlefield.size()];
            this.attackerCaps = new int[attackerBattlefield.size()];
            this.minimumBlockers = new int[attackerBattlefield.size()];
            List<Integer> attackers = new ArrayList<>();
            List<List<MustBeBlockedIfAbleEffect>> matchingRequirements = new ArrayList<>();
            int obeyable = 1;
            for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
                Permanent attacker = attackerBattlefield.get(attackerIdx);
                List<MustBeBlockedIfAbleEffect> requirements = List.of();
                if (attacker.isAttacking()) {
                    attackers.add(attackerIdx);
                    mustBeBlocked[attackerIdx] = mustBeBlockedIfAble(gameData, attacker);
                    requirements = gameQueryService.mustBeBlockedByMatchingCreatureRequirements(gameData, attacker);
                    obeyable += (mustBeBlocked[attackerIdx] ? 1 : 0) + requirements.size();
                    matchingRequirementCounts[attackerIdx] = requirements.size();
                    attackerCaps[attackerIdx] = Math.min(MaxGainFlow.UNBOUNDED, maxBlockersOn(gameData, attacker));
                    minimumBlockers[attackerIdx] = gameQueryService.getMinBlockersRequired(gameData, attacker);
                }
                matchingRequirements.add(requirements);
            }
            for (int blockerIdx : blockable) {
                Permanent blocker = defenderBattlefield.get(blockerIdx);
                if (combatCostPaymentService.hasBlockCost(gameData, blocker)
                        || gameQueryService.getGlobalBlockManaTax(gameData, blocker) > 0) {
                    continue;
                }
                List<Integer> blockableAttackers = new ArrayList<>();
                Map<Integer, Integer> counts = new HashMap<>();
                Map<Integer, boolean[]> matched = new HashMap<>();
                for (int attackerIdx : attackers) {
                    Permanent attacker = attackerBattlefield.get(attackerIdx);
                    if (blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)
                            && gameQueryService.getBlockManaTax(gameData, blocker, attacker) == 0
                            && gameQueryService.getGlobalBlockLifeTax(gameData, blocker, attacker) == 0) {
                        blockableAttackers.add(attackerIdx);
                        counts.put(attackerIdx, pairRequirementCount(gameData, blocker, attacker));
                        List<MustBeBlockedIfAbleEffect> requirements = matchingRequirements.get(attackerIdx);
                        boolean[] matches = new boolean[requirements.size()];
                        for (int r = 0; r < requirements.size(); r++) {
                            matches[r] = predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, blocker, requirements.get(r).blockerFilter());
                        }
                        matched.put(attackerIdx, matches);
                    }
                }
                if (blockableAttackers.isEmpty()) {
                    continue;
                }
                boolean blockerMustBlock = mustBlockIfAble(gameData, blocker);
                blockers.add(blockerIdx);
                options.add(new BlockOptions(blockableAttackers,
                        Math.min(getMaxBlocksForCreature(gameData, blocker, defenderBattlefield),
                                blockableAttackers.size())));
                mustBlock.add(blockerMustBlock);
                pairCounts.add(counts);
                matchedRequirements.add(matched);
                obeyable += (blockerMustBlock ? 1 : 0) + counts.values().stream().mapToInt(Integer::intValue).sum();
            }
            this.bonus = obeyable;
            this.maximumBlockers = CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                    controllerIdOf(gameData, defenderBattlefield));
            for (int p = 0; p < blockers.size(); p++) {
                Permanent blocker = defenderBattlefield.get(blockers.get(p));
                List<CantAttackOrBlockAloneEffect> restrictions =
                        combatCompanionRestrictions.restrictions(gameData, blocker, false);
                List<boolean[]> companionsOf = new ArrayList<>();
                for (CantAttackOrBlockAloneEffect restriction : restrictions) {
                    boolean[] companion = new boolean[blockers.size()];
                    for (int q = 0; q < blockers.size(); q++) {
                        companion[q] = q != p && combatCompanionRestrictions.isCompanion(gameData, blocker,
                                restriction, defenderBattlefield.get(blockers.get(q)));
                    }
                    companionsOf.add(companion);
                }
                companionRestrictions.add(restrictions);
                companions.add(companionsOf);
            }
            this.allMustBlock = new int[attackerBattlefield.size()];
            this.uncountedBlockers = new boolean[blockers.size()];
            List<Integer> defendingCreatures = new ArrayList<>();
            for (int blockerIdx = 0; blockerIdx < defenderBattlefield.size(); blockerIdx++) {
                if (gameQueryService.isCreature(gameData, defenderBattlefield.get(blockerIdx))) {
                    defendingCreatures.add(blockerIdx);
                }
            }
            for (int attackerIdx : attackers) {
                if (!blockLegalityService.requiresAllDefendingCreaturesToBlock(blockContext,
                        attackerBattlefield.get(attackerIdx))) {
                    continue;
                }
                int currentAttackerIdx = attackerIdx;
                boolean everyCreatureCanBlock = defendingCreatures.stream().allMatch(blockerIdx -> {
                    int p = blockers.indexOf(blockerIdx);
                    return p >= 0 && options.get(p).attackers().contains(currentAttackerIdx);
                });
                allMustBlock[attackerIdx] = everyCreatureCanBlock ? defendingCreatures.size() : -1;
            }
        }

        private boolean findsMore() {
            if (flowGain(null, null) <= toBeat) {
                return false;
            }
            branch(new Choices(new int[attackerBattlefield.size()], new boolean[attackerBattlefield.size()],
                    new int[blockers.size()], new int[blockers.size()][attackerBattlefield.size()]));
            if (flows > BRANCHING_FLOW_BUDGET && !found) {
                log.warn("Game {} - block requirement search gave up after {} flows without finding a declaration"
                        + " obeying more than {}", gameData.id, BRANCHING_FLOW_BUDGET, toBeat);
            }
            return found;
        }

        /**
         * One branch of the search under {@code choices}, which it changes only while it explores the branches below
         * and restores before it returns. The branch's flow bounds every declaration meeting its choices; the branch is
         * cut once that bound obeys no more than {@code toBeat}, or once its choices can't all be met. Otherwise the
         * first restriction the flow's blocks break (in the order the class describes) is branched on; when they break
         * none, they are the declaration found.
         */
        private void branch(Choices choices) {
            if (found) {
                return;
            }
            if (flows++ >= BRANCHING_FLOW_BUDGET) {
                return;
            }
            List<BlockerAssignment> flowBlocks = new ArrayList<>();
            int gain = flowGain(choices, flowBlocks);
            if (gain <= toBeat) {
                return;
            }
            int[] atLeast = choices.atLeast();
            boolean[] unblocked = choices.unblocked();
            int[] blockerChoice = choices.blockerChoice();
            int[] blockersOnAttacker = new int[attackerBattlefield.size()];
            Set<Integer> blocking = new HashSet<>();
            for (BlockerAssignment block : flowBlocks) {
                blockersOnAttacker[block.attackerIndex()]++;
                blocking.add(block.blockerIndex());
            }
            for (int attackerIdx = 0; attackerIdx < blockersOnAttacker.length; attackerIdx++) {
                if (atLeast[attackerIdx] == 0 && blockersOnAttacker[attackerIdx] > 0
                        && blockersOnAttacker[attackerIdx] < minimumBlockers[attackerIdx]) {
                    atLeast[attackerIdx] = minimumBlockers[attackerIdx];
                    branch(choices);
                    atLeast[attackerIdx] = 0;
                    unblocked[attackerIdx] = true;
                    branch(choices);
                    unblocked[attackerIdx] = false;
                    return;
                }
            }
            for (int attackerIdx = 0; attackerIdx < blockersOnAttacker.length; attackerIdx++) {
                int needed = allMustBlock[attackerIdx];
                if (needed != 0 && blockersOnAttacker[attackerIdx] > 0
                        && (needed < 0 || blockersOnAttacker[attackerIdx] < needed)) {
                    int minimum = atLeast[attackerIdx];
                    if (needed > 0) {
                        atLeast[attackerIdx] = Math.max(needed, minimumBlockers[attackerIdx]);
                        branch(choices);
                    }
                    atLeast[attackerIdx] = 0;
                    unblocked[attackerIdx] = true;
                    branch(choices);
                    unblocked[attackerIdx] = false;
                    atLeast[attackerIdx] = minimum;
                    return;
                }
            }
            for (int p = 0; p < blockers.size(); p++) {
                if (!blocking.contains(blockers.get(p))) {
                    continue;
                }
                for (int r = 0; r < companionRestrictions.get(p).size(); r++) {
                    boolean[] companion = companions.get(p).get(r);
                    int blockingCompanions = 0;
                    int leftOut = -1;
                    for (int q = 0; q < blockers.size(); q++) {
                        if (!companion[q]) continue;
                        if (blocking.contains(blockers.get(q))) {
                            blockingCompanions++;
                        } else if (blockerChoice[q] == 0 && leftOut < 0) {
                            leftOut = q;
                        }
                    }
                    if (blockingCompanions >= companionRestrictions.get(p).get(r).otherCount()) {
                        continue;
                    }
                    int choose = blockerChoice[p] == 0 ? p : leftOut;
                    if (choose < 0) {
                        return;
                    }
                    branchOnBlocker(choices, choose);
                    return;
                }
            }
            if (blocking.size() > maximumBlockers) {
                for (int p = 0; p < blockers.size(); p++) {
                    if (uncountedBlockers[p] && blockerChoice[p] == 0) {
                        branchOnBlocker(choices, p);
                        return;
                    }
                }
            }
            int obeyed = obeyedBlockRequirements(gameData, attackerBattlefield, defenderBattlefield, flowBlocks);
            if (obeyed < gain) {
                for (BlockerAssignment block : flowBlocks) {
                    int p = blockers.indexOf(block.blockerIndex());
                    int attackerIdx = block.attackerIndex();
                    if (choices.pairChoice()[p][attackerIdx] == 0
                            && matchesUncoveredRequirement(choices, p, attackerIdx)) {
                        choices.pairChoice()[p][attackerIdx] = 1;
                        branch(choices);
                        choices.pairChoice()[p][attackerIdx] = -1;
                        branch(choices);
                        choices.pairChoice()[p][attackerIdx] = 0;
                        return;
                    }
                }
            }
            if (obeyed > toBeat && allowed(flowBlocks)) {
                found = true;
                declaration = List.copyOf(flowBlocks);
            } else {
                log.warn("Game {} - block requirement search reached blocks obeying {} of {} requirements that it"
                        + " can't decide: {}", gameData.id, obeyed, gain, flowBlocks);
            }
        }

        /** Branches on the creature at {@code position} blocking (first) or not blocking. */
        private void branchOnBlocker(Choices choices, int position) {
            choices.blockerChoice()[position] = 1;
            branch(choices);
            choices.blockerChoice()[position] = -1;
            branch(choices);
            choices.blockerChoice()[position] = 0;
        }

        /**
         * The most requirements a declaration meeting {@code choices} (none when {@code null}) could obey, by a
         * maximum-gain flow: each blocker sends one unit to each attacker it blocks, earning that block's own
         * requirements and, on its first block, its "blocks if able"; an attacker earns its "must be blocked if able"
         * with its first blocker and its "must be blocked by a [quality] creature" requirements that no block
         * {@code choices} makes covers with matching blockers: one per matching blocker up to as many as there are, and
         * each matching blocker's further matches on top, so they are never counted below what the blocks meet but
         * may be counted high when several matching creatures block; those a block {@code choices} makes covers are
         * counted once.
         * How many creatures may block caps each creature's first block only, as a flow can't tell a creature's first
         * block from its others: a creature may still block through its other blocks alone, so the bound stays above
         * every declaration. With {@code flowBlocks} non-null, the blocks the flow makes are added to it, and
         * {@link #uncountedBlockers} marks the creatures blocking that way.
         *
         * <p>Each attacker {@code choices} gives a minimum must be blocked by at least that many creatures, each creature
         * it makes block must block, and each block it makes must be made: those first blocks each earn a bonus larger
         * than every requirement together, so the flow meets them before it weighs any requirement, and the bonuses
         * are taken off the gain. Returns -1 when the choices can't all be met.
         */
        private int flowGain(Choices choices, List<BlockerAssignment> flowBlocks) {
            int[] atLeast = choices == null ? null : choices.atLeast();
            int bonusUnits = 0;
            int forcedBlockers = 0;
            int covered = 0;
            boolean[][] coveredRequirements = new boolean[attackerBattlefield.size()][];
            if (choices != null) {
                for (int minimum : atLeast) {
                    bonusUnits += minimum;
                }
                for (int choice : choices.blockerChoice()) {
                    forcedBlockers += choice > 0 ? 1 : 0;
                }
                bonusUnits += forcedBlockers;
                for (int p = 0; p < blockers.size(); p++) {
                    for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
                        if (choices.pairChoice()[p][attackerIdx] <= 0) {
                            continue;
                        }
                        bonusUnits++;
                        boolean[] matches = matchedRequirements.get(p).get(attackerIdx);
                        if (coveredRequirements[attackerIdx] == null) {
                            coveredRequirements[attackerIdx] = new boolean[matches.length];
                        }
                        for (int r = 0; r < matches.length; r++) {
                            if (matches[r] && !coveredRequirements[attackerIdx][r]) {
                                coveredRequirements[attackerIdx][r] = true;
                                covered++;
                            }
                        }
                    }
                }
            }
            if (maximumBlockers <= 0) {
                return bonusUnits > 0 ? -1 : 0;
            }
            if (maximumBlockers < MaxGainFlow.UNBOUNDED && forcedBlockers > maximumBlockers) {
                return -1;
            }
            MaxGainFlow network = new MaxGainFlow();
            int source = network.addNode();
            int sink = network.addNode();
            int firstBlocks = source;
            if (maximumBlockers < MaxGainFlow.UNBOUNDED) {
                firstBlocks = network.addNode();
                network.addArc(source, firstBlocks, maximumBlockers, 0);
            }
            int[] firstArcs = new int[blockers.size()];
            Arrays.fill(firstArcs, -1);
            int[] attackerNodes = new int[attackerBattlefield.size()];
            int[] matchingNodes = new int[attackerBattlefield.size()];
            Arrays.fill(attackerNodes, -1);
            Arrays.fill(matchingNodes, -1);
            List<int[]> blockArcs = new ArrayList<>();
            for (int p = 0; p < blockers.size(); p++) {
                int choice = choices == null ? 0 : choices.blockerChoice()[p];
                if (choice < 0) {
                    continue;
                }
                int blockerNode = network.addNode();
                int maxBlocks = options.get(p).maxBlocks();
                int firstGain = (mustBlock.get(p) ? 1 : 0) + (choice > 0 ? bonus : 0);
                firstArcs[p] = network.addArc(firstBlocks, blockerNode, 1, firstGain);
                network.addArc(source, blockerNode, maxBlocks - 1, 0);
                for (int attackerIdx : options.get(p).attackers()) {
                    int pairChoice = choices == null ? 0 : choices.pairChoice()[p][attackerIdx];
                    int room = attackerCaps[attackerIdx];
                    if (room <= 0 || pairChoice < 0 || (choices != null && choices.unblocked()[attackerIdx])) {
                        continue;
                    }
                    if (attackerNodes[attackerIdx] < 0) {
                        attackerNodes[attackerIdx] = network.addNode();
                        int node = attackerNodes[attackerIdx];
                        int firstBlockGain = mustBeBlocked[attackerIdx] ? 1 : 0;
                        int minimum = atLeast == null ? 0 : Math.min(atLeast[attackerIdx], room);
                        if (minimum > 0) {
                            network.addArc(node, sink, 1, bonus + firstBlockGain);
                            network.addArc(node, sink, minimum - 1, bonus);
                            network.addArc(node, sink, room - minimum, 0);
                        } else {
                            network.addArc(node, sink, 1, firstBlockGain);
                            network.addArc(node, sink, room - 1, 0);
                        }
                    }
                    int into = attackerNodes[attackerIdx];
                    int matched = pairChoice == 0 ? uncoveredMatches(coveredRequirements, p, attackerIdx) : 0;
                    if (matched > 0) {
                        if (matchingNodes[attackerIdx] < 0) {
                            matchingNodes[attackerIdx] = network.addNode();
                            network.addArc(matchingNodes[attackerIdx], attackerNodes[attackerIdx],
                                    uncoveredMatchingRequirements(coveredRequirements, attackerIdx), 1);
                            network.addArc(matchingNodes[attackerIdx], attackerNodes[attackerIdx],
                                    MaxGainFlow.UNBOUNDED, 0);
                        }
                        into = matchingNodes[attackerIdx];
                    }
                    int arc = network.addArc(blockerNode, into, 1,
                            pairCounts.get(p).get(attackerIdx) + (pairChoice > 0 ? bonus : 0) + Math.max(0, matched - 1));
                    blockArcs.add(new int[]{arc, p, attackerIdx, pairChoice});
                }
            }
            int gain = network.maximize(source, sink) + covered;
            if (bonusUnits > 0) {
                int[] blockersOnAttacker = new int[attackerBattlefield.size()];
                for (int[] blockArc : blockArcs) {
                    blockersOnAttacker[blockArc[2]] += network.flowOn(blockArc[0]);
                    if (blockArc[3] > 0 && network.flowOn(blockArc[0]) == 0) {
                        return -1;
                    }
                }
                for (int attackerIdx = 0; attackerIdx < atLeast.length; attackerIdx++) {
                    if (blockersOnAttacker[attackerIdx] < atLeast[attackerIdx]) {
                        return -1;
                    }
                }
                for (int p = 0; p < blockers.size(); p++) {
                    if (choices.blockerChoice()[p] > 0 && network.flowOn(firstArcs[p]) == 0) {
                        return -1;
                    }
                }
                gain -= bonusUnits * bonus;
            }
            if (flowBlocks != null) {
                Arrays.fill(uncountedBlockers, false);
                for (int[] blockArc : blockArcs) {
                    if (network.flowOn(blockArc[0]) > 0) {
                        flowBlocks.add(new BlockerAssignment(blockers.get(blockArc[1]), blockArc[2]));
                        uncountedBlockers[blockArc[1]] = network.flowOn(firstArcs[blockArc[1]]) == 0;
                    }
                }
            }
            return gain;
        }

        /**
         * Whether the creature at {@code position} matches a "must be blocked by a [quality] creature" requirement of
         * the attacker at {@code attackerIdx} that no block {@code choices} makes covers.
         */
        private boolean matchesUncoveredRequirement(Choices choices, int position, int attackerIdx) {
            boolean[][] coveredRequirements = new boolean[attackerBattlefield.size()][];
            for (int p = 0; p < blockers.size(); p++) {
                if (choices.pairChoice()[p][attackerIdx] > 0) {
                    boolean[] matches = matchedRequirements.get(p).get(attackerIdx);
                    if (coveredRequirements[attackerIdx] == null) {
                        coveredRequirements[attackerIdx] = new boolean[matches.length];
                    }
                    for (int r = 0; r < matches.length; r++) {
                        coveredRequirements[attackerIdx][r] |= matches[r];
                    }
                }
            }
            return uncoveredMatches(coveredRequirements, position, attackerIdx) > 0;
        }

        /**
         * How many "must be blocked by a [quality] creature" requirements of the attacker at {@code attackerIdx} the
         * creature at {@code position} matches that {@code coveredRequirements} leaves uncovered.
         */
        private int uncoveredMatches(boolean[][] coveredRequirements, int position, int attackerIdx) {
            boolean[] matches = matchedRequirements.get(position).get(attackerIdx);
            int uncovered = 0;
            for (int r = 0; r < matches.length; r++) {
                if (matches[r] && (coveredRequirements[attackerIdx] == null || !coveredRequirements[attackerIdx][r])) {
                    uncovered++;
                }
            }
            return uncovered;
        }

        private int uncoveredMatchingRequirements(boolean[][] coveredRequirements, int attackerIdx) {
            int uncovered = 0;
            for (int r = 0; r < matchingRequirementCounts[attackerIdx]; r++) {
                if (coveredRequirements[attackerIdx] == null || !coveredRequirements[attackerIdx][r]) {
                    uncovered++;
                }
            }
            return uncovered;
        }

        private boolean allowed(List<BlockerAssignment> declared) {
            return checkBlockRestrictions(gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable,
                    declared).isEmpty();
        }
    }

    private Optional<GameText> checkMaximumBlockRequirements(GameData gameData,
                                                              BlockLegalityContext blockContext,
                                                              List<Permanent> attackerBattlefield,
                                                              List<Permanent> defenderBattlefield,
                                                              List<Integer> blockable,
                                                              List<BlockerAssignment> blockerAssignments) {
        Map<Integer, Set<Integer>> requiredAttackersByBlocker = new LinkedHashMap<>();
        Map<Long, Integer> requirementWeights = new HashMap<>();
        for (int blockerIdx : blockable) {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            Set<Integer> requiredAttackerIndices = new LinkedHashSet<>();
            for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
                Permanent attacker = attackerBattlefield.get(attackerIdx);
                if (attacker.isAttacking()
                        && gameQueryService.isRequiredToBlockByLure(gameData, attacker, blocker)
                        && canBlockAsPartOfLegalDeclaration(gameData, blockContext, attackerBattlefield,
                        defenderBattlefield, blockable, blockerIdx, attackerIdx)) {
                    requiredAttackerIndices.add(attackerIdx);
                    requirementWeights.put(requirementKey(blockerIdx, attackerIdx),
                            gameQueryService.lureRequirementCount(gameData, attacker, blocker));
                }
            }
            if (!requiredAttackerIndices.isEmpty()) {
                requiredAttackersByBlocker.put(blockerIdx, requiredAttackerIndices);
            }
        }
        if (requiredAttackersByBlocker.isEmpty()) {
            return Optional.empty();
        }

        int maximumSatisfiable = maximumSatisfiableLureRequirements(
                gameData, attackerBattlefield, defenderBattlefield, requiredAttackersByBlocker,
                requirementWeights);
        long currentLureBlocks = blockerAssignments.stream()
                .filter(assignment -> requiredAttackersByBlocker.getOrDefault(
                        assignment.blockerIndex(), Set.of()).contains(assignment.attackerIndex()))
                .mapToLong(assignment -> requirementWeights.getOrDefault(
                        requirementKey(assignment.blockerIndex(), assignment.attackerIndex()), 1))
                .sum();
        if (currentLureBlocks < maximumSatisfiable) {
            int missingBlockerIdx = requiredAttackersByBlocker.entrySet().stream()
                    .filter(entry -> entry.getValue().stream()
                            .anyMatch(attackerIdx -> blockerAssignments.stream()
                                    .noneMatch(assignment -> assignment.blockerIndex() == entry.getKey()
                                            && assignment.attackerIndex() == attackerIdx)))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(requiredAttackersByBlocker.keySet().iterator().next());
            return Optional.of(GameText.of(
                    FaceDownVisibility.ref(gameData, defenderBattlefield.get(missingBlockerIdx)),
                    " must block enchanted creature if able"));
        }
        return Optional.empty();
    }

    private int maximumSatisfiableLureRequirements(
            GameData gameData,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            Map<Integer, Set<Integer>> requiredAttackersByBlocker,
            Map<Long, Integer> requirementWeights) {
        List<Integer> blockerIndices = new ArrayList<>(requiredAttackersByBlocker.keySet());
        List<Integer> attackerIndices = requiredAttackersByBlocker.values().stream()
                .flatMap(Set::stream)
                .distinct()
                .toList();
        MaxGainFlow network = new MaxGainFlow();
        int source = network.addNode();
        int sink = network.addNode();
        int maxWeight = 1;

        Map<Integer, Integer> blockerNodes = new HashMap<>();
        for (int blockerIdx : blockerIndices) {
            int blockerNode = network.addNode();
            blockerNodes.put(blockerIdx, blockerNode);
            int capacity = Math.min(getMaxBlocksForCreature(gameData, defenderBattlefield.get(blockerIdx),
                    defenderBattlefield), attackerIndices.size());
            network.addArc(source, blockerNode, capacity, 0);
        }

        Map<Integer, Integer> attackerNodes = new HashMap<>();
        int globalMaxBlockers = CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                controllerIdOf(gameData, defenderBattlefield));
        for (int attackerIdx : attackerIndices) {
            int attackerNode = network.addNode();
            attackerNodes.put(attackerIdx, attackerNode);
            int capacity = Math.min(
                    maxBlockersOn(gameData, attackerBattlefield.get(attackerIdx)),
                    globalMaxBlockers);
            capacity = Math.min(capacity, blockerIndices.size());
            network.addArc(attackerNode, sink, capacity, 0);
        }

        for (Map.Entry<Integer, Set<Integer>> entry : requiredAttackersByBlocker.entrySet()) {
            int blockerNode = blockerNodes.get(entry.getKey());
            for (int attackerIdx : entry.getValue()) {
                int weight = requirementWeights.getOrDefault(requirementKey(entry.getKey(), attackerIdx), 1);
                network.addArc(blockerNode, attackerNodes.get(attackerIdx), 1, weight);
                maxWeight = Math.max(maxWeight, weight);
            }
        }
        int flow = network.maximize(source, sink);
        if (globalMaxBlockers < blockerIndices.size()) {
            // A global cap on blocking creatures (Dueling Grounds) also bounds how many requirements
            // can be met: at most that many creatures block, each within its own block capacity.
            int cappedFlow = blockerIndices.stream()
                    .map(blockerIdx -> Math.min(getMaxBlocksForCreature(gameData,
                            defenderBattlefield.get(blockerIdx), defenderBattlefield), attackerIndices.size()))
                    .sorted(Comparator.reverseOrder())
                    .limit(globalMaxBlockers)
                    .mapToInt(Integer::intValue)
                    .sum();
            flow = Math.min(flow, cappedFlow * maxWeight);
        }
        return flow;
    }

    private static long requirementKey(int blockerIdx, int attackerIdx) {
        return ((long) blockerIdx << 32) | attackerIdx;
    }

    private int maximumFlow(int[][] residual, int source, int sink) {
        int flow = 0;
        while (true) {
            int[] parent = new int[residual.length];
            Arrays.fill(parent, -1);
            parent[source] = source;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(source);
            while (!queue.isEmpty() && parent[sink] < 0) {
                int current = queue.removeFirst();
                for (int next = 0; next < residual.length; next++) {
                    if (parent[next] < 0 && residual[current][next] > 0) {
                        parent[next] = current;
                        queue.addLast(next);
                    }
                }
            }
            if (parent[sink] < 0) {
                return flow;
            }
            int pathCapacity = Integer.MAX_VALUE;
            for (int current = sink; current != source; current = parent[current]) {
                pathCapacity = Math.min(pathCapacity, residual[parent[current]][current]);
            }
            for (int current = sink; current != source; current = parent[current]) {
                int previous = parent[current];
                residual[previous][current] -= pathCapacity;
                residual[current][previous] += pathCapacity;
            }
            flow += pathCapacity;
        }
    }

    private Optional<GameText> checkAllDefendingCreaturesMustBlockRequirements(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<BlockerAssignment> blockerAssignments) {
        for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            if (!attacker.isAttacking()
                    || !blockLegalityService.requiresAllDefendingCreaturesToBlock(blockContext, attacker)) {
                continue;
            }

            int currentAttackerIdx = attackerIdx;
            boolean isBlocked = blockerAssignments.stream()
                    .anyMatch(assignment -> assignment.attackerIndex() == currentAttackerIdx);
            if (!isBlocked) {
                continue;
            }

            for (int blockerIdx = 0; blockerIdx < defenderBattlefield.size(); blockerIdx++) {
                Permanent defender = defenderBattlefield.get(blockerIdx);
                if (!gameQueryService.isCreature(gameData, defender)) {
                    continue;
                }
                int currentBlockerIdx = blockerIdx;
                boolean blocksAttacker = blockerAssignments.stream()
                        .anyMatch(assignment -> assignment.blockerIndex() == currentBlockerIdx
                                && assignment.attackerIndex() == currentAttackerIdx);
                if (!blocksAttacker) {
                    return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, attacker),
                            " can't be blocked unless all creatures defending player controls block it"));
                }
            }
        }
        return Optional.empty();
    }

    private Optional<GameText> checkPerCreatureMustBlockRequirements(GameData gameData,
                                                                      BlockLegalityContext blockContext,
                                                                      List<Permanent> attackerBattlefield,
                                                                      List<Permanent> defenderBattlefield,
                                                                      List<Integer> blockable,
                                                                      List<BlockerAssignment> blockerAssignments) {
        for (int blockerIdx : blockable) {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            Map<UUID, Integer> requiredBlockSourceCounts = gameData.requiredBlockSourceCounts(blocker.getId());
            if (requiredBlockSourceCounts.isEmpty()) {
                continue;
            }

            Map<Integer, Integer> requirementCounts = new HashMap<>();
            for (int i = 0; i < attackerBattlefield.size(); i++) {
                Permanent attacker = attackerBattlefield.get(i);
                int count = requiredBlockSourceCounts.getOrDefault(attacker.getId(), 0);
                if (count > 0 && attacker.isAttacking()
                        && canBlockAsPartOfLegalDeclaration(gameData, blockContext, attackerBattlefield,
                        defenderBattlefield, blockable, blockerIdx, i)) {
                    requirementCounts.put(i, count);
                }
            }

            int obeyed = 0;
            for (BlockerAssignment assignment : blockerAssignments) {
                if (assignment.blockerIndex() == blockerIdx) {
                    obeyed += requirementCounts.getOrDefault(assignment.attackerIndex(), 0);
                }
            }

            int maximum = requirementCounts.values().stream()
                    .sorted(Comparator.reverseOrder())
                    .limit(getMaxBlocksForCreature(gameData, blocker, defenderBattlefield))
                    .mapToInt(Integer::intValue)
                    .sum();
            if (obeyed < maximum) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, blocker),
                        " must block target creature this turn if able"));
            }
        }
        return Optional.empty();
    }

    private Optional<GameText> checkMustBeBlockedIfAbleRequirements(GameData gameData,
                                                                     BlockLegalityContext blockContext,
                                                                     List<Permanent> attackerBattlefield,
                                                                     List<Permanent> defenderBattlefield,
                                                                     List<Integer> blockable,
                                                                     List<BlockerAssignment> blockerAssignments) {
        // Find all attacking creatures with "must be blocked if able" (at least one blocker required)
        Set<Integer> mustBeBlockedAttackerIndices = new HashSet<>();
        for (int i = 0; i < attackerBattlefield.size(); i++) {
            Permanent attacker = attackerBattlefield.get(i);
            if (!attacker.isAttacking()) continue;
            if (mustBeBlockedIfAble(gameData, attacker)) {
                mustBeBlockedAttackerIndices.add(i);
            }
        }
        if (mustBeBlockedAttackerIndices.isEmpty()) {
            return Optional.empty();
        }

        Set<Integer> blockedAttackerIndices = new HashSet<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            blockedAttackerIndices.add(assignment.attackerIndex());
        }
        List<Integer> mustBeBlockedAttackers = List.copyOf(mustBeBlockedAttackerIndices);
        int obeyed = 0;
        Integer firstUnblocked = null;
        for (int attackerIdx : mustBeBlockedAttackers) {
            if (blockedAttackerIndices.contains(attackerIdx)) {
                obeyed++;
            } else if (firstUnblocked == null) {
                firstUnblocked = attackerIdx;
            }
        }
        // CR 509.1c: the declaration is illegal when fewer requirements are obeyed than the maximum
        // that some declaration violating no restrictions could obey.
        if (firstUnblocked != null && maxObeyableMustBeBlockedAttackers(gameData, blockContext,
                attackerBattlefield, defenderBattlefield, blockable, mustBeBlockedAttackers) > obeyed) {
            return Optional.of(GameText.of(
                    FaceDownVisibility.ref(gameData, attackerBattlefield.get(firstUnblocked)),
                    " must be blocked if able"));
        }
        return Optional.empty();
    }

    private int maxObeyableMustBeBlockedAttackers(GameData gameData,
                                                  BlockLegalityContext blockContext,
                                                  List<Permanent> attackerBattlefield,
                                                  List<Permanent> defenderBattlefield,
                                                  List<Integer> blockable,
                                                  List<Integer> mustBeBlockedAttackers) {
        List<Integer> blockerSlots = new ArrayList<>();
        for (int blockerIdx : blockable) {
            int capacity = Math.min(
                    getMaxBlocksForCreature(gameData, defenderBattlefield.get(blockerIdx), defenderBattlefield),
                    mustBeBlockedAttackers.size());
            for (int slot = 0; slot < capacity; slot++) {
                blockerSlots.add(blockerIdx);
            }
        }
        Integer[] slotAttacker = new Integer[blockerSlots.size()];
        Map<Long, Boolean> canBlock = new HashMap<>();
        int matched = 0;
        for (int attackerIdx : mustBeBlockedAttackers) {
            if (assignBlockerSlotToMustBeBlockedAttacker(gameData, blockContext, attackerBattlefield,
                    defenderBattlefield, blockable, blockerSlots, slotAttacker,
                    new boolean[blockerSlots.size()], canBlock, attackerIdx)) {
                matched++;
            }
        }
        return matched;
    }

    private boolean assignBlockerSlotToMustBeBlockedAttacker(GameData gameData,
                                                             BlockLegalityContext blockContext,
                                                             List<Permanent> attackerBattlefield,
                                                             List<Permanent> defenderBattlefield,
                                                             List<Integer> blockable,
                                                             List<Integer> blockerSlots,
                                                             Integer[] slotAttacker,
                                                             boolean[] visited,
                                                             Map<Long, Boolean> canBlock,
                                                             int attackerIdx) {
        for (int slot = 0; slot < blockerSlots.size(); slot++) {
            int blockerIdx = blockerSlots.get(slot);
            if (visited[slot] || !canBlock.computeIfAbsent(requirementKey(blockerIdx, attackerIdx),
                    pair -> canBlockAsPartOfLegalDeclaration(gameData, blockContext, attackerBattlefield,
                            defenderBattlefield, blockable, blockerIdx, attackerIdx))) {
                continue;
            }
            visited[slot] = true;
            if (slotAttacker[slot] == null || assignBlockerSlotToMustBeBlockedAttacker(gameData, blockContext,
                    attackerBattlefield, defenderBattlefield, blockable, blockerSlots, slotAttacker, visited,
                    canBlock, slotAttacker[slot])) {
                slotAttacker[slot] = attackerIdx;
                return true;
            }
        }
        return false;
    }

    private Optional<GameText> checkMustBeBlockedByMatchingCreatureIfAbleRequirements(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            List<BlockerAssignment> blockerAssignments) {
        List<Integer> requirementAttackers = new ArrayList<>();
        List<MustBeBlockedIfAbleEffect> requirements = new ArrayList<>();
        for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            if (!attacker.isAttacking()) continue;
            for (MustBeBlockedIfAbleEffect requirement
                    : gameQueryService.mustBeBlockedByMatchingCreatureRequirements(gameData, attacker)) {
                requirementAttackers.add(attackerIdx);
                requirements.add(requirement);
            }
        }
        if (requirements.isEmpty()) {
            return Optional.empty();
        }

        int obeyed = 0;
        int firstUnobeyed = -1;
        for (int i = 0; i < requirements.size(); i++) {
            int currentAttackerIdx = requirementAttackers.get(i);
            MustBeBlockedIfAbleEffect requirement = requirements.get(i);
            boolean hasMatchingBlocker = blockerAssignments.stream()
                    .filter(assignment -> assignment.attackerIndex() == currentAttackerIdx)
                    .map(assignment -> defenderBattlefield.get(assignment.blockerIndex()))
                    .anyMatch(blocker -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, blocker, requirement.blockerFilter()));
            if (hasMatchingBlocker) {
                obeyed++;
            } else if (firstUnobeyed < 0) {
                firstUnobeyed = i;
            }
        }
        if (firstUnobeyed < 0) {
            return Optional.empty();
        }

        // CR 509.1c: the declaration is illegal when fewer requirements are obeyed than the maximum
        // that some declaration violating no restrictions could obey, so a single matching blocker
        // facing several requirements only has to satisfy one of them.
        int maxObeyable = maxObeyableMatchingBlockerRequirements(gameData, blockContext, attackerBattlefield,
                defenderBattlefield, blockable, requirementAttackers, requirements);
        if (maxObeyable > obeyed) {
            return Optional.of(GameText.of(
                    FaceDownVisibility.ref(gameData, attackerBattlefield.get(requirementAttackers.get(firstUnobeyed))),
                    " must be blocked by a matching creature if able"));
        }
        return Optional.empty();
    }

    private int maxObeyableMatchingBlockerRequirements(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            List<Integer> requirementAttackers,
            List<MustBeBlockedIfAbleEffect> requirements) {
        List<Integer> blockerSlots = new ArrayList<>();
        for (int blockerIdx : blockable) {
            int capacity = Math.min(
                    getMaxBlocksForCreature(gameData, defenderBattlefield.get(blockerIdx), defenderBattlefield),
                    requirements.size());
            for (int slot = 0; slot < capacity; slot++) {
                blockerSlots.add(blockerIdx);
            }
        }
        Integer[] slotRequirement = new Integer[blockerSlots.size()];
        int matched = 0;
        for (int i = 0; i < requirements.size(); i++) {
            if (assignBlockerSlotToMatchingRequirement(gameData, blockContext, attackerBattlefield,
                    defenderBattlefield, blockable, blockerSlots, slotRequirement,
                    new boolean[blockerSlots.size()], requirementAttackers, requirements, i)) {
                matched++;
            }
        }
        return matched;
    }

    private boolean assignBlockerSlotToMatchingRequirement(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            List<Integer> blockerSlots,
            Integer[] slotRequirement,
            boolean[] visited,
            List<Integer> requirementAttackers,
            List<MustBeBlockedIfAbleEffect> requirements,
            int requirementIdx) {
        int attackerIdx = requirementAttackers.get(requirementIdx);
        for (int slot = 0; slot < blockerSlots.size(); slot++) {
            int blockerIdx = blockerSlots.get(slot);
            if (visited[slot]
                    || !predicateEvaluationService.matchesPermanentPredicate(gameData,
                    defenderBattlefield.get(blockerIdx), requirements.get(requirementIdx).blockerFilter())
                    || !canBlockAsPartOfLegalDeclaration(gameData, blockContext, attackerBattlefield,
                    defenderBattlefield, blockable, blockerIdx, attackerIdx)) {
                continue;
            }
            visited[slot] = true;
            if (slotRequirement[slot] == null || assignBlockerSlotToMatchingRequirement(gameData, blockContext,
                    attackerBattlefield, defenderBattlefield, blockable, blockerSlots, slotRequirement, visited,
                    requirementAttackers, requirements, slotRequirement[slot])) {
                slotRequirement[slot] = requirementIdx;
                return true;
            }
        }
        return false;
    }

    /**
     * "Target creature blocks this turn if able" (Nacatl Hunt-Pride): a creature with a floating
     * {@link MustBlockEachCombatEffect} until end of turn must be declared as a blocker of at least one
     * attacker if it is able to block any of them. The requirement is satisfied vacuously when the
     * creature can't legally block any declared attacker (evasion, tapped, etc.). The permanent
     * static form, {@link MustBlockEachCombatEffect} ("this creature blocks each combat if able" —
     * Watchdog), is enforced on the same path.
     */
    private Optional<GameText> checkMustBlockIfAbleRequirements(GameData gameData,
                                                                BlockLegalityContext blockContext,
                                                                List<Permanent> attackerBattlefield,
                                                                List<Permanent> defenderBattlefield,
                                                                List<Integer> blockable,
                                                                List<BlockerAssignment> blockerAssignments) {
        Set<Integer> assignedBlockerIndices = new HashSet<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            assignedBlockerIndices.add(assignment.blockerIndex());
        }

        List<Integer> satisfiableRequirementBlockers = new ArrayList<>();
        Permanent firstUnobeyedBlocker = null;
        for (int blockerIdx : blockable) {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            if (!mustBlockIfAble(gameData, blocker)) {
                continue;
            }
            for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
                Permanent attacker = attackerBattlefield.get(attackerIdx);
                if (attacker.isAttacking() && canBlockAsPartOfLegalDeclaration(gameData, blockContext,
                        attackerBattlefield, defenderBattlefield, blockable, blockerIdx, attackerIdx)) {
                    satisfiableRequirementBlockers.add(blockerIdx);
                    if (!assignedBlockerIndices.contains(blockerIdx) && firstUnobeyedBlocker == null) {
                        firstUnobeyedBlocker = blocker;
                    }
                    break;
                }
            }
        }
        if (firstUnobeyedBlocker == null) {
            return Optional.empty();
        }

        int obeyedRequirements = (int) satisfiableRequirementBlockers.stream()
                .filter(assignedBlockerIndices::contains)
                .count();
        int maximumObeyableRequirements = Math.min(satisfiableRequirementBlockers.size(),
                CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                        controllerIdOf(gameData, defenderBattlefield)));
        if (obeyedRequirements < maximumObeyableRequirements) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, firstUnobeyedBlocker),
                    " must block this turn if able"));
        }
        return Optional.empty();
    }

    private Optional<GameText> checkMustBlockEachAttackingCreatureRequirements(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            List<BlockerAssignment> blockerAssignments) {
        for (int blockerIdx : blockable) {
            Permanent blocker = defenderBattlefield.get(blockerIdx);
            if (!gameData.hasFloatingEffectOnPermanent(blocker.getId(), MustBlockEachAttackingCreatureThisTurnEffect.class)) {
                continue;
            }

            for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
                Permanent attacker = attackerBattlefield.get(attackerIdx);
                if (!attacker.isAttacking()
                        || !canBlockAsPartOfLegalDeclaration(gameData, blockContext, attackerBattlefield,
                        defenderBattlefield, blockable, blockerIdx, attackerIdx)) {
                    continue;
                }

                int currentAttackerIdx = attackerIdx;
                boolean blocksAttacker = blockerAssignments.stream()
                        .anyMatch(assignment -> assignment.blockerIndex() == blockerIdx
                                && assignment.attackerIndex() == currentAttackerIdx);
                if (!blocksAttacker) {
                    return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, blocker),
                            " must block each attacking creature this turn if able"));
                }
            }
        }
        return Optional.empty();
    }

    private boolean canBlockAsPartOfLegalDeclaration(GameData gameData,
                                                      BlockLegalityContext blockContext,
                                                      List<Permanent> attackerBattlefield,
                                                      List<Permanent> defenderBattlefield,
                                                      List<Integer> blockable,
                                                      int blockerIdx,
                                                      int attackerIdx) {
        Permanent blocker = defenderBattlefield.get(blockerIdx);
        Permanent attacker = attackerBattlefield.get(attackerIdx);
        if (!blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
            return false;
        }
        if (gameQueryService.getBlockManaTax(gameData, blocker, attacker) > 0
                || gameQueryService.getGlobalBlockManaTax(gameData, blocker) > 0
                || gameQueryService.getGlobalBlockLifeTax(gameData, blocker, attacker) > 0) {
            return false;
        }

        int minimumBlockers = gameQueryService.getMinBlockersRequired(gameData, attacker);

        int maximumBlockers = Math.min(
                maxBlockersOn(gameData, attacker),
                CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                        controllerIdOf(gameData, defenderBattlefield)));
        if (minimumBlockers > maximumBlockers) {
            return false;
        }

        if (!canSatisfyBlockerSideRequirements(
                gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable,
                blockerIdx, attackerIdx)) {
            return false;
        }
        if (minimumBlockers <= 1 && blockable.contains(blockerIdx)) {
            return true;
        }

        long availableBlockers = blockable.stream()
                .filter(candidateIdx -> blockLegalityService.canBlockAttacker(
                        blockContext, defenderBattlefield.get(candidateIdx), attacker))
                .count();
        return availableBlockers >= minimumBlockers;
    }

    private boolean canSatisfyBlockerSideRequirements(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            int blockerIdx,
            int assignedAttackerIdx) {
        Permanent blocker = defenderBattlefield.get(blockerIdx);
        Integer maximumAdditionalBlockers = null;
        for (CantAttackOrBlockAloneEffect restriction : combatCompanionRestrictions.restrictions(gameData, blocker, false)) {
            if (restriction.companion() == null && maximumAdditionalBlockers == null) {
                maximumAdditionalBlockers = maximumAdditionalBlockers(gameData, blockContext, attackerBattlefield,
                        defenderBattlefield, blockable, assignedAttackerIdx, blockerIdx);
            }
            if (restriction.companion() == null
                    ? maximumAdditionalBlockers < restriction.otherCount()
                    : companionBlockers(gameData, blockContext, attackerBattlefield, defenderBattlefield, blockable,
                            assignedAttackerIdx, blockerIdx, restriction) < restriction.otherCount()) {
                return false;
            }
        }
        return true;
    }

    /**
     * How many other possible blockers match {@code restriction}'s companion filter ("a creature with greater power")
     * and could block beside {@code blockerIdx}'s block.
     */
    private long companionBlockers(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            int assignedAttackerIdx,
            int blockerIdx,
            CantAttackOrBlockAloneEffect restriction) {
        if (CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                controllerIdOf(gameData, defenderBattlefield)) <= 1) {
            return 0;
        }
        Permanent blocker = defenderBattlefield.get(blockerIdx);
        return blockable.stream()
                .filter(otherBlockerIdx -> otherBlockerIdx != blockerIdx)
                .map(defenderBattlefield::get)
                .filter(other -> combatCompanionRestrictions.isCompanion(gameData, blocker, restriction, other)
                        && canBeAssignedAsAdditionalBlocker(gameData, blockContext, attackerBattlefield,
                        defenderBattlefield, other, assignedAttackerIdx))
                .count();
    }

    private boolean canBeAssignedAsAdditionalBlocker(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            Permanent blocker,
            int assignedAttackerIdx) {
        for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
            Permanent attacker = attackerBattlefield.get(attackerIdx);
            if (!attacker.isAttacking()
                    || !blockLegalityService.canBlockAttacker(blockContext, blocker, attacker)) {
                continue;
            }
            if (attackerIdx != assignedAttackerIdx
                    || maximumBlockersForAttacker(gameData, attacker, defenderBattlefield) >= 2) {
                return true;
            }
        }
        return false;
    }

    private int maximumAdditionalBlockers(
            GameData gameData,
            BlockLegalityContext blockContext,
            List<Permanent> attackerBattlefield,
            List<Permanent> defenderBattlefield,
            List<Integer> blockable,
            int assignedAttackerIdx,
            int blockerIdx) {
        int globalMaximum = CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                controllerIdOf(gameData, defenderBattlefield));
        if (globalMaximum <= 1) {
            return 0;
        }

        List<Integer> partnerIndices = blockable.stream()
                .filter(candidateIdx -> candidateIdx != blockerIdx)
                .toList();
        List<Integer> attackingIndices = new ArrayList<>();
        for (int attackerIdx = 0; attackerIdx < attackerBattlefield.size(); attackerIdx++) {
            if (attackerBattlefield.get(attackerIdx).isAttacking()) {
                attackingIndices.add(attackerIdx);
            }
        }
        if (partnerIndices.isEmpty() || attackingIndices.isEmpty()) {
            return 0;
        }

        int source = 0;
        int partnerStart = 1;
        int attackerStart = partnerStart + partnerIndices.size();
        int sink = attackerStart + attackingIndices.size();
        int[][] residual = new int[sink + 1][sink + 1];

        for (int i = 0; i < partnerIndices.size(); i++) {
            int partnerIdx = partnerIndices.get(i);
            int partnerNode = partnerStart + i;
            residual[source][partnerNode] = 1;
            Permanent partner = defenderBattlefield.get(partnerIdx);
            for (int j = 0; j < attackingIndices.size(); j++) {
                int attackerIdx = attackingIndices.get(j);
                if (canBeAssignedAsAdditionalBlocker(
                        gameData, blockContext, attackerBattlefield,
                        defenderBattlefield, partner, assignedAttackerIdx)
                        && blockLegalityService.canBlockAttacker(
                        blockContext, partner, attackerBattlefield.get(attackerIdx))) {
                    residual[partnerNode][attackerStart + j] = 1;
                }
            }
        }

        for (int i = 0; i < attackingIndices.size(); i++) {
            int attackerIdx = attackingIndices.get(i);
            int capacity = maximumBlockersForAttacker(
                    gameData, attackerBattlefield.get(attackerIdx), defenderBattlefield);
            if (attackerIdx == assignedAttackerIdx) {
                capacity--;
            }
            residual[attackerStart + i][sink] = Math.max(0, capacity);
        }

        return Math.min(maximumFlow(residual, source, sink), globalMaximum - 1);
    }

    private int maximumBlockersForAttacker(
            GameData gameData, Permanent attacker, List<Permanent> defenderBattlefield) {
        return Math.min(
                maxBlockersOn(gameData, attacker),
                CombatHelper.getMaximumBlockers(gameQueryService, gameData,
                        controllerIdOf(gameData, defenderBattlefield)));
    }

    private UUID controllerIdOf(GameData gameData, List<Permanent> battlefield) {
        for (Permanent permanent : battlefield) {
            UUID controllerId = gameData.findControllerOf(permanent);
            if (controllerId != null) {
                return controllerId;
            }
        }
        return null;
    }

    /**
     * A creature carries a "blocks if able" requirement either from a one-shot effect this turn (a floating
     * {@link MustBlockEachCombatEffect} on it, or Predatory Rampage's on its opponent) or from a permanent static
     * {@link MustBlockEachCombatEffect} on itself or on an Aura attached to it, or from another permanent's static
     * one over a set that names it (Grand Melee).
     */
    private boolean mustBlockIfAble(GameData gameData, Permanent blocker) {
        UUID blockerController = gameQueryService.findPermanentController(gameData, blocker.getId());
        boolean opponentRequirement = gameData
                .floatingEffectsOnNamedPlayers(EachOpponentCreatureBlocksThisTurnIfAbleEffect.class).stream()
                .anyMatch(floating -> !floating.affectedPlayerId().equals(blockerController));
        return opponentRequirement || gameData.hasFloatingEffectOnPermanent(blocker.getId(), MustBlockEachCombatEffect.class)
                || gameQueryService.hasActiveStaticEffectIncludingGranted(gameData, blocker,
                        MustBlockEachCombatEffect.class)
                || gameQueryService.hasAuraWithEffect(gameData, blocker, MustBlockEachCombatEffect.class)
                || gameQueryService.isNamedByStaticMustBlockSet(gameData, blocker);
    }

    private Optional<GameText> checkCompanionsAlsoBlock(GameData gameData, List<Permanent> defenderBattlefield,
                                                        List<BlockerAssignment> blockerAssignments) {
        Set<Integer> uniqueBlockerIndices = new LinkedHashSet<>();
        for (BlockerAssignment assignment : blockerAssignments) {
            uniqueBlockerIndices.add(assignment.blockerIndex());
        }
        List<Permanent> blockers = uniqueBlockerIndices.stream().map(defenderBattlefield::get).toList();
        for (Permanent blocker : blockers) {
            CantAttackOrBlockAloneEffect unmet = combatCompanionRestrictions.firstUnmet(gameData, blocker, false,
                    blockers);
            if (unmet != null) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, blocker), " "
                        + unmet.unmetText(false)));
            }
        }
        return Optional.empty();
    }

    private boolean hasCantAttackOrBlockAlone(GameData gameData, Permanent creature) {
        return combatCompanionRestrictions.isRestricted(gameData, creature, false);
    }

    /**
     * Returns {@code true} if the given creature has at least one Equipment attached to it.
     */

    /**
     * Records, for both creatures in a block, that they blocked or were blocked since their controllers' last upkeeps,
     * and the other creature among their opponents in this combat. Which creatures blocked or were blocked by which,
     * who controlled them and what they were as the block happened ("blocked or was blocked by a Zombie this turn") are
     * read from the block's {@code BlockEvent} in the turn history ({@code BlockHistory}).
     */
    private void recordCombatOpponents(GameData gameData, Permanent blocker, Permanent attacker) {
        recordCombatOpponent(gameData, blocker, attacker);
        recordCombatOpponent(gameData, attacker, blocker);
    }

    private void recordCombatOpponent(GameData gameData, Permanent creature, Permanent opponent) {
        creature.setBlockedOrWasBlockedSinceLastUpkeep(true);
        creature.setAttackedOrBlockedSinceLastUpkeep(true);
        gameData.combatBlockOpponentIdsThisCombat
                .computeIfAbsent(creature.getId(), k -> ConcurrentHashMap.newKeySet())
                .add(opponent.getId());
    }

    /** {@code blocker} blocking {@code attacker}, each with its characteristics as the block happens. */
    private BlockEvent.Block block(GameData gameData, Permanent blocker, Permanent attacker) {
        return new BlockEvent.Block(blocker.getId(), attacker.getId(), combatant(gameData, blocker),
                combatant(gameData, attacker));
    }

    private BlockEvent.Combatant combatant(GameData gameData, Permanent creature) {
        return new BlockEvent.Combatant(gameQueryService.getEffectiveSubtypes(gameData, creature),
                gameQueryService.getEffectiveColors(gameData, creature));
    }

}
