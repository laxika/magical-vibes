package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MandatoryLoopWatch;
import com.github.laxika.magicalvibes.model.StackEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Makes the game a draw when it is in a loop of mandatory actions (CR 104.4b).
 *
 * <p>Each stack object gets a depth: one more than that of the object whose resolution led to it. A burst of any number
 * of triggers from one event shares one depth, so only objects that keep leading to new ones get deep. Everything a
 * player does except passing priority starts the count again, answering a prompt included, since a loop with an optional
 * action is no draw. At {@link #LOOP_DEPTH} the game is a draw, unless the players have less of something than when the
 * count began: that loop uses something up and may end by itself (each time around a player loses 1 life), so it is
 * counted again from there.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MandatoryLoopService {

    /** How many stack objects in a row must have led to one another before they count as a loop. */
    static final int LOOP_DEPTH = 500;

    /** The poison counters that make a player lose (CR 104.3d); more bring no ending closer. */
    private static final int LETHAL_POISON = 10;

    private final GameOutcomeService gameOutcomeService;

    /**
     * Counts {@code entry}, which is about to resolve, and ends the game in a draw if it is part of a mandatory loop.
     *
     * @return whether the game ended, so {@code entry} doesn't resolve
     */
    public boolean endsInDraw(GameData gameData, StackEntry entry) {
        MandatoryLoopWatch watch = gameData.mandatoryLoopWatch;
        if (watch == null || watch.turnNumber() != gameData.turnNumber || watch.step() != gameData.currentStep) {
            watch = begin(gameData);
        }
        int newDepth = watch.resolvingDepth() + 1;
        for (StackEntry onStack : List.copyOf(gameData.stack)) {
            if (onStack.getMandatoryDepth() == 0) {
                onStack.setMandatoryDepth(newDepth);
            }
        }
        if (entry.getMandatoryDepth() >= LOOP_DEPTH) {
            if (!usedSomethingUp(watch.resources(), resources(gameData))) {
                log.info("Game {} - loop of mandatory actions at {}", gameData.id, entry.getDescription());
                gameOutcomeService.declareDraw(gameData);
                return true;
            }
            gameData.restartMandatoryLoopWatch();
            watch = begin(gameData);
            entry.setMandatoryDepth(1);
        }
        gameData.mandatoryLoopWatch = new MandatoryLoopWatch(watch.turnNumber(), watch.step(),
                entry.getMandatoryDepth(), watch.resources());
        return false;
    }

    private static MandatoryLoopWatch begin(GameData gameData) {
        return new MandatoryLoopWatch(gameData.turnNumber, gameData.currentStep, 0, resources(gameData));
    }

    private static boolean usedSomethingUp(List<Integer> before, List<Integer> now) {
        for (int i = 0; i < before.size(); i++) {
            if (now.get(i) < before.get(i)) {
                return true;
            }
        }
        return false;
    }

    /**
     * What each player has that a loop can use up. A player who is still in the game at 0 life or with ten poison
     * counters can't lose to them, so going further doesn't count.
     */
    private static List<Integer> resources(GameData gameData) {
        List<Integer> resources = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            resources.add(Math.max(0, gameData.playerLifeTotals.getOrDefault(playerId, 0)));
            resources.add(Math.max(0, LETHAL_POISON - gameData.playerPoisonCounters.getOrDefault(playerId, 0)));
            resources.add(gameData.playerDecks.getOrDefault(playerId, List.of()).size());
            resources.add(gameData.playerHands.getOrDefault(playerId, List.of()).size());
            resources.add(gameData.playerGraveyards.getOrDefault(playerId, List.of()).size());
            resources.add(gameData.playerBattlefields.getOrDefault(playerId, List.of()).size());
        }
        return List.copyOf(resources);
    }
}
