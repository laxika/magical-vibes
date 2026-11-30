package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingLossReplacement;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import com.github.laxika.magicalvibes.service.outcome.LossReplacer;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.service.trigger.TriggerJudge;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class GameOutcomeService {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final List<LossReplacer> lossReplacers;
    private final GameMutationCoordinator mutationCoordinator;
    private ConditionEvaluationService conditionEvaluationService;
    private PlayerInputService playerInputService;

    @Autowired
    void setConditionEvaluationService(@Lazy ConditionEvaluationService conditionEvaluationService) {
        this.conditionEvaluationService = conditionEvaluationService;
    }

    @Autowired
    void setPlayerInputService(@Lazy PlayerInputService playerInputService) {
        this.playerInputService = playerInputService;
    }

    public GameOutcomeService(GameQueryService gameQueryService,
                              GameLogService gameLogService,
                              @Lazy List<LossReplacer> lossReplacers,
                              GameMutationCoordinator mutationCoordinator) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        // @Lazy: a replacer reaches deep into the engine (removal, life, graveyard) and those
        // paths lead back here, so the list resolves on first use rather than at construction.
        this.lossReplacers = lossReplacers;
        this.mutationCoordinator = mutationCoordinator;
    }

    /**
     * The single gate every game loss goes through (CR 104.3).
     *
     * <p>Any code about to finish the game because a player lost must ask this first and act on
     * the answer — only {@link LossOutcome#LOSES} means the loss actually happens. Running the
     * chain in one place is the point: it applies the blanket "can't lose" effects, then the
     * prevention that only {@code reason} allows, then every registered {@link LossReplacer}, in
     * that order. Hand-rolling any part of it is how a call site ends up honoring Platinum Angel
     * but silently ignoring Lich's Mirror.
     *
     * <p>This method never logs and never finishes the game. Callers word their own message
     * (they each have a different one) and own the win/draw decision that follows.
     */
    public LossOutcome resolveLoss(GameData gameData, UUID losingPlayerId, LossReason reason) {
        return resolveLoss(gameData, losingPlayerId, reason, null);
    }

    private LossOutcome resolveLoss(GameData gameData, UUID losingPlayerId, LossReason reason, UUID chosenSourceId) {
        if (losingPlayerId == null || !gameData.playerIds.contains(losingPlayerId)) {
            return LossOutcome.PREVENTED;
        }
        if (!gameQueryService.canPlayerLoseGame(gameData, losingPlayerId)) {
            return LossOutcome.PREVENTED;
        }
        // Phyrexian Unlife stops only the 0-or-less-life loss; poison and everything else land.
        if (reason == LossReason.LIFE && !gameQueryService.canPlayerLoseFromLife(gameData, losingPlayerId)) {
            return LossOutcome.PREVENTED;
        }
        for (LossReplacer replacer : lossReplacers) {
            if (replacer.replacesBeforeLoss(gameData, losingPlayerId, reason)) {
                return LossOutcome.REPLACED;
            }
        }
        return replaceLoss(gameData, losingPlayerId, reason, chosenSourceId)
                ? LossOutcome.REPLACED : LossOutcome.LOSES;
    }

    /**
     * Applies the loss replacement of {@code sourceId}, chosen by the losing player in the prompt
     * {@link #replaceLoss} opened (CR 616.1). If that source's replacement no longer applies, the remaining ones are
     * offered again; if none applies, the player's loss is judged again by the next state-based check.
     */
    public void applyChosenLossReplacement(GameData gameData, UUID losingPlayerId, UUID sourceId, LossReason reason) {
        replaceLoss(gameData, losingPlayerId, reason, sourceId);
    }

    /**
     * Replaces the loss with one of the loss replacements that apply (CR 614.1, 616.1): every {@link LossReplacer}'s
     * sources are gathered; one applies unasked, and with several the losing player chooses which applies, a permanent
     * choice answered by {@link #applyChosenLossReplacement}. {@code chosenSourceId} is a source already chosen (the
     * answer, or a replacement resumed after its Lich's Duel Mastery questions), applied without a new choice while
     * it still applies.
     *
     * @return {@code true} when the loss was replaced or waits for the player's choice
     */
    private boolean replaceLoss(GameData gameData, UUID losingPlayerId, LossReason reason, UUID chosenSourceId) {
        List<LossReplacementOption> options = new ArrayList<>();
        for (LossReplacer replacer : lossReplacers) {
            for (Permanent source : replacer.sources(gameData, losingPlayerId, reason)) {
                options.add(new LossReplacementOption(replacer, source));
            }
        }
        if (options.isEmpty()) {
            return false;
        }
        if (chosenSourceId != null) {
            for (LossReplacementOption option : options) {
                if (option.source().getId().equals(chosenSourceId)) {
                    if (option.replacer().replace(gameData, losingPlayerId, option.source(), reason)) {
                        return true;
                    }
                    options.remove(option);
                    break;
                }
            }
        }
        if (gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null
                && gameData.interaction.permanentChoiceContext()
                instanceof PermanentChoiceContext.LossReplacementChoice pending
                && pending.playerId().equals(losingPlayerId)) {
            return true;
        }
        if (options.size() > 1 && playerInputService != null) {
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.LossReplacementChoice(losingPlayerId, reason.name()));
            playerInputService.beginRulePermanentChoice(gameData, losingPlayerId,
                    options.stream().map(option -> option.source().getId()).toList(),
                    gameData.interaction.permanentChoiceContext(),
                    "Choose which replacement effect applies to your loss of the game.");
            return true;
        }
        for (LossReplacementOption option : options) {
            if (option.replacer().replace(gameData, losingPlayerId, option.source(), reason)) {
                return true;
            }
        }
        return false;
    }

    /** One loss replacement that applies: its replacer and the permanent it belongs to. */
    private record LossReplacementOption(LossReplacer replacer, Permanent source) {}

    /**
     * Resolves again the game loss whose replacement waited for the questions of a Lich's Duel Mastery sacrifice
     * ({@link GameData#pendingLossReplacement}) once they are answered: the replacement now runs, and its life change's
     * sacrifice performs the answered batch. A player whose loss is no longer replaced loses.
     */
    public void resumeLossReplacement(GameData gameData) {
        PendingLossReplacement pending = gameData.pendingLossReplacement;
        if (pending == null || gameData.gameResult != null
                || gameData.pendingDepartureBatch != null && gameData.pendingDepartureBatch.isAwaitingAnswer()) {
            return;
        }
        gameData.pendingLossReplacement = null;
        UUID losingPlayerId = pending.playerId();
        if (resolveLoss(gameData, losingPlayerId, LossReason.valueOf(pending.reason()), pending.sourceId())
                == LossOutcome.LOSES) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(losingPlayerId) + " loses the game."));
            declareWinner(gameData, gameQueryService.getOpponentId(gameData, losingPlayerId));
        }
    }

    /**
     * Whether {@code winnerId} may win outright from a "you win the game" effect.
     *
     * <p>Deliberately NOT routed through {@link #resolveLoss}: a win effect ends the game
     * immediately instead of making the opponent lose, so there is no loss event for a
     * {@link LossReplacer} to replace. Per the Lich's Mirror ruling, "Lich's Mirror has no effect
     * if a spell or ability (such as the one from Helix Pinnacle) states that a player 'wins the
     * game.' If a player wins the game, the game ends immediately."
     *
     * <p>A win is stopped by the winner's own "can't win the game" ({@code CantWinGameEffect}) or by an
     * opponent's "can't lose the game and your opponents can't win the game" (Platinum Angel). An
     * opponent's plain "you can't lose the game" does not stop a win effect (CR 104.2b).
     */
    public boolean canPlayerWinGame(GameData gameData, UUID winnerId) {
        return !gameQueryService.playerHasCantWinGameEffect(gameData, winnerId)
                && !gameQueryService.opponentPreventsWinningGame(gameData, winnerId);
    }

    public boolean checkWinCondition(GameData gameData) {
        if (gameData.gameResult != null) return true;
        if (gameData.deferPlayerLossCheck) return false;
        java.util.Map<UUID, LossReason> candidates = new java.util.LinkedHashMap<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            boolean commanderDamage = gameData.format == com.github.laxika.magicalvibes.model.DeckFormat.COMMANDER
                    && gameData.commanderDamageReceived.getOrDefault(playerId, java.util.Map.of()).values().stream().anyMatch(damage -> damage >= 21);
            if (gameData.playersAttemptedDrawFromEmptyLibrary.contains(playerId)
                    && gameData.status != GameStatus.MULLIGAN) candidates.put(playerId, LossReason.EMPTY_LIBRARY);
            else if (commanderDamage) candidates.put(playerId, LossReason.COMMANDER_DAMAGE);
            else if (gameData.playerPoisonCounters.getOrDefault(playerId, 0) >= 10) candidates.put(playerId, LossReason.POISON);
            else if (gameData.getLife(playerId) <= 0) candidates.put(playerId, LossReason.LIFE);
        }
        List<UUID> losers = new ArrayList<>();
        boolean replaced = false;
        for (var candidate : candidates.entrySet()) {
            UUID player = candidate.getKey();
            LossReason reason = candidate.getValue();
            if (reason == LossReason.EMPTY_LIBRARY) gameData.playersAttemptedDrawFromEmptyLibrary.remove(player);
            LossOutcome outcome = resolveLoss(gameData, player, reason);
            if (outcome == LossOutcome.LOSES) losers.add(player);
            if (outcome == LossOutcome.REPLACED && !gameData.interaction.isAwaitingInput()) replaced = true;
        }
        // A replaced loss leaves the state changed (the replacer may have reset life or exiled a
        // permanent), so any other loss that now holds is evaluated before reporting "no game end".
        if (losers.isEmpty()) return replaced && checkWinCondition(gameData);
        if (losers.size() == gameData.playerIds.size()) {
            declareDraw(gameData);
            return true;
        }
        UUID loser = losers.getFirst();
        UUID winner = gameQueryService.getOpponentId(gameData, loser);
        firePlayerLosesGameTriggers(gameData, loser);
        if (!gameData.simulation) {
            String reason = switch (candidates.get(loser)) {
                case COMMANDER_DAMAGE -> " loses to commander damage! ";
                case POISON -> " has 10 poison counters and loses! ";
                default -> " has been defeated! ";
            };
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(loser) + reason
                    + gameData.playerIdToName.get(winner) + " wins!"));
        }
        finish(gameData, GameEventFact.GameResult.WIN, winner, GameEventAudience.allPlayers());
        return true;
    }

    public void declareWinner(GameData gameData, UUID winnerId) {
        if (gameData.gameResult != null) {
            return;
        }
        // "Whenever a player loses the game" triggers (e.g. Withengar Unbound).
        // In 2-player the loser is the winner's opponent.
        firePlayerLosesGameTriggers(gameData, gameQueryService.getOpponentId(gameData, winnerId));
        if (gameData.simulation) {
            finish(gameData, GameEventFact.GameResult.WIN, winnerId,
                    GameEventAudience.allPlayers());
            return;
        }

        String winnerName = gameData.playerIdToName.get(winnerId);

        String logEntry = winnerName + " wins the game!";
        gameLogService.append(gameData, GameLog.text(logEntry));

        finish(gameData, GameEventFact.GameResult.WIN, winnerId,
                GameEventAudience.allPlayers());

        log.info("Game {} - {} wins!", gameData.id, winnerName);
    }

    /**
     * All remaining players lose simultaneously (CR 104.4a) — e.g. Triskaidekaphobia when every
     * player has exactly 13 life. Ends the game with no winner ({@code GameOverMessage} nulls).
     */
    public void declareDraw(GameData gameData) {
        if (gameData.gameResult != null) {
            return;
        }
        if (gameData.simulation) {
            finish(gameData, GameEventFact.GameResult.DRAW, null,
                    GameEventAudience.allPlayers());
            return;
        }

        gameLogService.append(gameData, GameLog.text("The game is a draw."));
        finish(gameData, GameEventFact.GameResult.DRAW, null,
                GameEventAudience.allPlayers());

        log.info("Game {} - draw", gameData.id);
    }

    /**
     * {@code losingPlayerId} lost the game: the "whenever a player loses the game" abilities (Withengar Unbound) trigger
     * on the event. This engine is two-player and the game ends as a player loses, so they go on the stack but the game
     * finishes before they can resolve; a simulation doesn't emit the event.
     */
    private void firePlayerLosesGameTriggers(GameData gameData, UUID losingPlayerId) {
        if (gameData.simulation || losingPlayerId == null) {
            return;
        }
        gameData.rulesEvents.occur(new ActionEvent.LostGame(losingPlayerId));
    }

    /**
     * Closes a runtime game without a rules result or outbound game-over message.
     */
    public void abandon(GameData gameData) {
        finish(gameData, GameEventFact.GameResult.ABANDONED, null,
                GameEventAudience.internalOnly());
    }

    private void finish(
            GameData gameData,
            GameEventFact.GameResult result,
            UUID winnerId,
            GameEventAudience audience) {
        if (gameData.gameResult != null) {
            return;
        }
        gameData.gameResult = result;
        gameData.winnerPlayerId = winnerId;
        gameData.status = GameStatus.FINISHED;

        if (!gameData.simulation) {
            mutationCoordinator.emit(gameData,
                    gameData.session.isRoot(gameData)
                            ? new GameEventFact.GameEnded(result, winnerId)
                            : new GameEventFact.SubgameEnded(result, winnerId),
                    audience);
        }
    }
}
