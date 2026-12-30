package com.github.laxika.magicalvibes.model;


import java.util.Map;
import java.util.UUID;

/**
 * How a card in exile was foretold (CR 702.143).
 *
 * @param cost       the foretell cost it was foretold with, or {@code null} for one without a cost to cast it for
 * @param turnsTaken how many turns each player had begun as it was foretold, so a later controller can count theirs since
 */
public record ForetoldCard(ForetellCost cost, Map<UUID, Integer> turnsTaken) {

    public ForetoldCard {
        turnsTaken = Map.copyOf(turnsTaken);
    }
}
