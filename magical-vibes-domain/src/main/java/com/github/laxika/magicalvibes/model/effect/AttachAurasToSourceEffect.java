package com.github.laxika.magicalvibes.model.effect;

import java.util.UUID;

/**
 * Offers eligible Auras, and optionally Equipment, from the battlefield (when {@code includeBattlefield}) and the
 * controller's graveyard and hand, and attaches the chosen cards to the source permanent, or to
 * {@code hostPermanentId} when supplied. A search that also looks through the library ("graveyard, hand, and/or
 * library", Boonweaver Giant) is a {@link SearchLibraryEffect#andOrIn} whose find a {@link PutCardsOntoBattlefieldEffect} puts
 * onto the battlefield attached to the source.
 */
public record AttachAurasToSourceEffect(boolean includeBattlefield, int maxCount, boolean includeEquipment,
                                        UUID hostPermanentId) implements CardEffect {

    public AttachAurasToSourceEffect() {
        this(true, Integer.MAX_VALUE, false, null);
    }

    public AttachAurasToSourceEffect(boolean includeBattlefield, int maxCount) {
        this(includeBattlefield, maxCount, false, null);
    }

    public static AttachAurasToSourceEffect oneAuraOrEquipmentFromHandOrGraveyard() {
        return new AttachAurasToSourceEffect(false, 1, true, null);
    }

    public AttachAurasToSourceEffect {
        if (maxCount < 1) {
            throw new IllegalArgumentException("maxCount must be positive");
        }
    }
}
