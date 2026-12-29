package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

/**
 * A permanent that died, as a "whenever [an object] dies" ability reads it: as it last existed on the battlefield
 * (CR 603.10a).
 *
 * @param power        its last-known power
 * @param toughness    its last-known toughness
 */
public record CreatureDeath(int power, int toughness) {

    /** The death a departure {@code event} to a graveyard records; a P/T the departure didn't record is its own. */
    public static CreatureDeath of(ZoneChangeEvent event, GameData gameData, GameQueryService gameQueryService) {
        Permanent lastKnown = event.permanent();
        int power = lastKnown.getLastKnownPower() != null ? lastKnown.getLastKnownPower()
                : gameQueryService.ownPower(gameData, lastKnown);
        int toughness = lastKnown.getLastKnownToughness() != null ? lastKnown.getLastKnownToughness()
                : gameQueryService.ownToughness(gameData, lastKnown);
        return new CreatureDeath(power, toughness);
    }
}
