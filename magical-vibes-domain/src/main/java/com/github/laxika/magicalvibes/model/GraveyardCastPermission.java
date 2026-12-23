package com.github.laxika.magicalvibes.model;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * One way a card can be cast from a graveyard, under the identity a cast request names it by: the player announces which
 * permission or alternative cost they use as the spell is cast (CR 601.2b), and only one alternative cost can be applied
 * (CR 118.9a). The id is the {@link Kind}'s, followed by {@code key} when a card can have several of that kind at once:
 * one filtered permission for each permanent, plane, emblem or effect that gives it, and one granted flashback for each
 * different cost (CR 113.2c). It stays the same while the card stays in the graveyard and the permission lasts.
 *
 * @param kind     what lets the card be cast
 * @param manaCost the mana cost this way pays before cost changes, or {@code null} when it pays none or decides it as
 *                 the cast is made
 * @param key      what tells this permission from others of its kind, or {@code null} for a kind a card has only once
 * @param source   what gives it, named for the player choosing among several, or {@code null}
 */
public record GraveyardCastPermission(Kind kind, String manaCost, String key, String source) {

    /** The key of a granted flashback whose cost is the card's mana cost; another's key is its cost. */
    public static final String MANA_COST_KEY = "mana-cost";

    private static final String KEY_SEPARATOR = ":";

    /** What lets a card be cast from a graveyard, in the order the view lists them. */
    public enum Kind {
        /** The card's own flashback (CR 702.34a), an aftermath half's included. */
        FLASHBACK("flashback", "Flashback"),
        /** The card's disturb, casting its back face (CR 702.146a). */
        DISTURB("disturb", "Disturb"),
        /** The card's printed harmonize (CR 702.180a). */
        HARMONIZE("harmonize", "Harmonize"),
        /**
         * Harmonize an effect granted the card, whose cost is the card's mana cost (Songcrafter Mage): a harmonize
         * ability of its own beside a printed one, which a cast names between (CR 601.2b, 118.9a).
         */
        GRANTED_HARMONIZE("granted-harmonize", "Granted harmonize"),
        /** Jump-start, printed or granted (CR 702.133a). */
        JUMP_START("jump-start", "Jump-start"),
        /** Retrace, printed or granted (CR 702.81a). */
        RETRACE("retrace", "Retrace"),
        /** Flashback granted to this card by an effect (Snapcaster Mage, Lost in Memories). */
        GRANTED_FLASHBACK("granted-flashback", "Granted flashback"),
        /** Flashback a permanent or plane grants the cards in a graveyard, with its own cost. */
        STATIC_FLASHBACK("static-flashback", "Flashback"),
        /** A permission an effect gave this one card. */
        CARD_PERMISSION("card-permission", "Permission"),
        /** "You may play cards from your graveyard" (Yawgmoth's Will). */
        PLAY_PERMISSION("play-permission", "Play from graveyard"),
        /** The card's own graveyard cast: escape, mayhem, "you may cast this card from your graveyard". */
        GRAVEYARD_CAST("graveyard-cast", "Graveyard cast"),
        /** A permanent's "cast a permanent spell of each type from your graveyard" (Muldrotha). */
        PERMANENT_CAST("permanent-cast", "Permanent cast"),
        /**
         * A filtered "you may cast ... from your graveyard" of a permanent, plane, emblem or effect, once each turn
         * or not (Lurrus, Kess, Jaya Ballard's emblem).
         */
        FILTERED_PERMISSION("filtered-permission", "Permission"),
        /** "You may cast the top instant or sorcery card of your graveyard" (Bösium Strip). */
        TOP_OF_GRAVEYARD("top-of-graveyard", "Top of graveyard"),
        /**
         * An effect's "you may cast it from your graveyard as an Adventure" for this one card (Mosswood Dreadknight):
         * it casts only the card's Adventure (CR 716.3a).
         */
        ADVENTURE("adventure", "Adventure");

        private final String id;
        private final String label;

        Kind(String id, String label) {
            this.id = id;
            this.label = label;
        }

        /** The identity a cast request names this kind by. */
        public String id() {
            return id;
        }

        /** A short name for this way of casting, for the player choosing among them. */
        public String label() {
            return label;
        }

        /** The kind of the permission named {@code id}, with or without a key, or empty when no kind has it. */
        public static Optional<Kind> fromId(String id) {
            String kindId = id == null ? null : id.split(KEY_SEPARATOR, 2)[0];
            return Arrays.stream(values()).filter(kind -> kind.id.equals(kindId)).findFirst();
        }
    }

    public GraveyardCastPermission {
        Objects.requireNonNull(kind, "kind");
    }

    /** The only permission of its kind a card has. */
    public GraveyardCastPermission(Kind kind, String manaCost) {
        this(kind, manaCost, null, null);
    }

    /** The key in the permission id {@code id}, or {@code null} when it has none. */
    public static String keyOf(String id) {
        String[] parts = id.split(KEY_SEPARATOR, 2);
        return parts.length < 2 ? null : parts[1];
    }

    /** The identity a cast request names this permission by. */
    public String id() {
        return key == null ? kind.id() : kind.id() + KEY_SEPARATOR + key;
    }

    /** Whether {@code id} names this permission: its own id, or its kind's alone, which names every one of that kind. */
    public boolean isNamedBy(String id) {
        return id().equals(id) || kind.id().equals(id);
    }

    /** A short name for this permission, for the player choosing among them. */
    public String label() {
        return source == null ? kind.label() : kind.label() + " (" + source + ")";
    }
}
