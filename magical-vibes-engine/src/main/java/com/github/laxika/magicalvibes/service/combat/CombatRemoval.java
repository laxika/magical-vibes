package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Removes a permanent that stays in the game from combat (CR 506.4). */
public final class CombatRemoval {

    private CombatRemoval() {
    }

    /**
     * {@code permanent} stops being an attacking, blocking, blocked or unblocked creature (CR 506.4): no creature is
     * blocking it any more, though its former blockers stay blocking creatures (CR 509.1g), and an attacker it was
     * the last creature to block stays blocked (CR 509.1h). For regeneration, a control change, phasing out, an effect
     * that removes it and one that stops being a creature. A permanent that leaves the battlefield doesn't come here:
     * its blockers keep naming it, as abilities read who was blocking it as it last existed (CR 608.2h).
     */
    public static void removeFromCombat(GameData gameData, Permanent permanent) {
        UUID permanentId = permanent.getId();
        if (permanent.isAttacking()) {
            gameData.forEachPermanent((controllerId, blocker) -> blocker.removeBlockingTarget(permanentId));
        }
        Set<UUID> blockedAttackerIds = permanent.isBlocking()
                ? new HashSet<>(permanent.getBlockingTargetIds()) : Set.of();
        permanent.clearCombatState();
        permanent.setBlockedWithoutBlockers(false);
        if (blockedAttackerIds.isEmpty()) {
            return;
        }
        gameData.forEachPermanent((controllerId, attacker) -> {
            if (attacker.isAttacking() && blockedAttackerIds.contains(attacker.getId())
                    && !hasBlocker(gameData, attacker.getId())) {
                attacker.setBlockedWithoutBlockers(true);
            }
        });
    }

    private static boolean hasBlocker(GameData gameData, UUID attackerId) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .anyMatch(permanent -> permanent.isBlocking()
                        && permanent.getBlockingTargetIds().contains(attackerId));
    }
}
