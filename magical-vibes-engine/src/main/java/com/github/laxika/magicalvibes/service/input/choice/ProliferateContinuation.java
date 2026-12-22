package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The permanents and players a player proliferates (CR 701.34a): each chosen permanent gets another counter of each
 * kind it already has, each chosen player another of each kind of theirs. A "proliferate, then proliferate again" asks
 * the next proliferate, state-based actions waiting until the last is done (CR 704.3), and ends with that prompt. A
 * proliferate made before combat damage is checked for lethality (Proliferatelink) carries on the parked combat damage
 * step itself; any other last proliferate ends keeping the priority passes after state-based actions.
 */
@Slf4j
@Component
public class ProliferateContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext.Proliferate> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final LifeSupport lifeSupport;
    private final PlayerInputService playerInputService;
    private final TurnProgressionService turnProgressionService;
    private final ObjectProvider<CombatDamageService> combatDamageService;

    public ProliferateContinuation(GameQueryService gameQueryService, GameLogService gameLogService,
                                   PermanentCounterSupport permanentCounterSupport, LifeSupport lifeSupport,
                                   PlayerInputService playerInputService,
                                   TurnProgressionService turnProgressionService,
                                   ObjectProvider<CombatDamageService> combatDamageService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.permanentCounterSupport = permanentCounterSupport;
        this.lifeSupport = lifeSupport;
        this.playerInputService = playerInputService;
        this.turnProgressionService = turnProgressionService;
        this.combatDamageService = combatDamageService;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext.Proliferate>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.Proliferate.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext.Proliferate context,
                          List<UUID> permanentIds) {
        UUID playerId = player.getId();
        int remainingProliferates = context.remainingCount() - 1;

        if (permanentIds.isEmpty()) {
            String logEntry = gameData.playerIdToName.get(playerId)
                    + " chooses not to proliferate any permanents or players.";
            gameLogService.append(gameData, GameLog.text(logEntry));
        } else {
            proliferate(gameData, playerId, permanentIds);
        }

        if (remainingProliferates > 0 && askNextProliferate(gameData, playerId, remainingProliferates)) {
            return Epilogue.NONE;
        }

        CombatDamageService combat = combatDamageService.getObject();
        if (combat.isParkedForProliferateLinks(gameData)) {
            if (!combat.continueAfterProliferateLink(gameData)) {
                turnProgressionService.handleCombatResult(combat.resolveCombatDamage(gameData), gameData);
            }
            return Epilogue.NONE;
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    private void proliferate(GameData gameData, UUID playerId, List<UUID> permanentIds) {
        List<Card> proliferatedCards = new ArrayList<>();
        List<String> proliferatedPlayers = new ArrayList<>();
        Map<UUID, Integer> loyaltyCountersPlacedByController = new HashMap<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null) {
                if (!gameQueryService.cantHaveCounters(gameData, perm)) {
                    proliferatePermanent(gameData, gameData.pendingEffectResolutionEntry,
                            playerId, perm, loyaltyCountersPlacedByController);
                }
                proliferatedCards.add(perm.getCard());
            } else if (gameData.playerIds.contains(permId)) {
                int playerCountersBefore = playerCounterTotal(gameData, permId);
                proliferatePlayer(gameData, playerId, permId, proliferatedPlayers);
                int playerCountersPut = playerCounterTotal(gameData, permId) - playerCountersBefore;
                if (playerCountersPut > 0 && gameData.pendingEffectResolutionEntry != null) {
                    gameData.pendingEffectResolutionEntry.addToStep(StepKind.PUT_COUNTERS,
                            new StepOutcome(playerCountersPut, List.of(), List.of(permId)));
                }
            }
        }

        if (!proliferatedCards.isEmpty()) {
            GameLog.Builder builder = GameLog.builder().text("Proliferate adds counters to ");
            for (int i = 0; i < proliferatedCards.size(); i++) {
                if (i > 0) {
                    builder.text(", ");
                }
                builder.card(proliferatedCards.get(i));
            }
            gameLogService.append(gameData, builder.text(".").build());
            log.info("Game {} - Proliferated {} permanents", gameData.id, proliferatedCards.size());
        }
        if (!proliferatedPlayers.isEmpty()) {
            gameLogService.append(gameData, GameLog.text("Proliferate adds counters to "
                    + String.join(", ", proliferatedPlayers) + "."));
            log.info("Game {} - Proliferated {} players", gameData.id, proliferatedPlayers.size());
        }
        loyaltyCountersPlacedByController.forEach((controllerId, count) ->
                permanentCounterSupport.fireLoyaltyCountersPutOnControlledPlaneswalkersTriggers(
                        gameData, controllerId, count));
    }

    /**
     * Asks {@code playerId} the next of a "proliferate, then proliferate again", among the permanents and players that
     * have counters now. Returns whether it asked: with none to choose it logs so and the proliferates are done.
     */
    private boolean askNextProliferate(GameData gameData, UUID playerId, int remainingProliferates) {
        List<UUID> eligiblePermanentIds = new ArrayList<>();
        gameData.forEachPermanent((pid, p) -> {
            if (p.getCounters().values().stream().anyMatch(count -> count > 0)
                    && !gameQueryService.cantBeChosen(gameData, p)) {
                eligiblePermanentIds.add(p.getId());
            }
        });
        List<UUID> eligiblePlayerIds = new ArrayList<>();
        for (UUID candidatePlayerId : gameData.playerIds) {
            if (playerCounterTotal(gameData, candidatePlayerId) > 0) {
                eligiblePlayerIds.add(candidatePlayerId);
            }
        }
        if (eligiblePermanentIds.isEmpty() && eligiblePlayerIds.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.text("Proliferate: no permanents or players with counters to choose."));
            return false;
        }
        MultiPermanentChoiceContext.Proliferate nextContext =
                new MultiPermanentChoiceContext.Proliferate(remainingProliferates);
        int maxCount = eligiblePermanentIds.size() + eligiblePlayerIds.size();
        if (eligiblePlayerIds.isEmpty()) {
            playerInputService.beginMultiPermanentChoice(gameData, playerId, eligiblePermanentIds,
                    maxCount, nextContext, "Proliferate: Choose permanents to add counters to.");
        } else {
            playerInputService.beginMultiPermanentOrPlayerChoice(gameData, playerId,
                    eligiblePermanentIds, eligiblePlayerIds, maxCount, nextContext,
                    "Proliferate: Choose permanents and/or players to add counters to.");
        }
        return true;
    }

    /**
     * Gives player {@code permId} another counter of each kind the player already has (CR 701.34a), put by the
     * proliferating player {@code playerId}.
     */
    private void proliferatePlayer(GameData gameData, UUID playerId, UUID permId, List<String> proliferatedPlayers) {
        boolean placed = false;
        for (PlayerCounterType kind : PlayerCounterType.values()) {
            if (gameData.playerCounterCount(permId, kind) > 0) {
                placed |= lifeSupport.givePlayerCounters(gameData, permId, kind, 1, "Proliferate", playerId) > 0;
            }
        }
        if (placed) {
            proliferatedPlayers.add(gameData.playerIdToName.get(permId));
        }
    }

    private static int playerCounterTotal(GameData gameData, UUID playerId) {
        int total = 0;
        for (PlayerCounterType kind : PlayerCounterType.values()) {
            total += gameData.playerCounterCount(playerId, kind);
        }
        return total;
    }

    private void proliferatePermanent(GameData gameData, StackEntry entry, UUID playerId, Permanent permanent,
                                      Map<UUID, Integer> loyaltyCountersPlacedByController) {
        int totalPlaced = 0;
        for (var counter : new ArrayList<>(permanent.getCounters().entrySet())) {
            CounterType counterType = counter.getKey();
            if (counter.getValue() <= 0
                    || (counterType == CounterType.PLUS_ONE_PLUS_ONE
                    && gameQueryService.cantHavePlusOnePlusOneCounters(gameData, permanent))
                    || (counterType == CounterType.MINUS_ONE_MINUS_ONE
                    && gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, permanent))) {
                continue;
            }
            int previousCount = permanent.getCounterCount(counterType);
            int placed = gameQueryService.replaceCounters(gameData, permanent, counterType, 1);
            if (placed <= 0) {
                continue;
            }
            permanent.setCounterCount(counterType, permanent.getCounterCount(counterType) + placed);
            permanentCounterSupport.notifySelfCountersPlaced(
                    gameData, null, permanent, counterType, previousCount, placed);
            totalPlaced += placed;
            if (counterType == CounterType.PLUS_ONE_PLUS_ONE) {
                permanentCounterSupport.recordPlusOnePlusOneCounterPlacedOnCreature(
                        gameData, permanent, playerId);
                permanentCounterSupport.recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
                        gameData, permanent, placed, playerId);
            } else if (counterType == CounterType.MINUS_ONE_MINUS_ONE) {
                permanentCounterSupport.fireMinusOneMinusOneCounterPutOnCreatureTriggers(
                        gameData, permanent, placed, playerId);
            } else if (counterType == CounterType.LOYALTY
                    && gameQueryService.isPlaneswalker(gameData, permanent)) {
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId != null) {
                    loyaltyCountersPlacedByController.merge(controllerId, placed, Integer::sum);
                }
                permanentCounterSupport.fireYouPutLoyaltyCountersTriggers(gameData, permanent, playerId, placed);
            }
        }
        if (totalPlaced > 0) {
            // Proliferatelink proliferates outside any resolving ability, so there is no entry to record it on.
            if (entry != null) {
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                entry.addToStep(StepKind.PUT_COUNTERS, new StepOutcome(totalPlaced, List.of(permanent.getId()),
                        controllerId == null ? List.of() : List.of(controllerId)));
            }
            gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                    playerId, totalPlaced));
        }
    }
}
