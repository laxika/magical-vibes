package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Sets up and reads blocks by the attackers' positions, while the engine knows them by id only. */
public final class BlockFixtures {

    private BlockFixtures() {
    }

    /**
     * {@code blocker} blocks the permanent now at {@code attackerIndex} of the other player's battlefield. The
     * attacker must be there already; while {@code blocker} isn't on the battlefield itself, the attacker must also be
     * attacking, which tells whose it is.
     */
    public static void blockAttackerAt(GameData gameData, Permanent blocker, int attackerIndex) {
        boolean placed = gameData.playerBattlefields.values().stream().anyMatch(list -> list.contains(blocker));
        List<Permanent> attackers = gameData.playerBattlefields.values().stream()
                .filter(list -> !list.contains(blocker) && attackerIndex >= 0 && attackerIndex < list.size())
                .map(list -> list.get(attackerIndex))
                .filter(attacker -> placed || attacker.isAttacking())
                .toList();
        if (attackers.size() != 1) {
            throw new IllegalStateException("No single attacker at position " + attackerIndex + " for "
                    + blocker.getCard().getName() + ": put both onto the battlefield before setting the block");
        }
        blocker.addBlockingTargetId(attackers.getFirst().getId());
    }

    /** The current positions of the attackers {@code blocker} blocks; one that left the battlefield is left out. */
    public static List<Integer> blockedPositions(GameData gameData, Permanent blocker) {
        List<Integer> positions = new ArrayList<>();
        for (UUID attackerId : blocker.getBlockingTargetIds()) {
            for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
                battlefield.stream().filter(permanent -> permanent.getId().equals(attackerId))
                        .forEach(attacker -> positions.add(battlefield.indexOf(attacker)));
            }
        }
        return positions;
    }
}
