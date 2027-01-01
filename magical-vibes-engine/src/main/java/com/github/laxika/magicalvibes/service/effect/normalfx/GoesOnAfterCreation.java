package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import java.util.List;
import java.util.UUID;

/**
 * The handler of an effect that goes on with the tokens it created ({@link CreateTokenEffectHandler#createThenGoOn}):
 * what comes after them is a step of its own, because their creation may wait for a player's answer (CR 616.1).
 */
interface GoesOnAfterCreation {

    /** Does the rest of {@code effect}, whose creation made {@code createdIds}, possibly none. */
    void goOnAfterCreation(GameData gameData, StackEntry entry, CardEffect effect, List<UUID> createdIds);
}
