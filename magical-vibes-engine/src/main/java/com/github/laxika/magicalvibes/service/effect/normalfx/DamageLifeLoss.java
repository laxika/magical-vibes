package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.UUID;

/** The life loss that damage dealt to a player results in (CR 120.3a), as its replacement effects leave it. */
public final class DamageLifeLoss {

    private DamageLifeLoss() {
    }

    /** Whether a life floor leaves {@code playerId} more life than {@code damage} alone would. */
    public static boolean isCappedByFloor(GameQueryService gameQueryService, GameData gameData, UUID playerId,
                                          int damage) {
        return lifeAfterDamage(gameQueryService, gameData, playerId, damage, 0)
                > lifeAfterDamage(gameQueryService, gameData, playerId, damage, Integer.MAX_VALUE);
    }

    /**
     * {@code playerId}'s life total after losing the life {@code damage} makes them lose. Effects that multiply the
     * loss apply first, since only then may the damage reduce the total below an active floor (Worship, Ali from
     * Cairo; CR 120.4c, 616.1f). A floor compares the whole event: {@code gainedInSameEvent} is the life lifelink gives
     * the player for the same damage, still to be gained (CR 120.4d), so when the floor applies that gain ends on it.
     */
    public static int lifeAfterDamage(GameQueryService gameQueryService, GameData gameData, UUID playerId, int damage,
                                      int gainedInSameEvent) {
        int currentLife = gameData.getLife(playerId);
        int lifeAfterDamage = SaturatingMath.subtract(currentLife, SaturatingMath.multiply(damage,
                gameQueryService.opponentLifeLossMultiplier(gameData, playerId)));
        // 0 means no active floor: life may go negative.
        int lifeFloor = gameQueryService.damageLifeFloor(gameData, playerId, currentLife);
        if (lifeFloor <= 0) {
            return lifeAfterDamage;
        }
        return Math.min(currentLife,
                Math.max(lifeAfterDamage, SaturatingMath.subtract(lifeFloor, gainedInSameEvent)));
    }
}
