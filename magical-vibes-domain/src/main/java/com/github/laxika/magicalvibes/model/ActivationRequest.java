package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * One request to activate an activated ability: the object and ability, and every choice its controller announces
 * with the activation (CR 602.2b, 601.2b) and the targets it chooses (CR 601.2c), whatever zone the ability is
 * activated from. A request stopped for a choice keeps it to be made again, the answer added through
 * {@link #toBuilder()}. Plain data, permanents and cards named by id or index, so a simulation copy activates it on its
 * own state. Build one with {@link #from(ActivationSource)}; every component left out takes the default its
 * {@link Builder} setter names.
 *
 * <p>Every list is an unmodifiable copy, and a {@code null} list is empty. {@code damageAssignments} is {@code null}
 * when the request assigns nothing, which isn't the same as an empty assignment. A cost payment naming no object is
 * kept, as it announces its cost ({@link CostPayment}).
 *
 * <p>The ability: {@code source} names its object and zone, {@code abilityIndex} its index among the activated abilities
 * that object has in that zone, as the client lists them.
 *
 * <p>How it is activated: {@code xValue} is the X it announces, or a modal ability's mode selection when its mode is
 * chosen as it is activated; {@code null} announces none, which is not 0: a modal ability refuses it, and an ability
 * whose X a cost sets (the cards it discards, the counters it removes) asks for it. {@code targetId} is its one target
 * and {@code targetZone} the zone that target is in when it isn't a permanent or player on the battlefield (a graveyard
 * card), {@code targetIds} its targets when it has several, {@code damageAssignments} how it divides its damage among
 * them (CR 601.2d). {@code opponentTargetChosen} says that the target an opponent chooses for it ("target creature an
 * opponent chooses") has been chosen and is {@code targetId}.
 *
 * <p>How its costs are paid: {@code costPayments} name what each cost other than its mana sacrifices, taps,
 * discards, exiles, reveals or returns, one entry per cost ({@link CostKey}, {@link #payment}): the ability's own costs
 * under {@link CostKey.Group#ABILITY}, those a permanent imposes under {@link CostKey.Group#IMPOSED}.
 * {@code chosenCounterTypes} are the kinds of counter a cost removing counters of any kind removes, one per counter, as
 * far as they are chosen: an activation stopped to ask for the next kind is made again with it added (CR 601.2h).
 * {@code closedCosts} are the costs paid with any number of permanents chosen one at a time beyond what they need
 * whose payer chose to add no more: crew's or saddle's "tap any number of other untapped creatures you control with
 * total power N or greater" (CR 702.122a, 702.171a), once the creatures named have that power.
 * {@code phyrexianLifeCount} is how many Phyrexian mana symbols of its mana cost are paid with 2 life each, announced
 * before anything is paid (CR 107.4f, 601.2b); {@code null} hasn't announced it, and asks when both ways are possible.
 * {@code paymentIntent} is what a mana ability is activated to pay for ({@link ManaPaymentIntent}), advisory only and
 * {@code null} when unknown.
 */
public record ActivationRequest(ActivationSource source, int abilityIndex, Integer xValue, UUID targetId,
                                Zone targetZone, List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
                                boolean opponentTargetChosen, List<CostPayment> costPayments,
                                List<CounterType> chosenCounterTypes, List<CostKey> closedCosts,
                                Integer phyrexianLifeCount, ManaPaymentIntent paymentIntent,
                                List<ChoiceContext.PlannedCounters> costCounters) {

    public ActivationRequest {
        costCounters = costCounters == null ? null : List.copyOf(costCounters);
        Objects.requireNonNull(source, "source");
        targetIds = copyOrEmpty(targetIds);
        damageAssignments = damageAssignments == null ? null
                : Collections.unmodifiableMap(new LinkedHashMap<>(damageAssignments));
        costPayments = CostPayment.normalize(costPayments);
        chosenCounterTypes = copyOrEmpty(chosenCounterTypes);
        closedCosts = copyOrEmpty(closedCosts);
    }

    /** A request to activate an ability of {@code source}. */
    public static Builder from(ActivationSource source) {
        return new Builder(source);
    }

    /** A builder holding every component of this request. */
    public Builder toBuilder() {
        return new Builder(this);
    }

    /** The X the request announces, 0 when it announces none. */
    public int x() {
        return xValue != null ? xValue : 0;
    }

    /** Whether the request announces an X (or a modal ability's mode selection). */
    public boolean announcesX() {
        return xValue != null;
    }

    /** The objects the request names to pay {@code key}: its entry, or one naming nothing when it has none. */
    public CostPayment payment(CostKey key) {
        return CostPayment.findOrEmpty(costPayments, key);
    }

    /** Whether the request has an entry for {@code key}, even one naming no object. */
    public boolean names(CostKey key) {
        return CostPayment.find(costPayments, key) != null;
    }

    /** Whether the payer of the cost {@code key} chose to add no more objects to it ({@code closedCosts}). */
    public boolean closes(CostKey key) {
        return closedCosts.contains(key);
    }

    private static <T> List<T> copyOrEmpty(List<T> list) {
        return list == null || list.isEmpty() ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }

    /**
     * Builds an {@link ActivationRequest}. Each component starts at its default: {@code abilityIndex} 0, a boolean
     * {@code false}, a list empty and everything else {@code null}.
     */
    public static final class Builder {
        private final ActivationSource source;
        private int abilityIndex;
        private Integer xValue;
        private UUID targetId;
        private Zone targetZone;
        private List<UUID> targetIds = List.of();
        private Map<UUID, Integer> damageAssignments;
        private boolean opponentTargetChosen;
        private List<CostPayment> costPayments = List.of();
        private List<CounterType> chosenCounterTypes = List.of();
        private List<CostKey> closedCosts = List.of();
        private Integer phyrexianLifeCount;
        private ManaPaymentIntent paymentIntent;
        private List<ChoiceContext.PlannedCounters> costCounters;

        private Builder(ActivationSource source) {
            this.source = Objects.requireNonNull(source, "source");
        }

        private Builder(ActivationRequest request) {
            source = request.source;
            abilityIndex = request.abilityIndex;
            xValue = request.xValue;
            targetId = request.targetId;
            targetZone = request.targetZone;
            targetIds = request.targetIds;
            damageAssignments = request.damageAssignments;
            opponentTargetChosen = request.opponentTargetChosen;
            costPayments = request.costPayments;
            chosenCounterTypes = request.chosenCounterTypes;
            closedCosts = request.closedCosts;
            phyrexianLifeCount = request.phyrexianLifeCount;
            paymentIntent = request.paymentIntent;
            costCounters = request.costCounters;
        }

        /** The ability's index among its object's abilities in its zone; {@code null}, as the wire sends none, is 0. */
        public Builder abilityIndex(Integer abilityIndex) {
            this.abilityIndex = abilityIndex != null ? abilityIndex : 0;
            return this;
        }

        /** The X the activation announces, or a modal ability's mode selection; {@code null} announces none. */
        public Builder xValue(Integer xValue) {
            this.xValue = xValue;
            return this;
        }

        public Builder targetId(UUID targetId) {
            this.targetId = targetId;
            return this;
        }

        public Builder targetZone(Zone targetZone) {
            this.targetZone = targetZone;
            return this;
        }

        public Builder targetIds(List<UUID> targetIds) {
            this.targetIds = targetIds;
            return this;
        }

        public Builder damageAssignments(Map<UUID, Integer> damageAssignments) {
            this.damageAssignments = damageAssignments;
            return this;
        }

        /** Whether the target an opponent chooses for the ability has been chosen ({@code targetId}). */
        public Builder opponentTargetChosen(boolean opponentTargetChosen) {
            this.opponentTargetChosen = opponentTargetChosen;
            return this;
        }

        /**
         * Names {@code payment}'s objects to pay its cost, in place of any named for it so far; a {@code null} payment,
         * as the {@link CostPayment} factories give for a {@code null} object, names nothing. A payment naming no
         * object announces its cost (a side of an "[A] or [B]" cost that takes none).
         */
        public Builder pay(CostPayment payment) {
            this.costPayments = CostPayment.with(costPayments, payment);
            return this;
        }

        /**
         * Adds {@code payment}'s objects to those named for its cost so far: a cost whose objects are chosen one at a
         * time; a {@code null} payment names nothing.
         */
        public Builder payMore(CostPayment payment) {
            this.costPayments = CostPayment.adding(costPayments, payment);
            return this;
        }

        /** Names {@code costPayments} in place of every payment named so far. */
        public Builder costPayments(List<CostPayment> costPayments) {
            this.costPayments = costPayments == null ? List.of() : costPayments;
            return this;
        }

        public Builder chosenCounterTypes(List<CounterType> chosenCounterTypes) {
            this.chosenCounterTypes = chosenCounterTypes;
            return this;
        }

        /** Records that the payer of the cost {@code key} chose to add no more objects to it. */
        public Builder close(CostKey key) {
            if (!closedCosts.contains(key)) {
                List<CostKey> closed = new ArrayList<>(closedCosts);
                closed.add(key);
                this.closedCosts = closed;
            }
            return this;
        }

        /** How many Phyrexian symbols of the mana cost are paid with 2 life each; {@code null} hasn't announced it. */
        public Builder phyrexianLifeCount(Integer phyrexianLifeCount) {
            this.phyrexianLifeCount = phyrexianLifeCount;
            return this;
        }

        public Builder paymentIntent(ManaPaymentIntent paymentIntent) {
            this.paymentIntent = paymentIntent;
            return this;
        }

        /**
         * The counters its costs put, as the replacement orders chosen for them leave them (CR 616.1); {@code null} when
         * none was asked.
         */
        public Builder costCounters(List<ChoiceContext.PlannedCounters> costCounters) {
            this.costCounters = costCounters;
            return this;
        }

        public ActivationRequest build() {
            return new ActivationRequest(source, abilityIndex, xValue, targetId, targetZone, targetIds,
                    damageAssignments, opponentTargetChosen, costPayments, chosenCounterTypes, closedCosts,
                    phyrexianLifeCount, paymentIntent, costCounters);
        }
    }
}
