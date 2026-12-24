package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Watches a "repeat this process" mill for a loop of mandatory actions, which makes the game a draw (CR 104.4b): with
 * Wheel of Sun and Moon every milled card goes to the bottom of the library, so the same cards can be milled over and
 * over. One instance serves one resolution, or goes on with the mills an earlier one
 * saw.
 */
final class MillRepetition {

    private final Set<List<UUID>> bottomedMills;

    MillRepetition() {
        this(Set.of());
    }

    /** A watch that goes on with {@code bottomedMills}, the {@link #bottomedMills()} of the process so far. */
    MillRepetition(Set<List<UUID>> bottomedMills) {
        this.bottomedMills = new HashSet<>(bottomedMills);
    }

    /** The mills since the last one that didn't leave all of its cards on the bottom of the library. */
    Set<List<UUID>> bottomedMills() {
        return Set.copyOf(bottomedMills);
    }

    /**
     * Whether the process that just milled {@code milled} and goes on can never stop: the same cards were already milled
     * in the same order, and every mill since then left all of its cards on the bottom of the library.
     */
    boolean neverStops(GameData gameData, UUID millingPlayerId, List<Card> milled) {
        List<UUID> library = gameData.playerDecks.get(millingPlayerId).stream().map(Card::getId).toList();
        List<UUID> milledIds = milled.stream().map(Card::getId).toList();
        if (milledIds.isEmpty() || library.size() < milledIds.size()
                || !Set.copyOf(library.subList(library.size() - milledIds.size(), library.size()))
                .equals(Set.copyOf(milledIds))) {
            bottomedMills.clear();
            return false;
        }
        return !bottomedMills.add(milledIds);
    }
}
