package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Shared tap/untap helpers used by every "normal" Tap/Untap effect handler.
 *
 * <p>Extracted verbatim from the original {@code TapUntapResolutionService} monolith;
 * behavior (trigger order) is identical.
 */
@Component
public class TapUntapSupport {

    private final CreatureControlService creatureControlService;
    private final GameQueryService gameQueryService;

    @Autowired
    public TapUntapSupport(CreatureControlService creatureControlService,
                           GameQueryService gameQueryService) {
        this.creatureControlService = creatureControlService;
        this.gameQueryService = gameQueryService;
    }

    public TapUntapSupport(CreatureControlService creatureControlService) {
        this(creatureControlService, null);
    }

    /**
     * Taps the permanent and fires enchanted-permanent tap triggers if it was not already tapped.
     *
     * @return true if the permanent was newly tapped (was untapped before)
     */
    public boolean tapPermanent(GameData gameData, Permanent permanent) {
        UUID tappingPlayerId = gameData.currentlyResolvingControllerId;
        if (tappingPlayerId == null && gameData.pendingEffectResolutionEntry != null) {
            tappingPlayerId = gameData.pendingEffectResolutionEntry.getControllerId();
        }
        return tapPermanent(gameData, permanent, tappingPlayerId);
    }

    /**
     * Taps the permanent and records which player was instructed to perform the tap.
     *
     * @return true if the permanent was newly tapped (was untapped before)
     */
    public boolean tapPermanent(GameData gameData, Permanent permanent, UUID tappingPlayerId) {
        boolean wasTapped = permanent.isTapped();
        if (!permanent.tap()) {
            return false;
        }
        if (!wasTapped) {
            gameData.rulesEvents.occur(new TapEvent.BecameTapped(permanent, tappingPlayerId, false));
            return true;
        }
        return false;
    }

    /**
     * Untaps the permanent and fires "becomes untapped" triggers if it was tapped before.
     *
     * @return true if the permanent was newly untapped (was tapped before)
     */
    public boolean untapPermanent(GameData gameData, Permanent permanent) {
        return !untapPermanents(gameData, List.of(permanent)).isEmpty();
    }

    /**
     * Untaps the permanents simultaneously: all of them untap before anything that lasts for as long as one of them
     * remains tapped ends, and only then do the "becomes untapped" triggers fire. Ending such an effect can move a
     * permanent to another battlefield (Seasinger), so {@code permanents} must not be a live battlefield list.
     *
     * @return the permanents that were newly untapped (were tapped before), in the given order
     */
    public List<Permanent> untapPermanents(GameData gameData, Collection<Permanent> permanents) {
        List<Permanent> able = permanents.stream()
                .filter(permanent -> gameQueryService == null
                        || !gameQueryService.cantBecomeUntapped(gameData, permanent))
                .toList();
        List<Permanent> untapped = new ArrayList<>();
        for (Permanent permanent : able) {
            boolean wasTapped = permanent.isTapped();
            permanent.untap();
            // A stun counter removed instead of untapping it (CR 122.1d).
            gameData.reportCountersRemoved(permanent);
            if (wasTapped && !permanent.isTapped()) {
                untapped.add(permanent);
            }
        }
        if (untapped.isEmpty()) {
            return untapped;
        }
        // A "for as long as this stays tapped" effect ends here: a control effect (Seasinger), an untap lock
        // (Rust Tick, Kill Switch).
        creatureControlService.onSourcesUntapped(gameData, untapped);
        for (Permanent permanent : untapped) {
            gameData.rulesEvents.occur(new TapEvent.BecameUntapped(permanent));
        }
        return untapped;
    }
}
