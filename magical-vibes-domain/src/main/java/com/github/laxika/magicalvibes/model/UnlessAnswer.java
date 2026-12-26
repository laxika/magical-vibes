package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;
import java.util.List;
import java.util.UUID;

/**
 * Where the payers of an "unless" effect ({@code UnlessPaysEffect}, CR 118.12a) stand, kept on the resolving stack entry
 * so that another prompt answered before the resolution resumes (a trigger's or replacement's question during a
 * payment's choice) can't take it. Every player the payer subject names is asked in turn, in APNAP order, every one
 * even after another paid (CR 101.4); the branch is chosen once nobody is left to ask.
 *
 * @param effectIndex     the index of the effect in the entry's effects to resolve
 * @param remainingPayers the players still to be asked, the one being asked first; a player asked several times
 *                        ({@code UnlessPaysEffect.times}) is there once for each time left
 * @param paidPlayerIds   the players who chose to pay, in the order they were asked (CR 118.12: the choice, not what
 *                        happened); the branch for those who didn't reads them ({@code UnlessPaysEffect.eachUnless})
 * @param alternatives    the any-of ransom's alternatives the first remaining player is asked to choose from, each by its
 *                        place in Oracle order, the one they chose first once they did; empty before they are asked
 * @param payingPlayerId  the player paying the parts of an all-of ransom still to pay, or {@code null}
 * @param partsToPay      the parts of an all-of ransom still to pay once the part being paid (which asked) is done
 * @param choices         for a ransom paid together once everyone answered ({@code UnlessPaysEffect.payingTogether()}),
 *                        what each player who chose to pay chose to pay with, in the order they were asked, for every
 *                        object a "for each [object] … unless" asked about
 * @param remainingObjects for "for each [object] … unless" ({@code UnlessPaysEffect.forEach}), the objects still to be
 *                        asked about, the one being asked about first; {@code remainingPayers} and {@code paidPlayerIds}
 *                        are then that object's
 * @param unpaidObjectIds for "for each [object] … unless", the objects already asked about that nobody paid for
 */
