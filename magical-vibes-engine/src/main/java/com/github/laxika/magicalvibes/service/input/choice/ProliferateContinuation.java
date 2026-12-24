package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlannedCounterReplacementSupport;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The permanents and players a player proliferates (CR 701.34a): each chosen permanent gets another counter of each
 * kind it already has, each chosen player another of each kind of theirs, all put by the proliferating player once the
 * controllers of the permanents and the players have ordered the replacements of their counters (CR 616.1). A
 * "proliferate, then proliferate again" asks the next proliferate, state-based actions waiting until the last is done (CR 704.3), and ends
 * with that prompt. A proliferate made before combat damage is checked for lethality (Proliferatelink) carries on the
 * parked combat damage step itself; any other last proliferate ends keeping the priority passes after state-based
 * actions.
 */
@Slf4j
@Component
public class ProliferateContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext.Proliferate> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final PlannedCounterReplacementSupport plannedCounterReplacementSupport;
    private final LifeSupport lifeSupport;
    private final PlayerInputService playerInputService;
    private final TurnProgressionService turnProgressionService;
    private final ObjectProvider<CombatDamageService> combatDamageService;

    public ProliferateContinuation(GameQueryService gameQueryService, GameLogService gameLogService,
                                   PermanentCounterSupport permanentCounterSupport,
                                   PlannedCounterReplacementSupport plannedCounterReplacementSupport,
                                   LifeSupport lifeSupport,
                                   PlayerInputService playerInputService,
                                   TurnProgressionService turnProgressionService,
                                   ObjectProvider<CombatDamageService> combatDamageService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.permanentCounterSupport = permanentCounterSupport;
        this.plannedCounterReplacementSupport = plannedCounterReplacementSupport;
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
            return goOn(gameData, playerId, remainingProliferates);
        }

        ChoiceContext.AfterPlannedCounters.Proliferate proliferate =
                new ChoiceContext.AfterPlannedCounters.Proliferate(playerId, permanentIds, remainingProliferates);
        Optional<List<ChoiceContext.PlannedCounters>> counters = plannedCounterReplacementSupport.applyReplacements(
                gameData, countersToPut(gameData, playerId, permanentIds), proliferate);
        return counters.isEmpty() ? Epilogue.PUBLISH_STATE
                : putCountersAndGoOn(gameData, proliferate, counters.get());
    }

    /** Puts {@code counters}, the chosen permanents' with their replacements applied, and goes on proliferating. */
    Epilogue putCountersAndGoOn(GameData gameData, ChoiceContext.AfterPlannedCounters.Proliferate proliferate,
                                List<ChoiceContext.PlannedCounters> counters) {
        proliferate(gameData, proliferate.chosenIds(), counters);
        return goOn(gameData, proliferate.playerId(), proliferate.remainingProliferates());
    }

    /** Asks the next of the {@code remainingProliferates}, or ends the last one. */
    private Epilogue goOn(GameData gameData, UUID playerId, int remainingProliferates) {
        if (remainingProliferates > 0 && askNextProliferate(gameData, playerId, remainingProliferates)) {
            return Epilogue.NONE;
        }

        if (combatDamageService.getObject().isParkedWithDamageDealt(gameData)) {
            return goOnWithCombatDamage(gameData);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    /**
     * Goes on with the parked combat damage step whose damage was dealt, once a player has made the choice about the
     * damage's results it waited for. Combat damage that used the stack is still resolving then, and so does that
     * resolution go on.
     */
    Epilogue goOnWithCombatDamage(GameData gameData) {
        CombatResult result = combatDamageService.getObject().resolveCombatDamage(gameData);
        if (gameData.pendingEffectResolutionEntry != null) {
            return gameData.interaction.isAwaitingInput() ? Epilogue.PUBLISH_STATE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }
        turnProgressionService.handleCombatResult(result, gameData);
        return Epilogue.NONE;
    }

    /**
     * One more counter of each kind each chosen permanent or player has, put by {@code playerId}, before
     * replacements.
     */
    private List<ChoiceContext.PlannedCounters> countersToPut(GameData gameData, UUID playerId,
                                                              List<UUID> chosenIds) {
        List<ChoiceContext.PlannedCounters> counters = new ArrayList<>();
        for (UUID chosenId : chosenIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, chosenId);
            if (permanent != null) {
                permanent.getCounters().forEach((type, count) -> {
                    if (count > 0) {
                        counters.add(new ChoiceContext.PlannedCounters(chosenId, type, 1, playerId));
                    }
                });
            } else if (gameData.playerIds.contains(chosenId)) {
                for (PlayerCounterType kind : PlayerCounterType.values()) {
                    if (gameData.playerCounterCount(chosenId, kind) > 0) {
                        counters.add(ChoiceContext.PlannedCounters.onPlayer(chosenId, kind, 1, playerId));
                    }
                }
            }
        }
        return counters;
    }

    private void proliferate(GameData gameData, List<UUID> chosenIds,
                             List<ChoiceContext.PlannedCounters> counters) {
        // Proliferatelink proliferates outside any resolving ability, so there is no entry to record it on.
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        permanentCounterSupport.putPlannedCounters(gameData, counters).forEach((permanentId, count) -> {
            if (entry != null) {
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanentId);
                entry.addToStep(StepKind.PUT_COUNTERS, new StepOutcome(count, List.of(permanentId),
                        controllerId == null ? List.of() : List.of(controllerId)));
            }
        });
        Map<UUID, Integer> putOnPlayers = lifeSupport.putPlannedPlayerCounters(gameData, counters,
                GameText.plain("Proliferate"));
        List<Card> proliferatedCards = new ArrayList<>();
        List<String> proliferatedPlayers = new ArrayList<>();
        for (UUID permId : chosenIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null) {
                proliferatedCards.add(perm.getCard());
            } else if (putOnPlayers.containsKey(permId)) {
                proliferatedPlayers.add(gameData.playerIdToName.get(permId));
                if (entry != null) {
                    entry.addToStep(StepKind.PUT_COUNTERS,
                            new StepOutcome(putOnPlayers.get(permId), List.of(), List.of(permId)));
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

    private static int playerCounterTotal(GameData gameData, UUID playerId) {
        int total = 0;
        for (PlayerCounterType kind : PlayerCounterType.values()) {
            total += gameData.playerCounterCount(playerId, kind);
        }
        return total;
    }
}
