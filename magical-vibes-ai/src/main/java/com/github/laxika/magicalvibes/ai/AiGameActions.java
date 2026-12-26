package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.BottomCardsRequest;
import com.github.laxika.magicalvibes.networking.message.CombatDamageAssignedRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.networking.message.KeepHandRequest;
import com.github.laxika.magicalvibes.networking.message.MulliganRequest;
import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.networking.message.TapPermanentRequest;
import com.github.laxika.magicalvibes.service.CastOptionRequests;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The AI's adapter onto the engine's game-action API ({@link GameService}). It mirrors the
 * in-game subset of player actions the AI performs, unwrapping the wire request records the AI
 * already builds and invoking the matching {@link GameService} method for the (fixed) AI player.
 *
 * <p>A spell is cast only step by step ({@link #beginCast}): the engine asks, the AI answers.
 *
 * <p>This is the AI-side equivalent of what the backend {@code GameMessageHandler} does for human
 * players — but it lives in the AI module and speaks only to {@link GameService}, so the engine
 * never learns about message handlers or connections. The cast dispatch is NOT mirrored here:
 * both this adapter and the backend handler share {@link PlayCardRequestDispatchService}, so the
 * two can no longer drift apart field-by-field. Like the backend handler,
 * each method swallows {@link IllegalArgumentException}/{@link IllegalStateException} (an illegal
 * action is simply a no-op for the AI). The acting player is fixed; no transport connection is
 * involved in an AI action.
 */
@Slf4j
public class AiGameActions {

    private final UUID gameId;
    private final Player aiPlayer;
    private final GameService gameService;
    private final GameRegistry gameRegistry;
    private final PlayCardRequestDispatchService playCardRequestDispatchService;

    public AiGameActions(UUID gameId, Player aiPlayer, GameService gameService, GameRegistry gameRegistry) {
        this.gameId = gameId;
        this.aiPlayer = aiPlayer;
        this.gameService = gameService;
        this.gameRegistry = gameRegistry;
        // Stateless; constructed directly because AiGameActions is a per-game object, not a bean.
        this.playCardRequestDispatchService = new PlayCardRequestDispatchService(gameService);
    }

    private com.github.laxika.magicalvibes.model.GameContext decisionContext;

    public void beginDecision(com.github.laxika.magicalvibes.model.GameContext context) { decisionContext = context; }
    public void endDecision() { decisionContext = null; }

    private GameData game() {
        GameData gameData = gameRegistry.getActive(gameId);
        if (gameData == null || gameData.status == GameStatus.FINISHED) {
            return null;
        }
        if (decisionContext != null && !decisionContext.equals(gameData.session.context())) return null;
        return gameData;
    }

    public void handlePassPriority(PassPriorityRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.passPriority(gameData, aiPlayer);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected passPriority in game {}: {}", gameId, e.getMessage());
        }
    }

    /**
     * Special action (CR 116.2c): pays the "unless [that player] pays [cost] before that step"
     * obligation of {@code sourceCardId}'s delayed triggered ability against {@code affectedId}.
     */
    public void handlePayDelayedTriggerCost(UUID sourceCardId, UUID affectedId) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.payDelayedTriggerCost(gameData, aiPlayer, sourceCardId, affectedId);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected payDelayedTriggerCost in game {}: {}", gameId, e.getMessage());
        }
    }

    public void handleKeepHand(KeepHandRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.keepHand(gameData, aiPlayer);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected keepHand in game {}: {}", gameId, e.getMessage());
        }
    }

    public void handleMulligan(MulliganRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.mulligan(gameData, aiPlayer);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected mulligan in game {}: {}", gameId, e.getMessage());
        }
    }

    public void handleBottomCards(BottomCardsRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.bottomCards(gameData, aiPlayer, request.cardIndices());
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected bottomCards in game {}: {}", gameId, e.getMessage());
        }
    }

    /** Plays the land {@code landPlay} names, a special action with nothing to ask (CR 116.2a). */
    public void playLand(CastOption landPlay) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            playCardRequestDispatchService.dispatch(gameData, aiPlayer,
                    CastOptionRequests.of(landPlay, aiPlayer.getId()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Illegal action is a no-op for the AI; logged so fuzz failures show the engine's reason
            log.info("AI: engine rejected a land play from {} in game {}: {}", landPlay.zone(), gameId, e.getMessage());
        }
    }

    /**
     * Begins the cast {@code option} names, paying the alternative cost {@code alternativeCostId} names, its mana cost
     * when {@code null}; the engine asks for each of the cast's other choices in turn (CR 601.2b).
     */
    public void beginCast(CastOption option, String alternativeCostId) {
        beginCast(option, CastOptionRequests.of(option, aiPlayer.getId()), alternativeCostId);
    }

    /** As {@link #beginCast} for a card in a hand or the command zone, but naming no face, so the cast asks it. */
    public void beginCastAskingFace(CastOption option, String alternativeCostId) {
        beginCast(option, CastOptionRequests.of(option, aiPlayer.getId()).toBuilder().prototyped(null).xValue(null)
                        .build(),
                alternativeCostId);
    }

    private void beginCast(CastOption option, PlayCardRequest request, String alternativeCostId) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            playCardRequestDispatchService.dispatchStepwise(gameData, aiPlayer,
                    alternativeCostId == null ? request : request.withAlternativeCostId(alternativeCostId));
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected a cast from {} in game {}: {}", option.zone(), gameId, e.getMessage());
        }
    }

    /** Gives up the cast whose question the AI is being asked, its card back where it was (CR 734.1). */
    public void cancelCast() {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.cancelCast(gameData, aiPlayer);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected cancelling a cast in game {}: {}", gameId, e.getMessage());
        }
    }

    public void handleTapPermanent(TapPermanentRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.tapPermanent(gameData, aiPlayer, request.permanentIndex(), request.paymentIntent());
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected tapPermanent (index={}) in game {}: {}", request.permanentIndex(), gameId, e.getMessage());
        }
    }

    /**
     * Pure legality query — asks the engine whether the AI player could activate the given
     * ability right now, with mana affordability measured against {@code manaPool} (typically
     * the AI's virtual pool of producible mana). Mutates nothing and swallows nothing: the
     * engine's answer is the AI's answer, so AI strategies share the engine's legality rules
     * instead of re-implementing them.
     */
    public boolean canActivateAbility(GameData gameData, Permanent permanent, int abilityIndex, ManaPool manaPool) {
        return gameService.canActivateAbility(gameData, aiPlayer.getId(), permanent, abilityIndex, manaPool);
    }

    public boolean canActivateAbility(
            GameData gameData, Permanent permanent, int abilityIndex, ManaPool manaPool,
            UUID targetId, List<UUID> targetIds) {
        return gameService.canActivateAbility(
                gameData, aiPlayer.getId(), permanent, abilityIndex, manaPool, targetId, targetIds);
    }

    public int getActivatedAbilityAdditionalGenericCost(
            GameData gameData, Permanent permanent, int abilityIndex,
            UUID targetId, List<UUID> targetIds) {
        return gameService.getActivatedAbilityAdditionalGenericCost(
                gameData, aiPlayer.getId(), permanent, abilityIndex, targetId, targetIds);
    }

    /**
     * The AI's payment from {@code pool}, its pool or a copy of it, for {@code paidFor}, judged as the engine judges
     * it. Building it only reads the game: nothing is opened on a pool.
     */
    public ManaSpendContext manaSpendContext(GameData gameData, ManaPool pool, ManaPaidFor paidFor) {
        return gameService.manaSpendContext(gameData, aiPlayer.getId(), pool, paidFor);
    }

    /** Returns the activated abilities available on a permanent, in engine {@code abilityIndex} order. */
    public List<ActivatedAbility> getEffectiveActivatedAbilities(GameData gameData, Permanent permanent) {
        return gameService.getEffectiveActivatedAbilities(gameData, permanent);
    }

    public void handleActivateAbility(ActivateAbilityRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.activateAbility(gameData, aiPlayer, request.permanentIndex(), request.abilityIndex(), request.xValue(),
                    request.targetId(), request.targetZone(), request.targetIds(), request.damageAssignments(),
                    request.paymentIntent());
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected activateAbility (permanentIndex={}, abilityIndex={}) in game {}: {}",
                    request.permanentIndex(), request.abilityIndex(), gameId, e.getMessage());
        }
    }

    /**
     * Declares attackers, returning the engine's rejection reason or {@code null} when the
     * declaration was accepted. A rejection is an AI/engine legality disagreement rather than a
     * recoverable game event, so the caller both falls back to a legal declaration and surfaces
     * the reason.
     */
    public String handleDeclareAttackers(DeclareAttackersRequest request) {
        GameData gameData = game();
        if (gameData == null) return null;
        try {
            Map<Integer, UUID> attackTargets = null;
            if (request.attackTargets() != null) {
                attackTargets = new HashMap<>();
                for (var entry : request.attackTargets().entrySet()) {
                    attackTargets.put(entry.getKey(), UUID.fromString(entry.getValue()));
                }
            }
            gameService.declareAttackers(gameData, aiPlayer, request.attackerIndices(), attackTargets);
            return null;
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected declareAttackers in game {}: {}", gameId, e.getMessage());
            return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
    }

    /**
     * Declares blockers, returning the engine's rejection reason or {@code null} when the
     * declaration was accepted. A rejection is an AI/engine legality disagreement rather than a
     * recoverable game event, so the caller both falls back to a legal declaration and surfaces
     * the reason.
     */
    /**
     * {@code assignments}, or a declaration the engine's block restrictions and requirements accept when they refuse
     * them (CR 509.1c); nothing is declared.
     */
    public List<BlockerAssignment> requirementObeyingBlockers(List<BlockerAssignment> assignments) {
        GameData gameData = game();
        return gameData == null ? assignments : gameService.requirementObeyingBlockerDeclaration(gameData, assignments);
    }

    public String handleDeclareBlockers(DeclareBlockersRequest request) {
        GameData gameData = game();
        if (gameData == null) return null;
        try {
            gameService.declareBlockers(gameData, aiPlayer, request.blockerAssignments());
            return null;
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected declareBlockers in game {}: {}", gameId, e.getMessage());
            return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
    }

    /**
     * Applies the AI's answer to the active pending interaction — the AI-side twin of the
     * backend's single interaction-answer route. The {@link InteractionAnswer} shape carries
     * the payload; the engine's registry routes it to the active interaction's handler.
     */
    public void answerInteraction(InteractionAnswer answer) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            gameService.handleInteractionAnswer(gameData, aiPlayer, answer);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected {} in game {}: {}",
                    answer.getClass().getSimpleName(), gameId, e.getMessage());
        }
    }

    public void handleCombatDamageAssigned(CombatDamageAssignedRequest request) {
        GameData gameData = game();
        if (gameData == null) return;
        try {
            Map<UUID, Integer> assignments = new HashMap<>();
            for (var entry : request.damageAssignments().entrySet()) {
                assignments.put(UUID.fromString(entry.getKey()), entry.getValue());
            }
            gameService.handleCombatDamageAssigned(gameData, aiPlayer, request.attackerIndex(), assignments);
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.info("AI: engine rejected combatDamageAssigned in game {}: {}", gameId, e.getMessage());
        }
    }
}