public record UnlessAnswer(int effectIndex, List<UUID> remainingPayers, List<UUID> paidPlayerIds,
                           List<Integer> alternatives,
                           UUID payingPlayerId, List<CostEffect> partsToPay, List<Choice> choices,
                           List<UUID> remainingObjects, List<UUID> unpaidObjectIds) implements EntryProgress {

    /**
     * One player's choice to pay a ransom paid together: the permanents (to sacrifice or tap) or the cards of their hand
     * (to discard) they chose, none for a payment with nothing to choose (damage, a draw).
     *
     * @param payerId     the player who chose to pay
     * @param alternative which of an any-of ransom's alternatives they chose, by its place in Oracle order (0 for a
     *                    ransom paid in one way)
     * @param objectIds   the permanents or cards they chose
     * @param forObjectId the object "for each [object] … unless" asked about when they chose, or {@code null}
     */
    public record Choice(UUID payerId, int alternative, List<UUID> objectIds, UUID forObjectId) {
        public Choice {
            objectIds = List.copyOf(objectIds);
        }

        /** A choice made for no object in particular, of a ransom paid in one way. */
        public Choice(UUID payerId, List<UUID> objectIds) {
            this(payerId, 0, objectIds, null);
        }
    }

    /** The permanents and cards the {@code choices} already promise, which no later choice can promise again. */
    public static java.util.Set<UUID> promised(List<Choice> choices) {
        java.util.Set<UUID> promised = new java.util.HashSet<>();
        choices.forEach(choice -> promised.addAll(choice.objectIds()));
        return promised;
    }

    /**
     * How many payments {@code choices} make: one for each object of "for each [object] … unless" some player chose to
     * pay for ("unless its controller has you draw a card": a card for each), else one if any player chose to pay ("unless
     * any opponent has you draw a card": one card however many of them chose it).
     */
    public static int paymentCount(List<Choice> choices) {
        long forObjects = choices.stream().map(Choice::forObjectId).filter(java.util.Objects::nonNull).distinct()
                .count();
        return forObjects > 0 ? (int) forObjects : choices.isEmpty() ? 0 : 1;
    }

    public UnlessAnswer {
        remainingPayers = List.copyOf(remainingPayers);
        alternatives = List.copyOf(alternatives);
        paidPlayerIds = List.copyOf(paidPlayerIds);
        partsToPay = List.copyOf(partsToPay);
        choices = List.copyOf(choices);
        remainingObjects = List.copyOf(remainingObjects);
        unpaidObjectIds = List.copyOf(unpaidObjectIds);
    }

    @Override
    public boolean goesOnWith(EntryProgress earlier) {
        return earlier instanceof UnlessAnswer other && other.effectIndex == effectIndex;
    }

    public UnlessAnswer(int effectIndex, List<UUID> remainingPayers, List<UUID> paidPlayerIds,
                           List<Integer> alternatives,
                        UUID payingPlayerId, List<CostEffect> partsToPay, List<Choice> choices) {
        this(effectIndex, remainingPayers, paidPlayerIds, alternatives, payingPlayerId, partsToPay, choices, List.of(),
                List.of());
    }

    /** The state before anyone was asked: {@code payers} to ask, in APNAP order. */
    public static UnlessAnswer asking(int effectIndex, List<UUID> payers) {
        return new UnlessAnswer(effectIndex, payers, List.of(), List.of(), null, List.of(), List.of());
    }

    /**
     * The state of "for each [object] … unless" before anyone was asked: {@code objects} to ask about in order, the
     * first one's {@code payers} to ask, in APNAP order.
     */
    public static UnlessAnswer askingAbout(int effectIndex, List<UUID> objects, List<UUID> payers) {
        return new UnlessAnswer(effectIndex, payers, List.of(), List.of(), null, List.of(), List.of(), objects, List.of());
    }

    /** The object being asked about ("for each [object] … unless"), or {@code null}. */
    public UUID currentObject() {
        return remainingObjects.isEmpty() ? null : remainingObjects.getFirst();
    }

    /**
     * Every payer answered for the object being asked about: it counts as unpaid unless one of them chose to pay
     * ({@code skipped}: it was gone, nothing is done to it), and the next object's {@code payers} are asked. The choices
     * to pay together are kept for after the last object.
     */
    public UnlessAnswer nextObject(boolean skipped, List<UUID> payers) {
        List<UUID> unpaid = unpaidObjectIds;
        if (!skipped && !anyPaid() && currentObject() != null) {
            unpaid = new java.util.ArrayList<>(unpaidObjectIds);
            unpaid.add(currentObject());
        }
        List<UUID> rest = remainingObjects.isEmpty() ? List.of() : remainingObjects.subList(1, remainingObjects.size());
        return new UnlessAnswer(effectIndex, payers, List.of(), List.of(), null, List.of(), choices, rest, unpaid);
    }

    /** Whether a player chose to pay ("if a player does", CR 118.12). */
    public boolean anyPaid() {
        return !paidPlayerIds.isEmpty();
    }

    private List<UUID> withPaid(UUID payerId) {
        if (payerId == null || paidPlayerIds.contains(payerId)) {
            return paidPlayerIds;
        }
        List<UUID> next = new java.util.ArrayList<>(paidPlayerIds);
        next.add(payerId);
        return next;
    }

    /** The player being asked, or {@code null} once nobody is left. */
    public UUID currentPayer() {
        return remainingPayers.isEmpty() ? null : remainingPayers.getFirst();
    }

    /** The first remaining player answered: they leave the list, and {@code paid} counts towards "if a player does". */
    public UnlessAnswer answered(boolean paid) {
        return new UnlessAnswer(effectIndex, remainingPayers.isEmpty() ? List.of()
                : remainingPayers.subList(1, remainingPayers.size()), paid ? withPaid(currentPayer()) : paidPlayerIds,
                List.of(), payingPlayerId, partsToPay, choices, remainingObjects, unpaidObjectIds);
    }

    /** The first remaining player is asked which of the any-of ransom's {@code payable} alternatives they pay. */
    public UnlessAnswer offering(List<Integer> payable) {
        return new UnlessAnswer(effectIndex, remainingPayers, paidPlayerIds, payable, payingPlayerId, partsToPay, choices,
                remainingObjects, unpaidObjectIds);
    }

    /** The first remaining player chose to pay {@code alternative}, one of those they were offered: it comes first. */
    public UnlessAnswer choosing(int alternative) {
        List<Integer> next = new java.util.ArrayList<>(alternatives);
        next.remove(Integer.valueOf(alternative));
        next.addFirst(alternative);
        return offering(next);
    }

    /**
     * The first remaining player couldn't pay the alternative they chose (CR 118.3): they are asked for the others
     * they were offered, or, with none left, didn't pay.
     */
    public UnlessAnswer withoutChosenAlternative() {
        return alternatives.size() > 1 ? offering(alternatives.subList(1, alternatives.size())) : answered(false);
    }

    /** {@code payerId} still has {@code parts} of an all-of ransom to pay ({@code List.of()} once paid). */
    public UnlessAnswer paying(UUID payerId, List<CostEffect> parts) {
        return new UnlessAnswer(effectIndex, remainingPayers, paidPlayerIds, alternatives,
                parts.isEmpty() ? null : payerId, parts, choices, remainingObjects, unpaidObjectIds);
    }

    /**
     * The first remaining player chose to pay the first of their {@code alternatives} with {@code objectIds} (the
     * permanents or cards a pick chose, or none), for the object being asked about if any: kept until everyone
     * answered, then paid together with the others' choices. They leave the list.
     */
    public UnlessAnswer promising(List<UUID> objectIds) {
        List<Choice> next = new java.util.ArrayList<>(choices);
        next.add(new Choice(currentPayer(), alternatives.isEmpty() ? 0 : alternatives.getFirst(), objectIds,
                currentObject()));
        UnlessAnswer answered = answered(true);
        return new UnlessAnswer(effectIndex, answered.remainingPayers, answered.paidPlayerIds, List.of(),
                payingPlayerId, partsToPay, next, remainingObjects, unpaidObjectIds);
    }
}
