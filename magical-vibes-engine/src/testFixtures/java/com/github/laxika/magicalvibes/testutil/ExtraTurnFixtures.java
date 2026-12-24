package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.ExtraTurnGrant;
import com.github.laxika.magicalvibes.model.GameData;

import java.util.List;
import java.util.UUID;

/** Reads the extra turns still to come. */
public final class ExtraTurnFixtures {

    private ExtraTurnFixtures() {
    }

    /** Whose the extra turns to come are, soonest first. */
    public static List<UUID> extraTurnPlayers(GameData gameData) {
        return gameData.extraTurns.stream().map(ExtraTurnGrant::playerId).toList();
    }
}
