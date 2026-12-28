package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One request to cast a spell: the card, and every choice the caster announces with the cast (CR 601.2b) and the
 * targets it chooses (CR 601.2c). The hand, graveyard, exile and library-top casts of {@code SpellCastingService} each
 * take one and read the components their zone uses; a cast stopped before it paid anything keeps it to be made again
 * ({@link GameData.SpellCastReplay}). Plain data, permanents and cards named by id or index, so a simulation copy casts
 * it on its own state. Build one with {@link #forCard(int)}, {@link #forCard(UUID)} or {@link #builder()}; every
 * component left out takes the default its {@link Builder} setter names.
 *
 * <p>Every list is an unmodifiable copy, and a {@code null} list is empty. {@code damageAssignments} is {@code null}
 * when the request assigns nothing, which isn't the same as an empty assignment. A cost payment naming no object is
 * kept, as it announces its cost ({@link CostPayment}).
 *
 * <p>The card: {@code cardIndex} is its index in the hand (or the cards it is cast from instead,
 * {@code GameData.castingSourceCards}) or, for a cast from a graveyard, in that graveyard; {@code cardId} names an
 * exiled card, or a graveyard card by id; {@code libraryOwnerId} names the library whose top card is cast,
 * {@code null} the first one open.
 *
 * <p>How it is cast: {@code xValue}, the X it announces (0 by default), or a modal spell's mode selection or a modal
 * double-faced card's face, and
 * {@code modalXValue}, the X of a modal spell with {X} in its cost; {@code forceAlternateCost} casts it for its only
 * alternative cost when the cast names none (evoke, prowl, warp), whose {@link CostKey.Group#ALTERNATIVE} parts its
 * payments then name; {@code adventure} as its Adventure (CR 716.3);
 * {@code prototyped} with its prototype characteristics (CR 719.3);
 * {@code overloaded} for its overload cost (CR 702.96a); {@code castFaceDown} face down (CR 708.4);
 * {@code namedWay} marks a cast from hand
 * that names its own way of casting (evoke, prowl, overload, conspire, splice), made as named: a forced alternative cost
 * then pays the card's own alternative cost rather than casting an Adventure or an Omen, and
 * targets are the ones the request names, with no opponent asked to choose them.
 *
 * <p>How its costs are paid: {@code convokeCreatureIds} tap for convoke, {@code phyrexianLifeCount} Phyrexian symbols
 * are paid with life, {@code waterbendPaid} pays an optional waterbend cost ({@code null}: when the request names a
 * permanent for the spell's waterbend part). {@code costPayments} name what each additional or alternative cost
 * sacrifices, taps, discards, exiles, beholds or reveals, one entry per cost ({@link CostKey}, {@link #payment}),
 * checked against the cast's costs before anything is paid, on every cast route; a payment
 * keyed to a side of an "[A] or [B]" additional cost announces that side ({@link CostKey#alternative()}), one naming no
 * object ({@link Builder#announce}) the side that takes none, such as paying life or mana (CR 601.2b). An "[A] or [B]"
 * cost no payment announces a side of pays its mana side, else its life side; a life-or-mana cost
 * ("pay 5 life or pay {2}", or the one a permanent adds) no payment announces a side of pays its mana.
 * {@code chosenCounterTypes} are the kinds of counter a counter-removal cost removes, one
 * per permanent the permission's counter-removal cost names (its {@link CostKey.Group#PERMISSION} part) in order, as far as they are chosen: a cast stopped to ask for the
 * next kind is made again with it added (CR 601.2h). {@code chosenTargetGroups} are the target groups, by index, the
 * first of {@code targetIds} were chosen for, as far as the caster was asked: a graveyard card that fits several "up to
 * one" groups (All Suns' Dawn's red and green card) is a target of the one its caster names (CR 601.2c). {@code assist} is the player who helps pay an assist cost and what
 * they pay, {@code null} until the caster is asked (CR 702.132a). {@code targetChoosingOpponentId} is the opponent its
 * caster had choose the spell's target among their own permanents ("target creature of an opponent's choice they
 * control"), {@code null} until they chose it and for any other spell.
 * {@code graveyardTargets} are the cards chosen for each of its target groups in graveyards ({@link GraveyardTargets}), in
 * their order, {@code null} until its caster is asked for them (CR 601.2c).
 * {@code asNamedCard} is whether a creature card in its caster's hand is cast as though it were the card a static effect
 * names (The Colossal Dreadmaw), or with its own characteristics when {@code false}; {@code null} when the request
 * doesn't say, as when no effect offers it: a cast announced in full is then made as the named card, unless only its own
 * characteristics can be paid for with the mana in its caster's pool.
 *
 * <p>{@code openSteps} are the choices the request leaves for the engine to ask its caster ({@link CastStep}): none by
 * default, a request announcing everything itself. A cast an effect makes while it resolves opens the steps its caster
 * still has to announce, and each answer closes one as the cast is made again with it.
 */
public record CastRequest(int cardIndex, UUID cardId, int xValue, Integer modalXValue, UUID targetId,
                          List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
                          boolean forceAlternateCost, boolean adventure, boolean prototyped, boolean overloaded,
                          boolean castFaceDown,
                          boolean namedWay, UUID libraryOwnerId, List<UUID> convokeCreatureIds,
                          Integer phyrexianLifeCount, Boolean waterbendPaid, boolean kicked,
                          List<String> repeatedAdditionalCosts, boolean buyback, CardSubtype beholdChosenSubtype,
                          CardSubtype chosenCreatureType, UUID chosenAdditionalCostObjectId, boolean giftPromised, CardType chosenGraveyardType,
                          List<CostPayment> costPayments,
                          List<CounterType> chosenCounterTypes, List<Integer> chosenTargetGroups, CastAssist assist,
                          UUID targetChoosingOpponentId, Set<CastStep> openSteps,
                                List<ChoiceContext.PlannedCounters> costCounters, Boolean asNamedCard,
                          List<List<UUID>> graveyardTargets) {

    public CastRequest {
        costCounters = costCounters == null ? null : List.copyOf(costCounters);
        graveyardTargets = graveyardTargets == null ? null : graveyardTargets.stream().map(List::copyOf).toList();
        targetIds = copyOrEmpty(targetIds);
        damageAssignments = damageAssignments == null ? null
                : Collections.unmodifiableMap(new LinkedHashMap<>(damageAssignments));
        convokeCreatureIds = copyOrEmpty(convokeCreatureIds);
        repeatedAdditionalCosts = copyOrEmpty(repeatedAdditionalCosts);
        costPayments = CostPayment.normalize(costPayments);
        chosenCounterTypes = copyOrEmpty(chosenCounterTypes);
        chosenTargetGroups = copyOrEmpty(chosenTargetGroups);
        openSteps = openSteps == null || openSteps.isEmpty() ? Set.of()
                : Collections.unmodifiableSet(EnumSet.copyOf(openSteps));
    }

    /** Whether the request leaves {@code step} for the engine to ask its caster. */
    public boolean isOpen(CastStep step) {
        return openSteps.contains(step);
    }

    /** This request with {@code step} answered: its caster is no longer asked it. */
    public CastRequest answering(CastStep step) {
        if (!openSteps.contains(step)) {
            return this;
        }
        EnumSet<CastStep> open = EnumSet.copyOf(openSteps);
        open.remove(step);
        return toBuilder().openSteps(open).build();
    }

    /** A request to cast the card at {@code cardIndex} of the hand, or of the graveyard for a cast from there. */
    public static Builder forCard(int cardIndex) {
        return new Builder().cardIndex(cardIndex);
    }

    /** A request to cast the card {@code cardId}: an exiled card, or a graveyard card named by id. */
    public static Builder forCard(UUID cardId) {
        return new Builder().cardId(cardId);
    }

    /** A request naming no card, as a cast of the top card of a library does. */
    public static Builder builder() {
        return new Builder();
    }

    /** A builder holding every component of this request. */
    public Builder toBuilder() {
        return new Builder(this);
    }

    /** The objects the request names to pay {@code key}: its entry, or one naming nothing when it has none. */
    public CostPayment payment(CostKey key) {
        return CostPayment.findOrEmpty(costPayments, key);
    }

    /** Whether the request has an entry for {@code key}, even one naming no object. */
    public boolean names(CostKey key) {
        return CostPayment.find(costPayments, key) != null;
    }

    private static <T> List<T> copyOrEmpty(List<T> list) {
        return list == null || list.isEmpty() ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }

    /**
     * Builds a {@link CastRequest}. Each component starts at its default: {@code cardIndex} -1, {@code xValue} 0, a
     * boolean {@code false}, a list empty and everything else {@code null}.
     */
    public static final class Builder {
        private int cardIndex = -1;
        private UUID cardId;
        private int xValue;
        private Integer modalXValue;
        private UUID targetId;
        private List<UUID> targetIds = List.of();
        private Map<UUID, Integer> damageAssignments;
        private boolean forceAlternateCost;
        private boolean adventure;
        private boolean prototyped;
        private boolean overloaded;
        private boolean castFaceDown;
        private boolean namedWay;
        private UUID libraryOwnerId;
        private List<UUID> convokeCreatureIds = List.of();
        private Integer phyrexianLifeCount;
        private Boolean waterbendPaid;
        private boolean kicked;
        private List<String> repeatedAdditionalCosts = List.of();
        private boolean buyback;
        private CardSubtype beholdChosenSubtype;
        private CardSubtype chosenCreatureType;
        private UUID chosenAdditionalCostObjectId;
        private boolean giftPromised;
        private CardType chosenGraveyardType;
        private List<CostPayment> costPayments = List.of();
        private List<CounterType> chosenCounterTypes = List.of();
        private List<Integer> chosenTargetGroups = List.of();
        private CastAssist assist;
        private UUID targetChoosingOpponentId;
        private Set<CastStep> openSteps = Set.of();
        private List<ChoiceContext.PlannedCounters> costCounters;
        private Boolean asNamedCard;
        private List<List<UUID>> graveyardTargets;

        private Builder() {
        }

        private Builder(CastRequest request) {
            cardIndex = request.cardIndex;
            cardId = request.cardId;
            xValue = request.xValue;
            modalXValue = request.modalXValue;
            targetId = request.targetId;
            targetIds = request.targetIds;
            damageAssignments = request.damageAssignments;
            forceAlternateCost = request.forceAlternateCost;
            adventure = request.adventure;
            prototyped = request.prototyped;
            overloaded = request.overloaded;
            castFaceDown = request.castFaceDown;
            namedWay = request.namedWay;
            libraryOwnerId = request.libraryOwnerId;
            convokeCreatureIds = request.convokeCreatureIds;
            phyrexianLifeCount = request.phyrexianLifeCount;
            waterbendPaid = request.waterbendPaid;
            kicked = request.kicked;
            repeatedAdditionalCosts = request.repeatedAdditionalCosts;
            buyback = request.buyback;
            beholdChosenSubtype = request.beholdChosenSubtype;
            chosenCreatureType = request.chosenCreatureType;
            chosenAdditionalCostObjectId = request.chosenAdditionalCostObjectId;
            giftPromised = request.giftPromised;
            chosenGraveyardType = request.chosenGraveyardType;
            costPayments = request.costPayments;
            chosenCounterTypes = request.chosenCounterTypes;
            chosenTargetGroups = request.chosenTargetGroups;
            assist = request.assist;
            targetChoosingOpponentId = request.targetChoosingOpponentId;
            openSteps = request.openSteps;
            costCounters = request.costCounters;
            asNamedCard = request.asNamedCard;
            graveyardTargets = request.graveyardTargets;
        }

        public Builder cardIndex(int cardIndex) {
            this.cardIndex = cardIndex;
            return this;
        }

        public Builder cardId(UUID cardId) {
            this.cardId = cardId;
            return this;
        }

        /** The X the cast announces; {@code null} is 0. */
        public Builder xValue(Integer xValue) {
            this.xValue = xValue != null ? xValue : 0;
            return this;
        }

        public Builder modalXValue(Integer modalXValue) {
            this.modalXValue = modalXValue;
            return this;
        }

        public Builder targetId(UUID targetId) {
            this.targetId = targetId;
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

        public Builder forceAlternateCost(boolean forceAlternateCost) {
            this.forceAlternateCost = forceAlternateCost;
            return this;
        }

        /** The opponent who chose the spell's target, one they control. */
        public Builder targetChoosingOpponentId(UUID targetChoosingOpponentId) {
            this.targetChoosingOpponentId = targetChoosingOpponentId;
            return this;
        }

        /** Who helps pay the spell's assist cost and what they pay (CR 702.132a). */
        public Builder assist(CastAssist assist) {
            this.assist = assist;
            return this;
        }

        public Builder adventure(boolean adventure) {
            this.adventure = adventure;
            return this;
        }

        /** Casts the card prototyped (CR 719.3). */
        public Builder prototyped(boolean prototyped) {
            this.prototyped = prototyped;
            return this;
        }

        /** Casts the spell for its overload cost, a way of casting the cast session doesn't offer yet. */
        public Builder overloaded(boolean overloaded) {
            this.overloaded = overloaded;
            return this;
        }

        public Builder castFaceDown(boolean castFaceDown) {
            this.castFaceDown = castFaceDown;
            return this;
        }

        /**
         * Marks the cast as one naming its own way of casting from hand (evoke, prowl, overload, conspire, splice),
         * made only that way; see {@link CastRequest}. The cast session doesn't ask for conspire or splice yet.
         */
        public Builder namedWay(boolean namedWay) {
            this.namedWay = namedWay;
            return this;
        }

        public Builder libraryOwnerId(UUID libraryOwnerId) {
            this.libraryOwnerId = libraryOwnerId;
            return this;
        }

        public Builder convokeCreatureIds(List<UUID> convokeCreatureIds) {
            this.convokeCreatureIds = convokeCreatureIds;
            return this;
        }

        public Builder phyrexianLifeCount(Integer phyrexianLifeCount) {
            this.phyrexianLifeCount = phyrexianLifeCount;
            return this;
        }

        public Builder waterbendPaid(Boolean waterbendPaid) {
            this.waterbendPaid = waterbendPaid;
            return this;
        }

        public Builder kicked(boolean kicked) {
            this.kicked = kicked;
            return this;
        }

        public Builder repeatedAdditionalCosts(List<String> repeatedAdditionalCosts) {
            this.repeatedAdditionalCosts = repeatedAdditionalCosts;
            return this;
        }

        public Builder buyback(boolean buyback) {
            this.buyback = buyback;
            return this;
        }

        public Builder beholdChosenSubtype(CardSubtype beholdChosenSubtype) {
            this.beholdChosenSubtype = beholdChosenSubtype;
            return this;
        }

        public Builder chosenCreatureType(CardSubtype chosenCreatureType) {
            this.chosenCreatureType = chosenCreatureType;
            return this;
        }

        public Builder chosenAdditionalCostObjectId(UUID chosenAdditionalCostObjectId) {
            this.chosenAdditionalCostObjectId = chosenAdditionalCostObjectId;
            return this;
        }

        /** Whether the cast promises its gift, a choice the cast session doesn't ask yet. */
        public Builder giftPromised(boolean giftPromised) {
            this.giftPromised = giftPromised;
            return this;
        }

        /** The card type the cast names for its graveyard targets, a choice the cast session doesn't ask yet. */
        public Builder chosenGraveyardType(CardType chosenGraveyardType) {
            this.chosenGraveyardType = chosenGraveyardType;
            return this;
        }

        /**
         * Names {@code payment}'s objects to pay its cost, with those named for it so far; a {@code null} payment, as
         * the {@link CostPayment} factories give for a {@code null} object, or one naming no object names nothing.
         * {@link #announce} names a cost without objects.
         */
        public Builder pay(CostPayment payment) {
            if (payment != null && !payment.isEmpty()) {
                this.costPayments = CostPayment.adding(costPayments, payment);
            }
            return this;
        }

        /**
         * Announces the cost {@code key} names with a payment naming no object, unless a payment names it already: the
         * side of an "[A] or [B]" cost the cast pays (CR 601.2b), such as its life side.
         */
        public Builder announce(CostKey key) {
            if (CostPayment.find(costPayments, key) == null) {
                this.costPayments = CostPayment.with(costPayments, CostPayment.none(key));
            }
            return this;
        }

        /** Names {@code costPayments} in place of every payment named so far. */
        public Builder costPayments(List<CostPayment> costPayments) {
            this.costPayments = costPayments == null ? List.of() : costPayments;
            return this;
        }

        public Builder chosenTargetGroups(List<Integer> chosenTargetGroups) {
            this.chosenTargetGroups = chosenTargetGroups;
            return this;
        }

        public Builder chosenCounterTypes(List<CounterType> chosenCounterTypes) {
            this.chosenCounterTypes = chosenCounterTypes;
            return this;
        }

        /** The choices left for the engine to ask the caster ({@link CastStep}); none by default. */
        public Builder openSteps(Set<CastStep> openSteps) {
            this.openSteps = openSteps;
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

        /**
         * Whether the card is cast as though it were the card a static effect names (The Colossal Dreadmaw);
         * {@code null} when the request doesn't say.
         */
        public Builder asNamedCard(Boolean asNamedCard) {
            this.asNamedCard = asNamedCard;
            return this;
        }

        public Builder graveyardTargets(List<List<UUID>> graveyardTargets) {
            this.graveyardTargets = graveyardTargets;
            return this;
        }

        public CastRequest build() {
            return new CastRequest(cardIndex, cardId, xValue, modalXValue, targetId, targetIds, damageAssignments,
                    forceAlternateCost, adventure, prototyped, overloaded, castFaceDown, namedWay,
                    libraryOwnerId, convokeCreatureIds, phyrexianLifeCount, waterbendPaid, kicked,
                    repeatedAdditionalCosts, buyback, beholdChosenSubtype, chosenCreatureType,
                    chosenAdditionalCostObjectId, giftPromised, chosenGraveyardType,
                    costPayments, chosenCounterTypes, chosenTargetGroups, assist,
                    targetChoosingOpponentId, openSteps, costCounters, asNamedCard,
                    graveyardTargets);
        }
    }
}
