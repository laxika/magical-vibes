package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * The objects a cast from a graveyard, from exile or from the top of a library names to pay its additional costs,
 * announced with the cast (CR 601.2b) and read from the same request fields a cast from hand uses. Each filled-in field
 * also announces which alternative of an "[A] or [B]" additional cost is paid: {@code sacrificePermanentId} a
 * sacrifice, a blight or the Food of a forage; {@code sacrificePermanentIds} the permanents a tap alternative taps;
 * {@code exileGraveyardCardIndices} the graveyard cards a graveyard-exile alternative or a forage exiles;
 * {@code discardHandCardIndex} a discard; {@code payLifeForAdditionalCost} the life alternative. With none filled in,
 * the mana alternative is paid. {@code kicked} announces the kicker (CR 702.33a); {@code repeatedAdditionalCosts} the
 * payments of a cost that may be paid any number of times, such as multikicker (CR 702.33c), squad or a later instance
 * of offspring (CR 702.175b), one entry per payment, as a hand cast names them.
 *
 * <p>The objects the kicker's costs name are {@code kickerObjects}, and those the repeated payments name (the
 * graveyard cards squad exiles, the hand cards it discards) are {@code repeatedCostObjects}: fields of their own, so
 * they combine with a cast whose own costs name objects through the fields above (retrace, jump-start, escape).
 *
 * <p>{@code modalXValue} is the X announced for a modal spell with {@code {X}} in its mana cost, whose mode selection
 * the cast's {@code xValue} carries instead (CR 601.2b); null announces none, which is X = 0.
 *
 * <p>{@code chosenGraveyardTargetCardIds} are the graveyard cards the caster chose, through the server's own graveyard
 * target choice, for a spell whose graveyard targets are chosen that way (CR 601.2c): a cast from exile, from the top
 * of a library or from a graveyard stops to ask for them and is made again with them announced here. Null means they
 * aren't chosen yet. A request never fills it in.
 */
