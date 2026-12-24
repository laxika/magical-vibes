package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.CrewEvent;
import com.github.laxika.magicalvibes.model.rules.PermanentChange;
import com.github.laxika.magicalvibes.model.rules.PermanentChangeEvent;
import java.util.Set;

/**
 * Sets up what already happened to a permanent this turn: records it in the turn history ({@link
 * GameData#turnHistory()}) without matching it against triggers, so "as long as it's saddled" and "if it regenerated this
 * turn" read it as they read the real event.
 */
public final class PermanentHistoryFixtures {

    private PermanentHistoryFixtures() {
    }

    /** Records that {@code mount} became saddled this turn, so it is saddled until end of turn. */
    public static void saddled(GameData gd, Permanent mount) {
        // What already happened comes first: drained, it precedes this.
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(new CrewEvent.BecameSaddled(mount, gd.findControllerOf(mount)));
    }

    /** Records that {@code creature} was tapped to crew {@code vehicle} this turn. */
    public static void crewed(GameData gd, Permanent vehicle, Permanent creature) {
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(new CrewEvent.CreatureTappedToCrewOrSaddle(creature, vehicle,
                gd.findControllerOf(vehicle), true, false, Set.of()));
    }

    /** Records that {@code permanent} regenerated this turn. */
    public static void regenerated(GameData gd, Permanent permanent) {
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(new PermanentChangeEvent(PermanentChange.REGENERATED, new Permanent(permanent),
                gd.findControllerOf(permanent)));
    }
}
