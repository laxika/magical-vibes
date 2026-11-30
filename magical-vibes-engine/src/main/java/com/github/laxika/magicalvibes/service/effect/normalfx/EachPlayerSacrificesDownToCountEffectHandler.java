package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingForcedSacrifice;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerSacrificesDownToCountEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@link EachPlayerSacrificesDownToCountEffect}. Each player chooses which matching
 * permanents to keep, then the excess permanents are sacrificed simultaneously.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EachPlayerSacrificesDownToCountEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final DestructionSupport destructionSupport;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerSacrificesDownToCountEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var downTo = (EachPlayerSacrificesDownToCountEffect) effect;
        List<UUID> ordered = orderedApnap(gameData, gameData.activePlayerId);
        List<UUID> autoSacrificeIds = new ArrayList<>();
        List<PendingForcedSacrifice> choosers = new ArrayList<>();

        for (UUID playerId : ordered) {
            if (!gameQueryService.canEffectCauseSacrifice(gameData, playerId, entry.getControllerId())) {
                continue;
            }
            List<Permanent> matching = matching(gameData, playerId, downTo);
            int toSacrifice = matching.size() - downTo.count();
            if (toSacrifice <= 0) {
                continue;
            }
            if (toSacrifice >= matching.size()) {
                matching.stream().map(Permanent::getId).forEach(autoSacrificeIds::add);
            } else if (downTo.choosesKept()) {
                List<Permanent> keepable = matching.stream()
                        .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                        .toList();
                if (keepable.size() <= downTo.count()) {
                    matching.stream().filter(permanent -> !keepable.contains(permanent))
                            .map(Permanent::getId).forEach(autoSacrificeIds::add);
                } else {
                    choosers.add(new PendingForcedSacrifice(playerId, downTo.count(),
                            matching.stream().map(Permanent::getId).toList()));
                }
            } else {
                List<UUID> sacrificeable = matching.stream()
                        .filter(permanent -> !gameQueryService.cantBeChosenToSacrifice(
                                gameData, permanent, downTo.filter()))
                        .map(Permanent::getId)
                        .toList();
                if (toSacrifice >= sacrificeable.size()) {
                    autoSacrificeIds.addAll(sacrificeable);
                } else {
                    choosers.add(new PendingForcedSacrifice(playerId, toSacrifice, sacrificeable));
                }
            }
        }

        if (autoSacrificeIds.isEmpty() && choosers.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.textCardText("No permanents to sacrifice for ", entry.getCard(), "."));
            return;
        }
        if (choosers.isEmpty()) {
            destructionSupport.performSimultaneousSacrifice(gameData, autoSacrificeIds);
        } else {
            if (downTo.choosesKept()) {
                beginNextKeepChoice(gameData, choosers, autoSacrificeIds);
            } else {
                destructionSupport.beginNextForcedSacrificeFromQueue(gameData, choosers, autoSacrificeIds);
            }
        }
        log.info("Game {} - {} sacrifices permanents down to {}", gameData.id, entry.getCard().getName(),
                downTo.count());
    }

    /**
     * Completes one player's keep choice: every matching permanent that player did not keep is added to the
     * sacrifices, and the next player is prompted or the sacrifices happen together.
     */
    public void completeKeepChoice(GameData gameData, List<UUID> keptIds,
                                   MultiPermanentChoiceContext.KeepForEachPlayerThenSacrificeRest context) {
        Set<UUID> kept = new HashSet<>(keptIds);
        List<UUID> allSacrificeIds = new ArrayList<>(context.accumulatedSacrificeIds());
        context.current().validPermanentIds().stream()
                .filter(permanentId -> !kept.contains(permanentId))
                .forEach(allSacrificeIds::add);

        if (!context.remainingChoosers().isEmpty()) {
            beginNextKeepChoice(gameData, context.remainingChoosers(), allSacrificeIds);
            return;
        }
        destructionSupport.performSimultaneousSacrifice(gameData, allSacrificeIds);
    }

    private void beginNextKeepChoice(GameData gameData, List<PendingForcedSacrifice> choosers,
                                     List<UUID> accumulatedSacrificeIds) {
        PendingForcedSacrifice next = choosers.getFirst();
        List<PendingForcedSacrifice> remaining = List.copyOf(choosers.subList(1, choosers.size()));
        playerInputService.beginMultiPermanentChoice(
                gameData,
                next.playerId(),
                next.validPermanentIds(),
                next.count(),
                new MultiPermanentChoiceContext.KeepForEachPlayerThenSacrificeRest(
                        next, remaining, accumulatedSacrificeIds),
                "Choose " + next.count() + " permanent" + (next.count() > 1 ? "s" : "") + " to keep.");
    }

    private List<Permanent> matching(GameData gameData, UUID playerId,
            EachPlayerSacrificesDownToCountEffect effect) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null || battlefield.isEmpty()) {
            return List.of();
        }
        return battlefield.stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, effect.filter()))
                .toList();
    }

    private List<UUID> orderedApnap(GameData gameData, UUID activePlayerId) {
        List<UUID> ordered = new ArrayList<>();
        if (gameData.orderedPlayerIds.contains(activePlayerId)) {
            ordered.add(activePlayerId);
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(activePlayerId)) {
                ordered.add(playerId);
            }
        }
        return ordered;
    }
}
