package com.github.laxika.magicalvibes.model;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Comparator;
import java.util.Map;

/**
 * One cost of a cast or an activation, named by where the card, the way it is cast or the ability puts it: the cost
 * {@link Group} it belongs to, its position {@code part} within that group, and for an "[A] or [B]" cost the side
 * {@code alternative} chosen (its position among the sides), or -1 for a cost that offers no such choice. The engine
 * lists the keys a cast may pay and what each takes, the cast session asks for them, and a {@link CostPayment} names the
 * objects the cost it keys takes, announced with the cast (CR 601.2b) or the activation (CR 602.2b).
 *
 * <p>An {@link Group#ALTERNATIVE} part counts within the alternative cost the cast pays: the one the request names
 * ({@code alternativeCostId}), else the only one a cast forced onto an alternative cost can pay; a spell is cast for one
 * alternative cost at most (CR 118.9a), so the key doesn't repeat that id. A {@link Group#PERMISSION} part counts within the costs of the permission the cast uses: from a graveyard
 * the one the request names ({@code castPermissionId}) or the only one that applies, from the top of a library or
 * from exile the one that lets the card be cast there, which the request doesn't name.
 *
 * <p>On the wire a key is an object of its {@code group}, {@code part} and {@code alternative}, the last -1 when left
 * out ({@link #fromJson}).
 */
public record CostKey(Group group, int part, int alternative) {

    /**
     * A fixed order of every key: by group, part and alternative. A request's payments are kept in it, so two requests
     * naming the same payments are equal.
     */
    public static final Comparator<CostKey> ORDER = Comparator.comparing(CostKey::group)
            .thenComparingInt(CostKey::part)
            .thenComparingInt(CostKey::alternative);

    /** The cost groups a key's part counts within. */
    public enum Group {

        /**
         * The spell's own additional costs (CR 601.2b): each cost of its card's, and those granted to it, at its
         * position among them, as every cast route pays them; the sides of an "[A] or [B]" cost under its position,
         * each with its {@code alternative}; then the sacrifices or counters a spell may pay to reduce its cost.
         */
        ADDITIONAL,

        /** The costs of the kicker the cast announces (CR 702.33a). */
        KICKER,

        /** The costs of the buyback the cast announces (CR 702.27a). */
        BUYBACK,

        /**
         * The objects the payments of a cost the cast may pay any number of times take (squad's discards and
         * graveyard exiles), one part per payment option, naming the objects of all that option's payments.
         */
        REPEATED,

        /**
         * The costs of the alternative cost the cast pays in place of the mana cost (CR 118.9a): the one its request
         * names, or the only one a cast forced onto an alternative cost, or a cast from a zone that offers one alone,
         * pays.
         */
        ALTERNATIVE,

        /**
         * The costs beyond its mana of the permission the spell is cast through from a graveyard, the top of a
         * library or exile: flashback, jump-start, retrace, harmonize, escape, forage and the like.
         */
        PERMISSION,

        /**
         * The costs a permanent on the battlefield imposes on the spell or ability: a sacrifice tax (Drought), then,
         * for an ability, the additional costs a permanent adds to activating it.
         */
        IMPOSED,

        /**
         * The casualty costs a permanent or a perpetual effect grants the spell, one part per instance, each paid
         * separately (CR 702.153a, 702.153b); the spell's own casualty is one of its {@link #ADDITIONAL} costs.
         */
        CASUALTY,

        /** The conspire costs of the spell, one part per instance, each paid separately (CR 702.78a, 702.78b). */
        CONSPIRE,

        /**
         * The cards revealed from hand to splice onto the spell, then the permanents their splice costs take, one part
         * per kind of payment (CR 702.47a).
         */
        SPLICE,

        /**
         * The activated ability's own costs other than its mana cost, each at its position among the ability's costs
         * (CR 602.2b, 601.2b): what it discards, sacrifices, taps, exiles, reveals or removes counters from; the sides
         * of an "[A] or [B]" cost under its position, each with its {@code alternative}. A cast has none.
         */
        ABILITY
    }

    public CostKey {
        if (group == null) {
            throw new IllegalArgumentException("A cost key needs its group");
        }
        if (part < 0) {
            throw new IllegalArgumentException("A cost key's part can't be negative: " + part);
        }
        if (alternative < -1) {
            throw new IllegalArgumentException("A cost key's alternative is -1 or a side's position: " + alternative);
        }
    }

    /** The cost at position {@code part} of {@code group}, which offers no "[A] or [B]" choice. */
    public static CostKey of(Group group, int part) {
        return new CostKey(group, part, -1);
    }

    /** The cost at position {@code part} of the spell's own additional costs ({@link Group#ADDITIONAL}). */
    public static CostKey additional(int part) {
        return of(Group.ADDITIONAL, part);
    }

    /** The cost at position {@code part} of the costs of the permission the cast uses ({@link Group#PERMISSION}). */
    public static CostKey permission(int part) {
        return of(Group.PERMISSION, part);
    }

    /**
     * The cost at position {@code part} of the alternative cost the cast pays ({@link Group#ALTERNATIVE}): the one its
     * request names, or the only one a cast forced onto an alternative cost can pay.
     */
    public static CostKey alternativeCost(int part) {
        return of(Group.ALTERNATIVE, part);
    }

    /** The cost at position {@code part} of the kicker the cast announces ({@link Group#KICKER}). */
    public static CostKey kicker(int part) {
        return of(Group.KICKER, part);
    }

    /** The cost at position {@code part} of the buyback the cast announces ({@link Group#BUYBACK}). */
    public static CostKey buyback(int part) {
        return of(Group.BUYBACK, part);
    }

    /**
     * The objects every payment of the repeatable cost option at position {@code part} takes ({@link Group#REPEATED}).
     */
    public static CostKey repeated(int part) {
        return of(Group.REPEATED, part);
    }

    /** The cost at position {@code part} of the activated ability's own costs ({@link Group#ABILITY}). */
    public static CostKey ability(int part) {
        return of(Group.ABILITY, part);
    }

    /** The side {@code alternative} of the "[A] or [B]" cost at position {@code part} of {@code group}. */
    public static CostKey alternative(Group group, int part, int alternative) {
        if (alternative < 0) {
            throw new IllegalArgumentException("A side of an \"[A] or [B]\" cost has a position: " + alternative);
        }
        return new CostKey(group, part, alternative);
    }

    /**
     * The key a wire value names: an object of a key's {@code group}, {@code part} and {@code alternative} (-1 when
     * left out).
     *
     * @throws IllegalArgumentException when the value names no key
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CostKey fromJson(Object value) {
        if (value instanceof Map<?, ?> fields && fields.get("group") instanceof String group) {
            return new CostKey(Group.valueOf(group), intField(fields, "part", null), intField(fields, "alternative", -1));
        }
        throw new IllegalArgumentException("Not a cost key: " + value);
    }

    private static int intField(Map<?, ?> fields, String name, Integer absent) {
        Object value = fields.get(name);
        if (value == null && absent != null) {
            return absent;
        }
        if (value instanceof Integer number) {
            return number;
        }
        throw new IllegalArgumentException("A cost key's " + name + " is a whole number: " + value);
    }

    /** Whether this key names a side of an "[A] or [B]" cost. */
    public boolean choosesAlternative() {
        return alternative >= 0;
    }

    /** This key as messages name it: its group and part, and its side when it names one. */
    @Override
    public String toString() {
        return group + " " + part + (choosesAlternative() ? " (alternative " + alternative + ")" : "");
    }
}
