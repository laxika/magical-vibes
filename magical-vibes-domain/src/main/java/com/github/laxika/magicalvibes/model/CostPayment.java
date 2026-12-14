package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The objects a cast names to pay one of its costs, announced with the cast (CR 601.2b): the permanents it
 * sacrifices, taps, returns or removes counters from, the hand cards it discards, reveals or exiles, and the graveyard
 * cards it exiles. {@link #costId()} says which cost. A request holds its payments in one list, at most one per id
 * ({@link #normalize}), and a cost's payer reads the entry with its id ({@link #find}, {@link #findOrEmpty}).
 *
 * <p>A payment names only the objects its cost takes ({@link CostId#permanents()}, {@link CostId#handCards()},
 * {@link CostId#graveyardCards()}): one naming objects in a slot its cost has none of, several where it takes one, or
 * one of each where it takes one object in all ({@link CostId#oneObjectInAll()}) is refused, so a client or AI bug is
 * reported instead of leaving the cost's objects unread. That holds for every way a payment is made: the factories,
 * {@link #as}, {@link #adding} and the wire.
 *
 * <p>A graveyard index on a cast from a graveyard counts that graveyard without the card being cast, which has left
 * it by the time the cost is paid (CR 601.2a). The lists are unmodifiable copies, and a {@code null} list is empty.
 *
 * <p>The factories that take one list or one object return {@code null} when given {@code null}, and a request
 * builder's {@code pay(null)} names nothing. A payment naming no object is the same as none ({@link #dropEmpty}), save
 * where a request says otherwise: a cast from a graveyard tells an empty {@link CostId#GRAVEYARD_EXILE} from none, and
 * a wire request an empty {@link CostId#ALTERNATIVE_COST}.
 */
public record CostPayment(CostId costId, List<UUID> permanentIds, List<Integer> handCardIndices,
                          List<Integer> graveyardCardIndices) {

    public CostPayment {
        Objects.requireNonNull(costId, "costId");
        permanentIds = copyOrEmpty(permanentIds);
        handCardIndices = copyOrEmpty(handCardIndices);
        graveyardCardIndices = copyOrEmpty(graveyardCardIndices);
        requireTakes(costId, costId.permanents(), permanentIds.size(), "permanent");
        requireTakes(costId, costId.handCards(), handCardIndices.size(), "hand card");
        requireTakes(costId, costId.graveyardCards(), graveyardCardIndices.size(), "graveyard card");
        if (costId.oneObjectInAll()
                && permanentIds.size() + handCardIndices.size() + graveyardCardIndices.size() > 1) {
            throw new IllegalArgumentException("The cost " + costId + " takes one object in all");
        }
    }

    /** A payment of {@code costId} naming these objects. */
    public static CostPayment of(CostId costId, List<UUID> permanentIds, List<Integer> handCardIndices,
                                 List<Integer> graveyardCardIndices) {
        return new CostPayment(costId, permanentIds, handCardIndices, graveyardCardIndices);
    }

    /** A payment of {@code costId} naming no object. */
    public static CostPayment none(CostId costId) {
        return new CostPayment(costId, List.of(), List.of(), List.of());
    }

    /** A payment of {@code costId} naming the one permanent {@code permanentId}, or {@code null} when it is null. */
    public static CostPayment permanent(CostId costId, UUID permanentId) {
        return permanentId == null ? null : new CostPayment(costId, List.of(permanentId), List.of(), List.of());
    }

    /** A payment of {@code costId} naming {@code permanentIds}, or {@code null} when the list is null. */
    public static CostPayment permanents(CostId costId, List<UUID> permanentIds) {
        return permanentIds == null ? null : new CostPayment(costId, permanentIds, List.of(), List.of());
    }

    /** A payment of {@code costId} naming the one hand card {@code handCardIndex}, or {@code null} when it is null. */
    public static CostPayment handCard(CostId costId, Integer handCardIndex) {
        return handCardIndex == null ? null : new CostPayment(costId, List.of(), List.of(handCardIndex), List.of());
    }

    /** A payment of {@code costId} naming {@code handCardIndices}, or {@code null} when the list is null. */
    public static CostPayment handCards(CostId costId, List<Integer> handCardIndices) {
        return handCardIndices == null ? null : new CostPayment(costId, List.of(), handCardIndices, List.of());
    }

    /** A payment of {@code costId} naming {@code graveyardCardIndices}, or {@code null} when the list is null. */
    public static CostPayment graveyardCards(CostId costId, List<Integer> graveyardCardIndices) {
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
    public CostPayment as(CostId otherCostId) {
        return new CostPayment(otherCostId, permanentIds, handCardIndices, graveyardCardIndices);
    }

    /**
     * An unmodifiable copy of {@code payments} in {@link CostId} order, so two requests naming the same payments are
     * equal; empty when it is {@code null}.
     *
     * @throws IllegalArgumentException when an entry is {@code null} or two entries pay the same cost
     */
    public static List<CostPayment> normalize(List<CostPayment> payments) {
        if (payments == null || payments.isEmpty()) {
            return List.of();
        }
        Set<CostId> seen = EnumSet.noneOf(CostId.class);
        for (CostPayment payment : payments) {
            if (payment == null) {
                throw new IllegalArgumentException("A cost payment can't be null");
            }
            if (!seen.add(payment.costId())) {
                throw new IllegalArgumentException("Two payments for the cost " + payment.costId());
            }
        }
        return payments.stream().sorted(Comparator.comparing(CostPayment::costId)).toList();
    }

    /** {@code payments} without the entries that name no object, save those paying one of {@code keptWhenEmpty}. */
    public static List<CostPayment> dropEmpty(List<CostPayment> payments, CostId... keptWhenEmpty) {
        Set<CostId> kept = EnumSet.noneOf(CostId.class);
        kept.addAll(List.of(keptWhenEmpty));
        return payments.stream().filter(payment -> !payment.isEmpty() || kept.contains(payment.costId())).toList();
    }

    /** The entry of {@code payments} paying {@code costId}, or {@code null} when none does. */
    public static CostPayment find(List<CostPayment> payments, CostId costId) {
        for (CostPayment payment : payments) {
            if (payment.costId() == costId) {
                return payment;
            }
        }
        return null;
    }

    /** The entry of {@code payments} paying {@code costId}, or one naming no object when none does. */
    public static CostPayment findOrEmpty(List<CostPayment> payments, CostId costId) {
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
            if (existing.costId() == payment.costId()) {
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

    private static void requireTakes(CostId costId, CostId.Takes takes, int count, String kind) {
        if (!takes.allows(count)) {
            throw new IllegalArgumentException(takes == CostId.Takes.NONE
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
