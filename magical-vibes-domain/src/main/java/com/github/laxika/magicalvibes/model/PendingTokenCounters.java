package com.github.laxika.magicalvibes.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A "create a token, then put counters on it" step ({@code CreateTokenThenPutCountersEffect}) waiting for a player to
 * order their token-creation replacements: the counter amount each creating player gets, read once before any token
 * was made (CR 608.2h), in creation order, and the tokens each player before the waiting one has created. The step
 * resolved again after the answer goes on from these instead of reading the amounts again.
 *
 * @param amounts each creating player's counter amount, in creation order
 * @param created the tokens each player has created so far, in creation order
 */
public record PendingTokenCounters(Map<UUID, Integer> amounts, Map<UUID, List<UUID>> created) {

    public PendingTokenCounters {
        amounts = Collections.unmodifiableMap(new LinkedHashMap<>(amounts));
        Map<UUID, List<UUID>> createdCopy = new LinkedHashMap<>();
        created.forEach((playerId, tokenIds) -> createdCopy.put(playerId, List.copyOf(tokenIds)));
        created = Collections.unmodifiableMap(createdCopy);
    }
}
