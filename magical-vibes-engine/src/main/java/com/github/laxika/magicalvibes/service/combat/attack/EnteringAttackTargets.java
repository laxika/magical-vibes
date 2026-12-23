package com.github.laxika.magicalvibes.service.combat.attack;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What a creature put onto the battlefield attacking may attack (CR 508.4): a defending player, a planeswalker a
 * defending player controls or a battle a defending player protects. It wasn't declared as an attacker, so an effect
 * under which one of them can't be attacked doesn't apply (CR 508.4c).
 *
 * @param playerIds    the players it may attack
 * @param permanentIds the planeswalkers and battles it may attack
 */
public record EnteringAttackTargets(List<UUID> playerIds, List<UUID> permanentIds) {

    public EnteringAttackTargets {
        playerIds = List.copyOf(playerIds);
        permanentIds = List.copyOf(permanentIds);
    }

    /**
     * What a creature {@code controllerId} controls may attack as it enters attacking: with a {@code side} the effect
     * specified, only that player, if they are an opponent, and, when it says so, the planeswalkers they control.
     */
    public static EnteringAttackTargets of(GameData gameData, GameQueryService gameQueryService, UUID controllerId,
                                           AttackTargetRestriction.Side side) {
        List<UUID> opponentIds = gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(controllerId))
                .filter(playerId -> side == null || playerId.equals(side.playerId()))
                .toList();
        List<UUID> permanentIds = new ArrayList<>();
        gameData.forEachPermanent((playerId, permanent) -> {
            boolean planeswalker = opponentIds.contains(playerId)
                    && (side == null || side.planeswalkersTheyControl())
                    && gameQueryService.isPlaneswalker(gameData, permanent);
            boolean battle = side == null && opponentIds.contains(permanent.getProtectorPlayerId())
                    && gameQueryService.isBattle(gameData, permanent);
            if (planeswalker || battle) {
                permanentIds.add(permanent.getId());
            }
        });
        return new EnteringAttackTargets(opponentIds, permanentIds);
    }

    /** Whether {@code attackTargetId} is one of these; {@code null}, nothing to attack, is none. */
    public boolean contains(UUID attackTargetId) {
        return attackTargetId != null && (playerIds.contains(attackTargetId) || permanentIds.contains(attackTargetId));
    }

    public int size() {
        return playerIds.size() + permanentIds.size();
    }

    /** The only one of these; asked only when there is exactly one. */
    public UUID only() {
        return playerIds.isEmpty() ? permanentIds.getFirst() : playerIds.getFirst();
    }
}
