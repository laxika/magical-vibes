package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The objects a cast or an activation names to pay one of its costs, announced with it (CR 601.2b, 602.2b): the
 * permanents it sacrifices, taps, returns or removes counters from, the hand cards it discards, reveals or exiles, the
 * graveyard cards it exiles, and the cards it names by id where an index can't name them. {@link #key()} says which
 * cost: the {@link CostKey} of one cost the engine lists for the cast or the ability. A request holds its payments in
 * one list, at most one per cost ({@link #normalize}), and a cost's payer reads the entry of its cost ({@link #find},
 * {@link #findOrEmpty}).
 *
 * <p>A payment is checked against what its cost takes when the cast or activation is validated, before anything is
 * paid (CR 601.2h), since only the cast or the ability knows its costs.
 *
 * <p>A graveyard index on a cast from a graveyard counts that graveyard without the card being cast, which has left
 * it by the time the cost is paid (CR 601.2a). {@code cardIds} name cards in any player's graveyard, in exile, in a
 * library or a spell on the stack, which a cost takes and an index into the payer's own hand or graveyard can't name;
 * no cast cost takes them. The lists are unmodifiable copies, and a {@code null} list is empty.
 *
 * <p>The factories that take one list or one object return {@code null} when given {@code null}, and a request
 * builder's {@code pay(null)} names nothing. A payment naming no object is an announcement: keyed to a side of an
 * "[A] or [B]" cost it announces that the cast pays that side (CR 601.2b), which is how a side taking no object, such
 * as paying life or mana, is chosen; keyed to any other cost it names none of that cost's objects, as no payment does,
 * and the cost's own validator decides whether none pays it: a cost whose number of objects the caster picks (any
 * number, X, up to one) is paid with none, and one that asks for a fixed number is refused, as it couldn't be paid
 * (CR 601.2h).
 */
public record CostPayment(CostKey key, List<UUID> permanentIds, List<Integer> handCardIndices,
                          List<Integer> graveyardCardIndices, List<UUID> cardIds) {

    public CostPayment {
        Objects.requireNonNull(key, "key");
        permanentIds = copyOrEmpty(permanentIds);
        handCardIndices = copyOrEmpty(handCardIndices);
        graveyardCardIndices = copyOrEmpty(graveyardCardIndices);
        cardIds = copyOrEmpty(cardIds);
    }

    /** A payment naming no card by id, as every cast's payment is. */
    public CostPayment(CostKey key, List<UUID> permanentIds, List<Integer> handCardIndices,
                       List<Integer> graveyardCardIndices) {
        this(key, permanentIds, handCardIndices, graveyardCardIndices, List.of());
    }

    /**
     * Refuses this payment unless it names only what its cost takes: {@code permanents}, {@code handCards} and
     * {@code graveyardCards} for each kind of object, and no card by id.
     *
     * @throws IllegalArgumentException naming the cost and the kind of object that doesn't fit
     */
    public void requireFits(Takes permanents, Takes handCards, Takes graveyardCards) {
        requireFits(permanents, handCards, graveyardCards, Takes.NONE);
    }

    /**
     * Refuses this payment unless it names only what its cost takes: {@code permanents}, {@code handCards},
     * {@code graveyardCards} and {@code cards} named by id for each kind of object.
     *
     * @throws IllegalArgumentException naming the cost and the kind of object that doesn't fit
     */
    public void requireFits(Takes permanents, Takes handCards, Takes graveyardCards, Takes cards) {
        requireTakes(permanents, permanentIds.size(), "permanent");
        requireTakes(handCards, handCardIndices.size(), "hand card");
        requireTakes(graveyardCards, graveyardCardIndices.size(), "graveyard card");
        requireTakes(cards, cardIds.size(), "card named by id");
    }

    /** A payment of {@code key} naming these objects. */
    public static CostPayment of(CostKey key, List<UUID> permanentIds, List<Integer> handCardIndices,
                                 List<Integer> graveyardCardIndices) {
        return new CostPayment(key, permanentIds, handCardIndices, graveyardCardIndices);
    }

    /** A payment of {@code key} naming no object: its announcement. */
    public static CostPayment none(CostKey key) {
        return new CostPayment(key, List.of(), List.of(), List.of());
    }

    /** A payment of {@code key} naming the one permanent {@code permanentId}, or {@code null} when it is null. */
    public static CostPayment permanent(CostKey key, UUID permanentId) {
        return permanentId == null ? null : new CostPayment(key, List.of(permanentId), List.of(), List.of());
    }

    /** A payment of {@code key} naming {@code permanentIds}, or {@code null} when the list is null. */
    public static CostPayment permanents(CostKey key, List<UUID> permanentIds) {
        return permanentIds == null ? null : new CostPayment(key, permanentIds, List.of(), List.of());
    }

    /** A payment of {@code key} naming the one hand card {@code handCardIndex}, or {@code null} when it is null. */
    public static CostPayment handCard(CostKey key, Integer handCardIndex) {
        return handCardIndex == null ? null : new CostPayment(key, List.of(), List.of(handCardIndex), List.of());
    }

    /** A payment of {@code key} naming {@code handCardIndices}, or {@code null} when the list is null. */
    public static CostPayment handCards(CostKey key, List<Integer> handCardIndices) {
        return handCardIndices == null ? null : new CostPayment(key, List.of(), handCardIndices, List.of());
    }

    /** A payment of {@code key} naming {@code graveyardCardIndices}, or {@code null} when the list is null. */
    public static CostPayment graveyardCards(CostKey key, List<Integer> graveyardCardIndices) {
        return graveyardCardIndices == null ? null
                : new CostPayment(key, List.of(), List.of(), graveyardCardIndices);
    }

    /** A payment of {@code key} naming these objects, and {@code cardIds} by id. */
    public static CostPayment of(CostKey key, List<UUID> permanentIds, List<Integer> handCardIndices,
                                 List<Integer> graveyardCardIndices, List<UUID> cardIds) {
        return new CostPayment(key, permanentIds, handCardIndices, graveyardCardIndices, cardIds);
    }

    /** A payment of {@code key} naming the one card {@code cardId} by id, or {@code null} when it is null. */
    public static CostPayment card(CostKey key, UUID cardId) {
        return cardId == null ? null : new CostPayment(key, List.of(), List.of(), List.of(), List.of(cardId));
    }

    /** A payment of {@code key} naming {@code cardIds} by id, or {@code null} when the list is null. */
    public static CostPayment cardIds(CostKey key, List<UUID> cardIds) {
        return cardIds == null ? null : new CostPayment(key, List.of(), List.of(), List.of(), cardIds);
    }

    /**
     * The one permanent named, or {@code null} when none or several are; several only for a cost that takes any
     * number.
     */
    public UUID permanentId() {
        return permanentIds.size() == 1 ? permanentIds.getFirst() : null;
    }

    /**
     * The one hand card named, or {@code null} when none or several are; several only for a cost that takes any
     * number.
     */
    public Integer handCardIndex() {
        return handCardIndices.size() == 1 ? handCardIndices.getFirst() : null;
    }

    /**
     * The one card named by id, or {@code null} when none or several are; several only for a cost that takes any
     * number.
     */
    public UUID cardId() {
        return cardIds.size() == 1 ? cardIds.getFirst() : null;
    }

    /** Whether no object is named. */
    public boolean isEmpty() {
        return permanentIds.isEmpty() && handCardIndices.isEmpty() && graveyardCardIndices.isEmpty()
                && cardIds.isEmpty();
    }

    /**
     * An unmodifiable copy of {@code payments} in {@link CostKey#ORDER}, so two requests naming the same payments are
     * equal; empty when it is {@code null}.
     *
     * @throws IllegalArgumentException when an entry is {@code null} or two entries pay the same cost
     */
    public static List<CostPayment> normalize(List<CostPayment> payments) {
        if (payments == null || payments.isEmpty()) {
            return List.of();
        }
        Set<CostKey> seen = new HashSet<>();
        for (CostPayment payment : payments) {
            if (payment == null) {
                throw new IllegalArgumentException("A cost payment can't be null");
            }
            if (!seen.add(payment.key())) {
                throw new IllegalArgumentException("Two payments for the cost " + payment.key());
            }
        }
        return payments.stream().sorted(Comparator.comparing(CostPayment::key, CostKey.ORDER)).toList();
    }

    /** The entry of {@code payments} paying {@code key}, or {@code null} when none does. */
    public static CostPayment find(List<CostPayment> payments, CostKey key) {
        for (CostPayment payment : payments) {
            if (payment.key().equals(key)) {
                return payment;
            }
        }
        return null;
    }

    /** The entry of {@code payments} paying {@code key}, or one naming no object when none does. */
    public static CostPayment findOrEmpty(List<CostPayment> payments, CostKey key) {
        CostPayment payment = find(payments, key);
        return payment != null ? payment : none(key);
    }

    /**
     * {@code payments} with {@code payment} in place of the entry paying the same cost, or added after the others
     * when none does; unchanged when {@code payment} is {@code null}.
     */
    public static List<CostPayment> with(List<CostPayment> payments, CostPayment payment) {
        if (payment == null) {
            return payments;
        }
        List<CostPayment> result = new ArrayList<>(payments.size() + 1);
        boolean replaced = false;
        for (CostPayment existing : payments) {
            if (existing.key().equals(payment.key())) {
                result.add(payment);
                replaced = true;
            } else {
                result.add(existing);
            }
        }
        if (!replaced) {
            result.add(payment);
        }
        return List.copyOf(result);
    }

    /**
     * {@code payments} with {@code payment}'s objects added to the entry paying the same cost, or with it added after
     * the others when none does; unchanged when {@code payment} is {@code null}. A request builder names a cost's
     * permanents and its cards this way, one call each; whether the joined objects fit the cost is checked when the
     * cast or activation is validated.
     */
    public static List<CostPayment> adding(List<CostPayment> payments, CostPayment payment) {
        if (payment == null) {
            return payments;
        }
        CostPayment existing = find(payments, payment.key());
        if (existing == null) {
            return with(payments, payment);
        }
        return with(payments, new CostPayment(payment.key(), concat(existing.permanentIds, payment.permanentIds),
                concat(existing.handCardIndices, payment.handCardIndices),
                concat(existing.graveyardCardIndices, payment.graveyardCardIndices),
                concat(existing.cardIds, payment.cardIds)));
    }

    private void requireTakes(Takes takes, int count, String kind) {
        if (!takes.allows(count)) {
            throw new IllegalArgumentException(takes == Takes.NONE
                    ? "The cost " + key + " takes no " + kind
                    : "The cost " + key + " takes one " + kind + ", not " + count);
        }
    }

    private static <T> List<T> concat(List<T> first, List<T> second) {
        List<T> result = new ArrayList<>(first);
        result.addAll(second);
        return result;
    }

    private static <T> List<T> copyOrEmpty(List<T> list) {
        return list == null || list.isEmpty() ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }
}
