package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.AlternativeSpellCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One alternative cost (CR 118.9) a card can be cast from hand for, under the identity a cast request names it by:
 * the player announces which one they pay as the spell is cast (CR 601.2b), and only one can be applied (CR 118.9a).
 * The ids are stable while the card stays the same card: a perpetual cost keeps its place in grant order, and a
 * permanent's grant is named by its kind, or by the permanent when several permanents can each offer one
 * ({@link Source#GRANTED_BY_PERMANENT}).
 *
 * @param id                the identity a cast request names
 * @param source            where the card has it from
 * @param cast              what is paid rather than the mana cost, as far as it is mana, life and objects
 * @param evoke             whether it is an evoke cost, whose triggered half the cast adds (CR 702.74a)
 * @param sourcePermanentId the permanent that offers it, for {@link Source#GRANTED_BY_PERMANENT}; else {@code null}
 * @param nonManaCost       the part of it {@code cast} can't hold: the energy of an {@link AlternativeSpellCost}, the
 *                          evidence of a {@link CollectEvidenceCost}, or the life equal to the spell's mana value of a
 *                          {@link AlternativeSpellCost} (also held in {@code cast} as that much life); else {@code null}
 * @param castsWithWarp     whether a cast paying it casts the spell with warp (CR 702.185a)
 */
public record HandAlternativeCost(String id, Source source, AlternateHandCast cast, boolean evoke,
                                  UUID sourcePermanentId, CostEffect nonManaCost, boolean castsWithWarp) {

    /** The id of the card's printed alternative cost. */
    public static final String PRINTED_ID = "printed";

    /**
     * The id a cast request names to pay the spell's mana cost: it declines every alternative cost a permanent, an
     * emblem or an effect would otherwise apply by itself, such as Omniscience's "without paying its mana cost"
     * (CR 118.9, 601.2b). It names no {@link HandAlternativeCost}.
     */
    public static final String MANA_COST_ID = "mana-cost";

    /**
     * The answer naming the {0} a permanent, an emblem or an effect lets a spell be cast for rather than its mana cost
     * (As Foretold, Rooftop Storm), when a cast an effect makes while it resolves is asked which cost it pays
     * (CR 118.9a, 601.2b): the free cast then applies as it does by itself. A cast request never names it, but may
     * name the free cast of one permanent ({@link #freeCastId}).
     */
    public static final String FREE_CAST_ID = "free-cast";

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
         * ({@code AlternativeCostForSpellsEffect.discardCard}); the cast request pays the discarded card under the
         * cost's {@code CostKey.alternativeCost(0)} part.
         */
        GRANTED_DISCARD("granted-discard"),
        /**
         * Web-slinging a permanent its caster controls gives the spell
         * ({@code AlternativeCostForSpellsEffect.webSlinging}): its mana and a tapped creature returned to its owner's
         * hand (CR 702.188a); the cast request pays the returned creature under its return's {@code ALTERNATIVE} part.
         */
        GRANTED_WEB_SLINGING("granted-web-slinging"),
        /** The card's own bestow cost (CR 702.103a): the cast is the Aura spell, which targets a creature. */
        BESTOW("bestow"),
        /**
         * A "rather than pay the mana cost" a permanent offers ({@code AlternativeCostForSpellsEffect} with a nonzero
         * mana cost, life equal to the spell's mana value or energy): Jodah, Fist of Suns, Kentaro, a granted warp
         * cost. Its id adds the permanent's id, as several permanents can each offer one.
         */
        GRANTED_BY_PERMANENT("permanent"),
        /** Life equal to the spell's mana value that a "next spell" permission of its caster's lets them pay. */
        NEXT_SPELL_LIFE("next-spell-life"),
        /**
         * Life equal to the spell's mana value that a permission to cast the top card of a library or a card in exile
         * lets its caster pay rather than its mana cost (Bolas's Citadel), offered only for a cast from there.
         */
        PERMISSION_LIFE("permission-life"),
        /**
         * A foretold card's foretell cost, paid rather than its mana cost (CR 702.143a): offered only for a cast of the
         * foretold card from exile by its owner after the turn it was foretold.
         */
        FORETELL("foretell"),
        /** The flashforward cost of a card cast from exile through its own flashforward permission. */
        FLASHFORWARD("flashforward"),
        /**
         * Waterbending {X}, X its mana value, that a permission to cast a card exiled with a permanent lets its caster
         * pay rather than its mana cost; the cast request pays the permanents it taps under the cost's
         * {@code CostKey.alternativeCost(0)} part.
         */
        EXILE_WATERBEND("exile-waterbend"),
        /**
         * The flashback cost of a card cast from a graveyard (CR 702.34a): its own, the one an effect granted it, or a
         * permanent's; offered only for a cast from a graveyard through that flashback.
         */
        FLASHBACK("flashback"),
        /**
         * The disturb cost of a card cast transformed from its owner's graveyard (CR 702.146a): the cast is its back
         * face; offered only for a cast from a graveyard through its disturb.
         */
        DISTURB("disturb"),
        /**
         * The harmonize cost of a card cast from a graveyard (CR 702.180a): its own, or its mana cost for a harmonize
         * an effect granted it; offered only for a cast from a graveyard through its harmonize. The creature it may tap
         * is a cost of the permission, and that creature's power reduces the spell's total cost.
         */
        HARMONIZE("harmonize"),
        /**
         * The mana a card's own "cast this card from your graveyard by paying [cost] rather than its mana cost" pays:
         * escape's (CR 702.138a), mayhem's (CR 702.187b), a blitz or warp allowed from a graveyard; offered only for a
         * cast from a graveyard through that permission. Escape's exiled cards are a cost of the permission.
         */
        GRAVEYARD_CAST("graveyard-cast"),
        /**
         * The mana a permission to cast cards from a graveyard lets its caster pay rather than the card's mana cost:
         * an escape cost it grants (The Grim Captain's Locker, CR 702.138a) or a sneak cost (Ninja Teen,
         * CR 702.190a); offered only for a cast from a graveyard through that permission. The cards escape exiles and
         * the attacker sneak returns are costs of the permission.
         */
        GRAVEYARD_PERMISSION("graveyard-permission"),
        /** Warp an effect gave the card in its owner's hand (Gravitic Herald's warp {0}, CR 702.185a). */
        GRANTED_WARP("granted-warp"),
        /**
         * Collecting evidence a permanent lets its controller do rather than pay the spell's mana cost (Conspiracy
         * Unraveler); the cast request pays the exiled graveyard cards under the cost's
         * {@code CostKey.alternativeCost(0)} part.
         */
        GRANTED_COLLECT_EVIDENCE("granted-collect-evidence");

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

    /** One with no source permanent, non-mana part or warp. */
    public HandAlternativeCost(String id, Source source, AlternateHandCast cast, boolean evoke) {
        this(id, source, cast, evoke, null, null, false);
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
        if (source == Source.PRINTED || source == Source.PERPETUAL || source == Source.BESTOW
                || source == Source.GRANTED_BY_PERMANENT) {
            throw new IllegalArgumentException("Not a granted source: " + source);
        }
        return new HandAlternativeCost(source.id, source, cast, source == Source.GRANTED_EVOKE);
    }

    /** {@code granted} with the part of it {@code cast} can't hold, such as collect evidence's. */
    public static HandAlternativeCost granted(Source source, AlternateHandCast cast, CostEffect nonManaCost) {
        HandAlternativeCost cost = granted(source, cast);
        return new HandAlternativeCost(cost.id, source, cast, cost.evoke, null, nonManaCost, false);
    }

    /** The card's own bestow cost, {@code manaCost} (CR 702.103a). */
    public static HandAlternativeCost bestow(String manaCost) {
        return new HandAlternativeCost(Source.BESTOW.id, Source.BESTOW,
                new AlternateHandCast(List.of(new ManaCastingCost(manaCost))), false);
    }

    /**
     * The alternative cost the permanent {@code sourcePermanentId} offers: {@code cast}'s mana or life, and
     * {@code nonManaCost} when it is energy or life equal to the spell's mana value.
     */
    public static HandAlternativeCost byPermanent(UUID sourcePermanentId, AlternateHandCast cast,
                                                  CostEffect nonManaCost, boolean castsWithWarp) {
        Objects.requireNonNull(sourcePermanentId, "sourcePermanentId");
        return new HandAlternativeCost(permanentCostId(sourcePermanentId), Source.GRANTED_BY_PERMANENT, cast, false,
                sourcePermanentId, nonManaCost, castsWithWarp);
    }

    /** The id of the alternative cost the permanent {@code sourcePermanentId} offers ({@link #permanentIdOf}). */
    public static String permanentCostId(UUID sourcePermanentId) {
        return Source.GRANTED_BY_PERMANENT.id + "-" + sourcePermanentId;
    }

    /** Life equal to the spell's mana value, {@code cast}'s life, through a "next spell" permission. */
    public static HandAlternativeCost nextSpellLife(AlternateHandCast cast, CostEffect nonManaCost) {
        return new HandAlternativeCost(Source.NEXT_SPELL_LIFE.id, Source.NEXT_SPELL_LIFE, cast, false, null,
                nonManaCost, false);
    }

    /**
     * Life equal to the spell's mana value, {@code manaValue}, through a permission to cast the top card of a library
     * (Bolas's Citadel) or a card in exile.
     */
    public static HandAlternativeCost permissionLife(int manaValue, CostEffect nonManaCost) {
        return new HandAlternativeCost(Source.PERMISSION_LIFE.id, Source.PERMISSION_LIFE,
                new AlternateHandCast(List.of(new LifeCastingCost(manaValue))), false, null, nonManaCost, false);
    }

    /**
     * A cost of kind {@code source} ({@link Source#FORETELL}, {@link Source#FLASHFORWARD},
     * {@link Source#EXILE_WATERBEND}, {@link Source#FLASHBACK}, {@link Source#DISTURB}, {@link Source#HARMONIZE},
     * {@link Source#GRAVEYARD_CAST}, {@link Source#GRAVEYARD_PERMISSION}) that a cast from exile or a graveyard pays
     * rather than its mana cost: {@code manaCost} through the spell's mana payment.
     */
    public static HandAlternativeCost exileMana(Source source, String manaCost) {
        if (!isZoneManaSource(source)) {
            throw new IllegalArgumentException("Not an exile or graveyard cast's mana cost: " + source);
        }
        return new HandAlternativeCost(source.id, source,
                new AlternateHandCast(List.of(new ManaCastingCost(manaCost))), false);
    }

    /**
     * The mana cost a cast from exile or a graveyard pays for it ({@link #exileMana}), or {@code null} for another kind
     * of cost.
     */
    public String exileManaCost() {
        return isZoneManaSource(source)
                ? cast.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null) : null;
    }

    /**
     * Whether {@code id} names a cost a cast from exile or a graveyard pays rather than the mana cost
     * ({@link #exileMana}): foretell, flashforward, waterbend, flashback, disturb, harmonize or the card's own graveyard
     * cast or a graveyard permission's.
     */
    public static boolean isZoneManaCostId(String id) {
        return id != null && Arrays.stream(Source.values())
                .anyMatch(source -> isZoneManaSource(source) && source.id().equals(id));
    }

    private static boolean isZoneManaSource(Source source) {
        return source == Source.FORETELL || source == Source.FLASHFORWARD || source == Source.EXILE_WATERBEND
                || source == Source.FLASHBACK || source == Source.DISTURB || source == Source.HARMONIZE
                || source == Source.GRAVEYARD_CAST || source == Source.GRAVEYARD_PERMISSION;
    }

    /**
     * Whether a cast paying it pays a permanent's or a permission's cost through the spell's mana payment rather than
     * as the card's own alternative cost ({@link Source#GRANTED_BY_PERMANENT}, {@link Source#NEXT_SPELL_LIFE},
     * {@link Source#PERMISSION_LIFE}) or a cast from exile's ({@link #exileManaCost}).
     */
    public boolean paidAsManaPayment() {
        return source == Source.GRANTED_BY_PERMANENT || source == Source.NEXT_SPELL_LIFE
                || source == Source.PERMISSION_LIFE || exileManaCost() != null;
    }

    /**
     * The permanent a {@link Source#GRANTED_BY_PERMANENT} cost's id names, or {@code null} when {@code id} names
     * another kind of cost.
     */
    public static UUID permanentIdOf(String id) {
        String prefix = Source.GRANTED_BY_PERMANENT.id + "-";
        if (id == null || !id.startsWith(prefix)) {
            return null;
        }
        try {
            return UUID.fromString(id.substring(prefix.length()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * The id naming the {0} the permanent {@code sourcePermanentId} lets a spell be cast for once each turn, when
     * several permanents do and the caster chooses which one's permission the cast uses up (two As Foretolds).
     */
    public static String freeCastId(UUID sourcePermanentId) {
        return FREE_CAST_ID + "-" + sourcePermanentId;
    }

    /** Whether {@code id} names a free cast: {@link #FREE_CAST_ID} or one permanent's ({@link #freeCastId}). */
    public static boolean isFreeCastId(String id) {
        return id != null && (id.equals(FREE_CAST_ID) || id.startsWith(FREE_CAST_ID + "-"));
    }

    /** The energy it pays, or 0. */
    public int energyPayment() {
        return nonManaCost instanceof AlternativeSpellCost spellCost
                && spellCost.kind() == AlternativeSpellCost.Kind.PAY_ENERGY ? spellCost.fixedAmount() : 0;
    }

    /** The total mana value of the graveyard cards it exiles as evidence, or 0. */
    public int collectEvidenceAmount() {
        return nonManaCost instanceof CollectEvidenceCost collectEvidence ? collectEvidence.minimumManaValue() : 0;
    }

    public boolean isPrinted() {
        return source == Source.PRINTED;
    }

    /** A short name for the cost, for the player choosing among them. */
    public String label() {
        if (source == Source.BESTOW) return "Bestow";
        if (source == Source.GRANTED_WARP || castsWithWarp) return "Warp";
        if (source == Source.GRANTED_COLLECT_EVIDENCE) return "Collect evidence";
        if (source == Source.NEXT_SPELL_LIFE || source == Source.PERMISSION_LIFE) return "Pay life";
        if (source == Source.FORETELL) return "Foretell";
        if (source == Source.FLASHFORWARD) return "Flashforward";
        if (source == Source.DISTURB) return "Disturb";
        if (source == Source.HARMONIZE) return "Harmonize";
        if (source == Source.GRAVEYARD_CAST) return "Graveyard cast";
        if (source == Source.GRAVEYARD_PERMISSION) return "Graveyard permission";
        if (source == Source.EXILE_WATERBEND) return "Waterbend";
        if (source == Source.GRANTED_BY_PERMANENT) {
            if (energyPayment() > 0) return "Pay energy";
            if (nonManaCost instanceof AlternativeSpellCost) return "Pay life";
            return "Alternative cost";
        }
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
