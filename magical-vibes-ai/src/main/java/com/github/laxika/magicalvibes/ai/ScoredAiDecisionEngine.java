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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * An AI that casts by score, from its hand and any other zone it may cast from: the Easy and Medium AIs. Its priority
 * flow is fixed — in its own main phase with an empty stack it plays a land, else casts the best-scored sorcery-speed
 * spell; in any priority window it then casts the best-scored instant whose window is open; otherwise it passes. A
 * subclass supplies only how much a spell is worth casting now ({@link #scoreCast}) and when an instant's window is
 * open ({@link #instantWindowOpen}); planning, paying and sending a cast from hand are the shared
 * {@link #buildSpellCastingPlan} / {@link #executeSpellCast}, and a cast from another zone is begun and answered step by
 * step ({@link #beginZoneCast}).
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
     * How much casting {@code card}, a hand card or a card as another zone casts it, is worth now; zero or less means
     * "don't cast it". Asked only for a card the AI can legally cast and afford.
     */
    protected abstract double scoreCast(GameData gameData, Card card);

    /** Whether now is a window this AI casts the instant {@code card} in. Asked before {@link #scoreCast}. */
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
            if (castBest(gameData, false)) {
                return;
            }
        }

        if (castBest(gameData, true)) {
            return;
        }

        send(() -> gameActions.handlePassPriority(new PassPriorityRequest()));
    }

    /**
     * Casts the best-scored spell the AI could cast from its hand or, as the engine lists them
     * ({@link #castableZoneCasts}), from another zone: an instant when {@code instants} (one that targets no spell and
     * whose window is open), else a non-land, non-instant card. Hand cards with no mana cost are skipped. A cast from
     * another zone is worth its spell less what its permission takes ({@link #zoneCastValue}); among equals one whose
     * permission ends this turn goes first, then the top of a library, the card earliest in hand, and a permission that
     * stays. A hand card that can't be planned or a cast the engine refuses leaves the next best cast from another zone.
     *
     * @return true if the spell was cast, its cast started or a mana ability opened a decision window
     */
    protected boolean castBest(GameData gameData, boolean instants) {
        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());
        List<ScoredCast> casts = new ArrayList<>();
        List<ScoredCast> afterHand = new ArrayList<>();
        for (ZoneCast cast : castableZoneCasts(gameData, virtualPool, instants)) {
            if (instants && !instantWindowOpen(gameData, cast.spell()) && !isLastWindow(gameData, cast)) continue;
            double score = zoneCastValue(gameData, cast, scoreCast(gameData, cast.spell()));
            (goesBeforeHand(gameData, cast) ? casts : afterHand).add(new ScoredCast(-1, cast, score));
        }
        casts.addAll(scoreHand(gameData, virtualPool, instants));
        casts.addAll(afterHand);
        casts.removeIf(cast -> cast.score() <= 0);
        // Stable, so equal scores keep the order above.
        casts.sort(Comparator.comparingDouble(ScoredCast::score).reversed());

        boolean handFailed = false;
        for (ScoredCast best : casts) {
            if (best.zoneCast() != null) {
                log.info("{}: Casting {}{} from {} (value={}) in game {}", logLabel(), instants ? "instant " : "",
                        best.zoneCast().spell().getName(), best.zoneCast().option().zone(),
                        String.format("%.1f", best.score()), gameId);
                if (beginZoneCast(gameData, best.zoneCast(), List.of())) {
                    return true;
                }
                continue;
            }
            if (handFailed) continue;
            SpellCastingPlan plan = buildSpellCastingPlan(gameData, best.handIndex(), null, false);
            if (plan == null) {
                handFailed = true;
                continue;
            }
            log.info("{}: Casting {}{}{} (value={}) in game {}", logLabel(), instants ? "instant " : "",
                    plan.card().getName(), plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "",
                    String.format("%.1f", best.score()), gameId);
            return instants ? executeInstantCast(gameData, plan) : executeSpellCast(gameData, plan, logLabel());
        }
        return false;
    }

    /** A cast and its score: the card at {@code handIndex}, or {@code zoneCast} when that isn't null. */
    private record ScoredCast(int handIndex, ZoneCast zoneCast, double score) {
    }

    private List<ScoredCast> scoreHand(GameData gameData, ManaPool virtualPool, boolean instants) {
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayer.getId(), List.of());
        Set<UUID> legalCastIds = legalHandCastIds(gameData, virtualPool);
        List<ScoredCast> casts = new ArrayList<>();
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
            casts.add(new ScoredCast(i, null, scoreCast(gameData, card)));
        }
        return casts;
    }

    /** Whether this is the AI's last main phase before the permission {@code cast} is made through ends. */
    private boolean isLastWindow(GameData gameData, ZoneCast cast) {
        return aiPlayer.getId().equals(gameData.activePlayerId) && gameData.currentStep == TurnStep.POSTCOMBAT_MAIN
                && endsThisTurn(gameData, cast);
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
