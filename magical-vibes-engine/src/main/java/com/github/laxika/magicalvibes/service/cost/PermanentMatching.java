package com.github.laxika.magicalvibes.service.cost;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Whether several choices of one permanent each can all be made with a different permanent: the bipartite matching of
 * the (few) choices against the permanents each allows.
 */
final class PermanentMatching {

    private PermanentMatching() {
    }

    /** Whether every one of {@code choices}, the permanents each may choose, can choose one no other chooses. */
    static boolean eachHasItsOwn(List<List<UUID>> choices) {
        Map<UUID, Integer> chosenBy = new HashMap<>();
        for (int choice = 0; choice < choices.size(); choice++) {
            if (!assign(choice, choices, new HashSet<>(), chosenBy)) {
                return false;
            }
        }
        return true;
    }

    private static boolean assign(int choice, List<List<UUID>> choices, Set<UUID> visited,
                                  Map<UUID, Integer> chosenBy) {
        for (UUID permanent : choices.get(choice)) {
            if (!visited.add(permanent)) {
                continue;
            }
            Integer other = chosenBy.get(permanent);
            if (other == null || assign(other, choices, visited, chosenBy)) {
                chosenBy.put(permanent, choice);
                return true;
            }
        }
        return false;
    }
}
