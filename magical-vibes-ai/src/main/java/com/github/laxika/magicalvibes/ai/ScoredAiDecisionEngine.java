package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * An AI that casts from its hand by score: the Easy and Medium AIs. Its priority flow is fixed — in its own main
 * phase with an empty stack it plays a land, else casts the best-scored sorcery-speed spell; in any priority window
 * it then casts the best-scored instant whose window is open; otherwise it passes. A subclass supplies only how much
 * a hand card is worth casting now ({@link #scoreHandCast}) and when an instant's window is open
 * ({@link #instantWindowOpen}); planning, paying and sending the cast are the shared
 * {@link #buildSpellCastingPlan} / {@link #executeSpellCast}.
 */
@Slf4j
public abstract class ScoredAiDecisionEngine extends AiDecisionEngine {

    protected ScoredAiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
                                     AiGameActions gameActions, GameQueryService gameQueryService,
                                     BlockLegalityService blockLegalityService,
                                     CombatAttackService combatAttackService,
                                     GameActionAvailabilityService actionAvailabilityService,
                                     CastingCostService castingCostService,
                                     CastingPermissionService castingPermissionService,
                                     TargetValidationService targetValidationService,
                                     TargetLegalityService targetLegalityService) {
        super(gameId, aiPlayer, gameRegistry, gameActions, gameQueryService, blockLegalityService,
                combatAttackService, actionAvailabilityService, castingCostService, castingPermissionService,
                targetValidationService, targetLegalityService);
    }

    /**
     * How much casting {@code card} from hand is worth now; zero or less means "don't cast it". Asked only for a card
     * the AI can legally cast and afford, and among equal scores the card earliest in hand wins.
     */
    protected abstract double scoreHandCast(GameData gameData, Card card);

    /** Whether now is a window this AI casts the instant {@code card} in. Asked before {@link #scoreHandCast}. */
    protected abstract boolean instantWindowOpen(GameData gameData, Card card);

    /** The prefix of this AI's cast log lines, e.g. {@code "AI (Easy)"}. */
    protected abstract String logLabel();

    @Override
    protected void handleGameState(GameData gameData) {
        if (!hasPriority(gameData)) {
            return;
        }

        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean isActivePlayer = aiPlayer.getId().equals(gameData.activePlayerId);

        if (isMainPhase && isActivePlayer && gameData.stack.isEmpty()) {
            if (tryPlayLand(gameData)) {
                return;
            }
            if (castBestFromHand(gameData, false)) {
                return;
            }
        }

        if (castBestFromHand(gameData, true)) {
            return;
        }

        send(() -> gameActions.handlePassPriority(new PassPriorityRequest()));
    }

    /**
     * Casts the best-scored castable hand card: an instant when {@code instants} (one that targets no spell and whose
     * window is open), else a non-land, non-instant card. Cards with no mana cost are skipped.
     *
     * @return true if the spell was cast or a mana ability opened a decision window
     */
    protected boolean castBestFromHand(GameData gameData, boolean instants) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) {
            return false;
        }

        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        Set<UUID> legalCastIds = legalHandCastIds(gameData, virtualPool);

        int bestIndex = -1;
        double bestScore = 0;
        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (instants) {
                if (!card.hasType(CardType.INSTANT)) continue;
            } else if (card.hasType(CardType.LAND) || card.hasType(CardType.INSTANT)) {
                continue;
            }
            if (gameData.baseManaCostOf(card) == null) continue;
            if (instants && EffectResolution.needsSpellTarget(card)) continue;
            if (!isSpellCastable(gameData, card, virtualPool, legalCastIds)) continue;
            if (instants && !instantWindowOpen(gameData, card)) continue;

            double score = scoreHandCast(gameData, card);
            if (score > bestScore) {
                bestIndex = i;
                bestScore = score;
            }
        }
        if (bestIndex < 0) {
            return false;
        }

        SpellCastingPlan plan = buildSpellCastingPlan(gameData, bestIndex, null, false);
        if (plan == null) {
            return false;
        }
        log.info("{}: Casting {}{}{} (value={}) in game {}", logLabel(), instants ? "instant " : "",
                plan.card().getName(), plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "",
                String.format("%.1f", bestScore), gameId);
        return instants ? executeInstantCast(gameData, plan) : executeSpellCast(gameData, plan, logLabel());
    }

    /**
     * {@link #executeSpellCast} for an instant, logging a silent failure in one short line
     * ({@code "<logLabel>: Instant cast failed silently"}) that the fuzz log watcher doesn't treat as a legality
     * disagreement.
     */
    private boolean executeInstantCast(GameData gameData, SpellCastingPlan plan) {
        CastOutcome outcome = sendPlannedCast(gameData, plan, true);
        if (outcome != CastOutcome.SENT) {
            return outcome == CastOutcome.PAUSED;
        }
        if (!plannedCastStarted(gameData, plan)) {
            log.warn("{}: Instant cast failed silently in game {}", logLabel(), gameId);
            return false;
        }
        return true;
    }
}
