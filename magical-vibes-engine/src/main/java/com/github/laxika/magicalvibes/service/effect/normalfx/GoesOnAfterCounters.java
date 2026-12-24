package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;

/**
 * The handler of an effect that goes on with the counters it put ({@link SimultaneousCounterSupport#putThenGoOn}): what
 * comes after them is a step of its own, because the affected player may first order their replacements (CR 616.1).
 */
interface GoesOnAfterCounters {

    /** Does the rest of {@code step}'s effect, whose counters {@code step} lists. */
    void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step);
}
