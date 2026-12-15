package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;

import java.util.UUID;

/**
 * Sets up the life gained and lost that already happened this turn: records it in the turn history
 * ({@link GameData#turnHistory()}) without changing a life total or matching it against triggers, so "if you gained
 * life this turn" and "the life your opponents lost this turn" read it as they read real gains and losses.
 */
public final class LifeHistoryFixtures {

    private LifeHistoryFixtures() {
    }

    /** Records that {@code playerId} gained {@code amount} life this turn; nothing for no life. */
    public static void gainedLife(GameData gd, UUID playerId, int amount) {
        if (amount > 0) {
            gd.recordEarlierThisTurn(new LifeEvent.Gained(playerId, amount, null, null));
        }
    }

    /** Records that {@code playerId} lost {@code amount} life this turn; nothing for no life. */
    public static void lostLife(GameData gd, UUID playerId, int amount) {
        if (amount > 0) {
            gd.recordEarlierThisTurn(new LifeEvent.Lost(playerId, amount));
        }
    }
}
