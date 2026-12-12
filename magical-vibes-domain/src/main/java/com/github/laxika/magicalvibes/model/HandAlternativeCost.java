package com.github.laxika.magicalvibes.model;

import java.util.Objects;

/**
 * One alternative cost (CR 118.9) a card can be cast from hand for, under the identity a cast request names it by:
 * the player announces which one they pay as the spell is cast (CR 601.2b), and only one can be applied (CR 118.9a).
 * The ids are stable while the card stays the same card: a perpetual cost keeps its place in grant order, and a
 * permanent's grant is named by its kind.
 *
 * @param id     the identity a cast request names
 * @param source where the card has it from
 * @param cast   what is paid rather than the mana cost
 * @param evoke  whether it is an evoke cost, whose triggered half the cast adds (CR 702.74a)
 */
public record HandAlternativeCost(String id, Source source, AlternateHandCast cast, boolean evoke) {

    /** The id of the card's printed alternative cost. */
    public static final String PRINTED_ID = "printed";

    /**
     * The id a cast request names to pay the spell's mana cost: it declines every alternative cost a permanent, an
     * emblem or an effect would otherwise apply by itself, such as Omniscience's "without paying its mana cost"
     * (CR 118.9, 601.2b). It names no {@link HandAlternativeCost}.
     */
    public static final String MANA_COST_ID = "mana-cost";

    /** Where a card has an alternative cost from. */
    public enum Source {
        /** Printed on the card ({@code AlternateHandCast} casting option). */
        PRINTED("printed"),
        /** Prowl a permanent its caster controls grants it. */
        GRANTED_PROWL("granted-prowl"),
        /** Blitz a permanent or face-up plane of its caster grants it. */
        GRANTED_BLITZ("granted-blitz"),
        /** Perpetually gained ({@code GameData.perpetualAlternateCasts}); its id carries its place in grant order. */
        PERPETUAL("perpetual"),
        /** Evoke a permanent its caster controls grants it. */
        GRANTED_EVOKE("granted-evoke"),
        /** Freerunning a permanent its caster controls grants it. */
        GRANTED_FREERUNNING("granted-freerunning"),
        /**
         * A discard a permanent lets the spell's controller make rather than pay its mana cost
         * ({@code AlternativeCostForSpellsEffect.discardCard}); the cast request carries the discarded card in its
         * alternative-cost discard field.
         */
        GRANTED_DISCARD("granted-discard"),
        /**
         * Web-slinging a permanent its caster controls gives the spell
         * ({@code AlternativeCostForSpellsEffect.webSlinging}): its mana and a tapped creature returned to its owner's
         * hand (CR 702.188a); the cast request carries the returned creature with its alternative-cost permanents.
         */
        GRANTED_WEB_SLINGING("granted-web-slinging");

        private final String id;

        Source(String id) {
            this.id = id;
        }

        /** The id a cast request names a cost of this kind by; a perpetual one's adds its place in grant order. */
        public String id() {
            return id;
        }
    }

    public HandAlternativeCost {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(cast, "cast");
    }

    /** The card's printed alternative cost. */
    public static HandAlternativeCost printed(AlternateHandCast cast) {
        return new HandAlternativeCost(PRINTED_ID, Source.PRINTED, cast, false);
    }

    /** The {@code index}th alternative cost the card perpetually gained. */
    public static HandAlternativeCost perpetual(int index, GrantedAlternateCast granted) {
        return new HandAlternativeCost(Source.PERPETUAL.id + "-" + index, Source.PERPETUAL, granted.cast(),
                granted.evoke());
    }

    /** An alternative cost of kind {@code source} that a permanent (or plane) of the caster grants the card. */
    public static HandAlternativeCost granted(Source source, AlternateHandCast cast) {
        if (source == Source.PRINTED || source == Source.PERPETUAL) {
            throw new IllegalArgumentException("Not a granted source: " + source);
        }
        return new HandAlternativeCost(source.id, source, cast, source == Source.GRANTED_EVOKE);
    }

    public boolean isPrinted() {
        return source == Source.PRINTED;
    }

    /** A short name for the cost, for the player choosing among them. */
    public String label() {
        if (evoke) return "Evoke";
        if (cast.blitz()) return "Blitz";
        if (!cast.prowlDamageSubtypes().isEmpty()) return "Prowl";
        if (source == Source.GRANTED_FREERUNNING) return "Freerunning";
        if (source == Source.GRANTED_DISCARD) return "Discard";
        if (source == Source.GRANTED_WEB_SLINGING) return "Web-slinging";
        if (cast.spectacle()) return "Spectacle";
        if (cast.sneak()) return "Sneak";
        if (cast.mutate()) return "Mutate";
        if (cast.isPrototype()) return "Prototype";
        if (cast.reduceManaBySacrificedManaValue()) return "Emerge";
        return "Alternative cost";
    }
}
