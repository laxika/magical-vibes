package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.EachPlayerPlaysAdditionalLandEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersWithChosenPlanarModePlayAdditionalLandEffect;
import com.github.laxika.magicalvibes.model.effect.PlaysAdditionalLandEachTurnEffect;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Resolves the current land-play allowance, including conditional static permissions. */
@Component
public class LandPlayPermissionService {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;

    /**
     * How many lands {@code playerId} may play this turn (CR 305.2): the normal one, those granted them for the turn, and
     * those static abilities add: each player's (Storm Cauldron), only their controller's (Azusa, Lost but Seeking), or
     * those of the players who chose the plane's mode.
     */
    public int getMaxLandsThisTurn(GameData gameData, UUID playerId) {
        long total = 1L + gameData.floatingPlayerEffects(playerId, PlaysAdditionalLandEachTurnEffect.class).stream()
                .mapToLong(effect -> ((PlaysAdditionalLandEachTurnEffect) effect).amount()).sum();
        StaticAbilitiesInForce staticAbilities = gameQueryService.staticAbilitiesInForce();
        total += staticAbilities.all(gameData, EachPlayerPlaysAdditionalLandEffect.class).size();
        for (var active : staticAbilities.controlledBy(gameData, playerId, PlaysAdditionalLandEachTurnEffect.class)) {
            total += active.effect().amount();
        }
        for (var active : staticAbilities.all(gameData, PlayersWithChosenPlanarModePlayAdditionalLandEffect.class)) {
            // The mode is one each player chose for the plane (Two Streams Facility).
            total += gameData.planechase == null ? 0 : gameData.planechase.faceUp.stream()
                    .filter(plane -> plane.getId().equals(active.sourceId())
                            && active.effect().mode().equals(plane.getChosenModeByPlayer().get(playerId)))
                    .count();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }
}