public record CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                              List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                              boolean payLifeForAdditionalCost, boolean kicked,
                              List<String> repeatedAdditionalCosts, CostObjects kickerObjects,
                              CostObjects repeatedCostObjects, Integer modalXValue,
                              List<UUID> chosenGraveyardTargetCardIds) {

    /** No objects named: an "[A] or [B]" cost pays its mana alternative, else its life one. */
    public static final CastCostChoices NONE = new CastCostChoices(null, List.of(), List.of(), null, false);

    /**
     * The objects one optional cost names: the permanents it sacrifices, taps or returns (a forage's Food), the hand
     * cards it discards and the graveyard cards it exiles. A graveyard index on a cast from a graveyard counts that
     * graveyard without the card being cast, which has left it by the time the cost is paid (CR 601.2a).
     */
    public record CostObjects(List<UUID> permanentIds, List<Integer> handCardIndices,
                              List<Integer> graveyardCardIndices) {

        /** Names no object. */
        public static final CostObjects NONE = new CostObjects(List.of(), List.of(), List.of());

        public CostObjects {
            permanentIds = permanentIds == null ? List.of() : List.copyOf(permanentIds);
            handCardIndices = handCardIndices == null ? List.of() : List.copyOf(handCardIndices);
            graveyardCardIndices = graveyardCardIndices == null ? List.of() : List.copyOf(graveyardCardIndices);
        }

        /** The one permanent named, or null when none or several are. */
        public UUID permanentId() {
            return permanentIds.size() == 1 ? permanentIds.getFirst() : null;
        }

        /** The one hand card named, or null when none or several are. */
        public Integer handCardIndex() {
            return handCardIndices.size() == 1 ? handCardIndices.getFirst() : null;
        }

        /** Whether no object is named. */
        public boolean isEmpty() {
            return permanentIds.isEmpty() && handCardIndices.isEmpty() && graveyardCardIndices.isEmpty();
        }
    }

    public CastCostChoices {
        sacrificePermanentIds = sacrificePermanentIds == null ? List.of() : List.copyOf(sacrificePermanentIds);
        exileGraveyardCardIndices = exileGraveyardCardIndices == null ? List.of()
                : List.copyOf(exileGraveyardCardIndices);
        repeatedAdditionalCosts = repeatedAdditionalCosts == null ? List.of() : List.copyOf(repeatedAdditionalCosts);
        kickerObjects = kickerObjects == null ? CostObjects.NONE : kickerObjects;
        repeatedCostObjects = repeatedCostObjects == null ? CostObjects.NONE : repeatedCostObjects;
        chosenGraveyardTargetCardIds = chosenGraveyardTargetCardIds == null ? null
                : List.copyOf(chosenGraveyardTargetCardIds);
    }

    /** As the canonical constructor, with no graveyard targets chosen yet. */
    public CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                           List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                           boolean payLifeForAdditionalCost, boolean kicked, List<String> repeatedAdditionalCosts,
                           CostObjects kickerObjects, CostObjects repeatedCostObjects, Integer modalXValue) {
        this(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices, discardHandCardIndex,
                payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, kickerObjects, repeatedCostObjects,
                modalXValue, null);
    }

    /** As the canonical constructor, announcing no modal X. */
    public CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                           List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                           boolean payLifeForAdditionalCost, boolean kicked, List<String> repeatedAdditionalCosts,
                           CostObjects kickerObjects, CostObjects repeatedCostObjects) {
        this(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices, discardHandCardIndex,
                payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, kickerObjects, repeatedCostObjects, null);
    }

    /** As the canonical constructor, the kicker and the repeated payments naming no objects of their own. */
    public CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                           List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                           boolean payLifeForAdditionalCost, boolean kicked, List<String> repeatedAdditionalCosts) {
        this(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices, discardHandCardIndex,
                payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, CostObjects.NONE, CostObjects.NONE);
    }

    /** As the canonical constructor, paying no repeatable cost. */
    public CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                           List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                           boolean payLifeForAdditionalCost, boolean kicked) {
        this(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices, discardHandCardIndex,
                payLifeForAdditionalCost, kicked, List.of());
    }

    /** As the canonical constructor, not kicked and paying no repeatable cost. */
    public CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                           List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                           boolean payLifeForAdditionalCost) {
        this(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices, discardHandCardIndex,
                payLifeForAdditionalCost, false);
    }

    /** Only the hand card discarded for a "discard a card or [B]" cost; null names none. */
    public static CastCostChoices discarding(Integer discardHandCardIndex) {
        return new CastCostChoices(null, List.of(), List.of(), discardHandCardIndex, false);
    }

    /** Only the kicker announced, and the payments of a repeatable cost, naming no objects. */
    public static CastCostChoices paying(boolean kicked, List<String> repeatedAdditionalCosts) {
        return new CastCostChoices(null, List.of(), List.of(), null, false, kicked, repeatedAdditionalCosts);
    }

    /** These choices with the kicker announced, its costs naming {@code objects}. */
    public CastCostChoices withKicker(CostObjects objects) {
        return new CastCostChoices(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices,
                discardHandCardIndex, payLifeForAdditionalCost, true, repeatedAdditionalCosts, objects,
                repeatedCostObjects, modalXValue, chosenGraveyardTargetCardIds);
    }

    /** These choices with {@code payments} of a repeatable cost, naming {@code objects} to pay them. */
    public CastCostChoices withRepeatedPayments(List<String> payments, CostObjects objects) {
        return new CastCostChoices(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices,
                discardHandCardIndex, payLifeForAdditionalCost, kicked, payments, kickerObjects, objects, modalXValue,
                chosenGraveyardTargetCardIds);
    }

    /** These choices announcing {@code x} as the modal spell's X; null announces none. */
    public CastCostChoices withModalXValue(Integer x) {
        return new CastCostChoices(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices,
                discardHandCardIndex, payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, kickerObjects,
                repeatedCostObjects, x, chosenGraveyardTargetCardIds);
    }

    /** These choices announcing {@code cardIds} as the graveyard cards the spell targets (CR 601.2c). */
    public CastCostChoices withChosenGraveyardTargetCardIds(List<UUID> cardIds) {
        return new CastCostChoices(sacrificePermanentId, sacrificePermanentIds, exileGraveyardCardIndices,
                discardHandCardIndex, payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, kickerObjects,
                repeatedCostObjects, modalXValue, cardIds);
    }

    /**
     * The objects the kicker's costs name: {@code kickerObjects}, or, when it names none, the shared fields, as a cast
     * whose own costs name no objects may name them. A cast whose own costs read the shared fields reads
     * {@code kickerObjects} alone.
     */
    public CostObjects kickerCostObjects() {
        if (!kickerObjects.isEmpty()) {
            return kickerObjects;
        }
        List<UUID> permanents = sacrificePermanentId != null ? List.of(sacrificePermanentId) : sacrificePermanentIds;
        return new CostObjects(permanents, discardHandCardIndex == null ? List.of() : List.of(discardHandCardIndex),
                exileGraveyardCardIndices);
    }

    /**
     * Whether no field is filled in, the kicker isn't announced, no repeatable cost is paid and no modal X is
     * announced. Chosen graveyard targets aren't a cost and don't count.
     */
    public boolean isEmpty() {
        return sacrificePermanentId == null && sacrificePermanentIds.isEmpty() && exileGraveyardCardIndices.isEmpty()
                && discardHandCardIndex == null && !payLifeForAdditionalCost && !kicked
                && repeatedAdditionalCosts.isEmpty() && kickerObjects.isEmpty() && repeatedCostObjects.isEmpty()
                && modalXValue == null;
    }
}
