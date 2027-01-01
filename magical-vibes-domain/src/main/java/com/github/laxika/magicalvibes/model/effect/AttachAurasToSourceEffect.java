package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * Offers eligible Auras, and optionally Equipment, from the battlefield (when {@code includeBattlefield}) and the
 * controller's graveyard and hand, and attaches the chosen cards to the permanent {@code host} names, the source by
 * default. For each of several permanents it names, one after the other, cards are offered anew. A search that also looks through the library ("graveyard, hand, and/or
 * library", Boonweaver Giant) is a {@link SearchLibraryEffect#andOrIn} whose find a {@link PutCardsOntoBattlefieldEffect} puts
 * onto the battlefield attached to the source.
 */
public record AttachAurasToSourceEffect(boolean includeBattlefield, int maxCount, boolean includeEquipment,
                                        PermanentSubject host) implements CardEffect {

    public AttachAurasToSourceEffect() {
        this(true, Integer.MAX_VALUE, false, Subjects.source());
    }

    public AttachAurasToSourceEffect(boolean includeBattlefield, int maxCount) {
        this(includeBattlefield, maxCount, false, Subjects.source());
    }

    public static AttachAurasToSourceEffect oneAuraOrEquipmentFromHandOrGraveyard() {
        return new AttachAurasToSourceEffect(false, 1, true, Subjects.source());
    }

    /**
     * "For each of those tokens, you may put an Aura card from your hand or graveyard onto the battlefield attached to
     * it": {@code hosts} the tokens.
     */
    public static AttachAurasToSourceEffect oneAuraFromHandOrGraveyardToEach(PermanentSubject hosts) {
        return new AttachAurasToSourceEffect(false, 1, false, hosts);
    }

    public AttachAurasToSourceEffect {
        Objects.requireNonNull(host, "host");
        if (maxCount < 1) {
            throw new IllegalArgumentException("maxCount must be positive");
        }
    }
}
