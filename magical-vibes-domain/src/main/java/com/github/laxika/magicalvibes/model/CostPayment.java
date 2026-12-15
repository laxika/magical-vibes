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
 * The objects a cast names to pay one of its costs, announced with the cast (CR 601.2b): the permanents it
 * sacrifices, taps, returns or removes counters from, the hand cards it discards, reveals or exiles, and the graveyard
 * cards it exiles. {@link #costId()} says which cost: a {@link CostId} kind, or a {@link CostKey} naming one cost the
 * engine lists for the cast ({@link CostRef}). A request holds its payments in one list, at most one per cost
 * ({@link #normalize}), and a cost's payer reads the entry of its cost ({@link #find}, {@link #findOrEmpty}).
 *
 * <p>A {@link CostId} payment names only the objects its id takes ({@link CostId#permanents()},
 * {@link CostId#handCards()}, {@link CostId#graveyardCards()}): one naming objects in a slot its cost has none of is
 * refused, so a client or AI bug is reported instead of leaving the cost's objects unread. That holds for every way a
 * payment is made: the factories, {@link #as}, {@link #adding} and the wire. A {@link CostKey} payment is checked
 * against what its cost takes when the cast is validated, before anything is paid (CR 601.2h), since only the cast
 * knows its costs.
 *
 * <p>A graveyard index on a cast from a graveyard counts that graveyard without the card being cast, which has left
 * it by the time the cost is paid (CR 601.2a). The lists are unmodifiable copies, and a {@code null} list is empty.
 *
 * <p>The factories that take one list or one object return {@code null} when given {@code null}, and a request
 * builder's {@code pay(null)} names nothing. A {@link CostKey} payment naming no object is an announcement: keyed to a
 * side of an "[A] or [B]" cost it announces that the cast pays that side (CR 601.2b), which is how a side taking no
 * object, such as paying life or mana, is chosen; keyed to any other cost it names none of that cost's objects, as no
 * payment does, and the cost's own validator decides whether none pays it: a cost whose number of objects the caster
 * picks (any number, X, up to one) is paid with none, and one that asks for a fixed number is refused, as it couldn't
 * be paid (CR 601.2h). A {@link CostId} payment naming no object announces nothing and is the same as none
 * ({@link #dropEmpty}).
 */
public record CostPayment(CostRef costId, List<UUID> permanentIds, List<Integer> handCardIndices,
                          List<Integer> graveyardCardIndices) {

    public CostPayment {
        Objects.requireNonNull(costId, "costId");
        permanentIds = copyOrEmpty(permanentIds);
        handCardIndices = copyOrEmpty(handCardIndices);
        graveyardCardIndices = copyOrEmpty(graveyardCardIndices);
        if (costId instanceof CostId id) {
            requireFits(id, id.permanents(), id.handCards(), id.graveyardCards(), permanentIds, handCardIndices,
                    graveyardCardIndices);
        }
    }

    /**
     * Refuses this payment unless it names only what its cost takes: {@code permanents}, {@code handCards} and
     * {@code graveyardCards} for each kind of object.
     *
     * @throws IllegalArgumentException naming the cost and the kind of object that doesn't fit
     */
    public void requireFits(Takes permanents, Takes handCards, Takes graveyardCards) {
        requireFits(costId, permanents, handCards, graveyardCards, permanentIds, handCardIndices,
                graveyardCardIndices);
    }

    /** A payment of {@code costId} naming these objects. */
    public static CostPayment of(CostRef costId, List<UUID> permanentIds, List<Integer> handCardIndices,
                                 List<Integer> graveyardCardIndices) {
        return new CostPayment(costId, permanentIds, handCardIndices, graveyardCardIndices);
    }

    /** A payment of {@code costId} naming no object: for a {@link CostKey}, its announcement. */
    public static CostPayment none(CostRef costId) {
        return new CostPayment(costId, List.of(), List.of(), List.of());
    }

    /** A payment of {@code costId} naming the one permanent {@code permanentId}, or {@code null} when it is null. */
    public static CostPayment permanent(CostRef costId, UUID permanentId) {
        return permanentId == null ? null : new CostPayment(costId, List.of(permanentId), List.of(), List.of());
    }

    /** A payment of {@code costId} naming {@code permanentIds}, or {@code null} when the list is null. */
    public static CostPayment permanents(CostRef costId, List<UUID> permanentIds) {
        return permanentIds == null ? null : new CostPayment(costId, permanentIds, List.of(), List.of());
    }

    /** A payment of {@code costId} naming the one hand card {@code handCardIndex}, or {@code null} when it is null. */
    public static CostPayment handCard(CostRef costId, Integer handCardIndex) {
        return handCardIndex == null ? null : new CostPayment(costId, List.of(), List.of(handCardIndex), List.of());
    }

    /** A payment of {@code costId} naming {@code handCardIndices}, or {@code null} when the list is null. */
    public static CostPayment handCards(CostRef costId, List<Integer> handCardIndices) {
        return handCardIndices == null ? null : new CostPayment(costId, List.of(), handCardIndices, List.of());
    }

    /** A payment of {@code costId} naming {@code graveyardCardIndices}, or {@code null} when the list is null. */
    public static CostPayment graveyardCards(CostRef costId, List<Integer> graveyardCardIndices) {
        return graveyardCardIndices == null ? null
                : new CostPayment(costId, List.of(), List.of(), graveyardCardIndices);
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

    /** Whether no object is named. */
    public boolean isEmpty() {
        return permanentIds.isEmpty() && handCardIndices.isEmpty() && graveyardCardIndices.isEmpty();
    }

    /**
     * This payment for {@code otherCostId}, naming the same objects.
     *
     * @throws IllegalArgumentException when {@code otherCostId} doesn't take them
     */
    public CostPayment as(CostRef otherCostId) {
        return new CostPayment(otherCostId, permanentIds, handCardIndices, graveyardCardIndices);
    }

    /**
     * An unmodifiable copy of {@code payments} in {@link CostRef#ORDER}, so two requests naming the same payments are
     * equal; empty when it is {@code null}.
     *
     * @throws IllegalArgumentException when an entry is {@code null} or two entries pay the same cost
     */
    public static List<CostPayment> normalize(List<CostPayment> payments) {
        if (payments == null || payments.isEmpty()) {
            return List.of();
        }
        Set<CostRef> seen = new HashSet<>();
        for (CostPayment payment : payments) {
            if (payment == null) {
                throw new IllegalArgumentException("A cost payment can't be null");
            }
            if (!seen.add(payment.costId())) {
                throw new IllegalArgumentException("Two payments for the cost " + payment.costId());
            }
        }
        return payments.stream().sorted(Comparator.comparing(CostPayment::costId, CostRef.ORDER)).toList();
    }

    /**
     * {@code payments} without the {@link CostId} entries that name no object, which announce nothing; a {@link CostKey}
     * entry naming none is kept, as it announces its cost.
     */
    public static List<CostPayment> dropEmpty(List<CostPayment> payments) {
        return payments.stream().filter(payment -> !payment.isEmpty() || payment.costId() instanceof CostKey).toList();
    }

    /** The entry of {@code payments} paying {@code costId}, or {@code null} when none does. */
    public static CostPayment find(List<CostPayment> payments, CostRef costId) {
        for (CostPayment payment : payments) {
            if (payment.costId().equals(costId)) {
                return payment;
            }
        }
        return null;
    }

    /** The entry of {@code payments} paying {@code costId}, or one naming no object when none does. */
    public static CostPayment findOrEmpty(List<CostPayment> payments, CostRef costId) {
        CostPayment payment = find(payments, costId);
        return payment != null ? payment : none(costId);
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
            if (existing.costId().equals(payment.costId())) {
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
     * permanents and its cards this way, one call each.
     *
     * @throws IllegalArgumentException when the joined objects don't fit the cost, as a second object of a cost that
     *                                  takes one doesn't
     */
    public static List<CostPayment> adding(List<CostPayment> payments, CostPayment payment) {
        if (payment == null) {
            return payments;
        }
        CostPayment existing = find(payments, payment.costId());
        if (existing == null) {
            return with(payments, payment);
        }
        return with(payments, new CostPayment(payment.costId(), concat(existing.permanentIds, payment.permanentIds),
                concat(existing.handCardIndices, payment.handCardIndices),
                concat(existing.graveyardCardIndices, payment.graveyardCardIndices)));
    }

    private static void requireFits(CostRef costId, Takes permanents, Takes handCards, Takes graveyardCards,
                                    List<UUID> permanentIds, List<Integer> handCardIndices,
                                    List<Integer> graveyardCardIndices) {
        requireTakes(costId, permanents, permanentIds.size(), "permanent");
        requireTakes(costId, handCards, handCardIndices.size(), "hand card");
        requireTakes(costId, graveyardCards, graveyardCardIndices.size(), "graveyard card");
    }

    private static void requireTakes(CostRef costId, Takes takes, int count, String kind) {
        if (!takes.allows(count)) {
            throw new IllegalArgumentException(takes == Takes.NONE
                    ? "The cost " + costId + " takes no " + kind
                    : "The cost " + costId + " takes one " + kind + ", not " + count);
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
