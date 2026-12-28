package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;

import java.util.List;
import java.util.UUID;

/**
 * Puts one permanent into a graveyard at once, for a test about what follows from it. Each call is a one-permanent
 * {@link DepartureBatch} that can't stop to ask a player anything: a test of a departure with a question (CR 616.1)
 * resolves the spell or ability that causes it.
 */
public final class SingleDepartures {

    private final DepartureService departureService;
    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;

    public SingleDepartures(DepartureService departureService, GameQueryService gameQueryService,
                            PermanentRemovalService permanentRemovalService) {
        this.departureService = departureService;
        this.gameQueryService = gameQueryService;
        this.permanentRemovalService = permanentRemovalService;
    }

    /** Puts {@code target} into its owner's graveyard; returns whether it left the battlefield, wherever it went. */
    public boolean toGraveyard(GameData gd, Permanent target) {
        return departs(gd, new DepartureIntent(target.getId(), DepartureCause.OTHER));
    }

    /** Its controller sacrifices {@code target}; returns whether it left the battlefield. */
    public boolean sacrifice(GameData gd, Permanent target) {
        UUID controllerId = gameQueryService.findPermanentController(gd, target.getId());
        boolean left = departs(gd, DepartureIntent.sacrifice(target.getId()));
        if (left) {
            ActionEvents.sacrificed(gd, controllerId, target.getCard());
        }
        return left;
    }

    /** Destroys {@code target}; returns whether it left the battlefield (indestructible and regeneration keep it). */
    public boolean destroy(GameData gd, Permanent target) {
        return destroy(gd, target, false);
    }

    /** Destroys {@code target}, which regeneration shields don't save when {@code cannotBeRegenerated}. */
    public boolean destroy(GameData gd, Permanent target, boolean cannotBeRegenerated) {
        boolean left = departs(gd, DepartureIntent.destroy(target.getId(), cannotBeRegenerated));
        if (left) {
            permanentRemovalService.removeOrphanedAuras(gd);
        }
        return left;
    }

    private boolean departs(GameData gd, DepartureIntent intent) {
        boolean[] left = {false};
        departureService.departNow(gd, DepartureBatch.of(List.of(intent)),
                DepartureService.Hooks.afterEach((departed, permanent, snapshot, leftFor) -> left[0] = leftFor != null));
        return left[0];
    }
}
