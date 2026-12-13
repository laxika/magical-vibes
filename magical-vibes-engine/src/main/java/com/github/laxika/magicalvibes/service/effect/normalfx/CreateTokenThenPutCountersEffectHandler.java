package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingTokenCounters;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenThenPutCountersEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;

/** Creates the token and puts the counters on the tokens created by that same resolution. */
@Component
@RequiredArgsConstructor
public class CreateTokenThenPutCountersEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final PermanentCounterSupport permanentCounterSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenThenPutCountersEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenThenPutCountersEffect) effect;
        // Resolved again once a player has ordered their replacements: it goes on with that player, whose ordered
        // tokens are created now, so those before them don't create again, and with the amounts it read before.
        UUID orderingPlayer = PermanentControlSupport.resumedTokenCreator(gameData);
        PendingTokenCounters pending = orderingPlayer == null ? null : gameData.pendingTokenCounters;
        gameData.pendingTokenCounters = null;
        // Every amount is read once, before any token is made (CR 608.2h).
        Map<UUID, Integer> counterAmounts = pending != null ? pending.amounts() : readAmounts(gameData, entry, e);
        Map<UUID, List<UUID>> created = new LinkedHashMap<>(pending != null ? pending.created() : Map.of());
        List<UUID> players = List.copyOf(counterAmounts.keySet());
        int first = orderingPlayer == null ? 0 : Math.max(0, players.indexOf(orderingPlayer));
        // Every player's tokens enter at the same time (CR 101.4), as one event of a simultaneous token entry.
        boolean together = players.size() > 1;
        if (together) {
            gameData.beginSimultaneousTokenEntry();
        }
        try {
            for (UUID playerId : players.subList(first, players.size())) {
                gameData.hideSimultaneousTokenEntryTokens();
                List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                        gameData, playerId, e.tokenTemplate(), entry.getCard().getSetCode());
                if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
                    gameData.pendingTokenCounters = new PendingTokenCounters(counterAmounts, created);
                    return;
                }
                entry.getCreatedPermanentIds().addAll(createdIds);
                created.put(playerId, createdIds);
            }
        } finally {
            if (together) {
                gameData.endSimultaneousTokenEntry();
            }
        }
        // Every token is on the battlefield before any player puts counters on theirs ("then"), the event an earlier
        // run of this step kept open for an answer included.
        gameData.endSimultaneousTokenEntryPausedIn(entry);
        created.forEach((playerId, createdIds) -> putCounters(gameData, entry, e, playerId, createdIds,
                counterAmounts.getOrDefault(playerId, 0)));
    }

    /** Each creating player's counter amount, read from their point of view, in creation order. */
    private Map<UUID, Integer> readAmounts(GameData gameData, StackEntry entry, CreateTokenThenPutCountersEffect e) {
        Permanent source = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        AmountContext context = AmountContext.forStackEntry(entry, source);
        Map<UUID, Integer> counterAmounts = new LinkedHashMap<>();
        for (UUID playerId : subjectResolutionService.players(gameData, entry, e, e.tokenTemplate().controller())) {
            counterAmounts.put(playerId,
                    amountEvaluationService.evaluate(gameData, e.amount(), context.withControllerId(playerId)));
        }
        return counterAmounts;
    }

    /** {@code playerId} puts {@code counterAmount} counters on each of the tokens they created. */
    private void putCounters(GameData gameData, StackEntry entry, CreateTokenThenPutCountersEffect e, UUID playerId,
                             List<UUID> createdIds, int counterAmount) {
        if (counterAmount <= 0) {
            return;
        }
        for (UUID createdId : createdIds) {
            Permanent token = gameQueryService.findPermanentById(gameData, createdId);
            if (token != null && !gameQueryService.cantHaveCounters(gameData, token)) {
                // The player who creates the token is the one who puts the counters on it.
                permanentCounterSupport.placeCounterOnPermanentForPlayer(
                        gameData, entry, token, e.counterType(), counterAmount, playerId);
            }
        }
    }
}
