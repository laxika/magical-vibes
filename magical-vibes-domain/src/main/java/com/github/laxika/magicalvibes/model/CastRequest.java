package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One request to cast a spell: the card, and every choice the caster announces with the cast (CR 601.2b) and the
 * targets it chooses (CR 601.2c). The hand, graveyard, exile and library-top casts of {@code SpellCastingService} each
 * take one and read the components their zone uses; a cast stopped before it paid anything keeps it to be made again
 * ({@link GameData.SpellCastReplay}). Plain data, permanents and cards named by id or index, so a simulation copy casts
 * it on its own state. Build one with {@link #forCard(int)}, {@link #forCard(UUID)} or {@link #builder()}; every
 * component left out takes the default its {@link Builder} setter names.
 *
 * <p>Every list is an unmodifiable copy, and a {@code null} list is empty, save
 * {@code exileGraveyardCardIndices}: a cast from a graveyard tells a request that names none ({@code null}) from one
 * that names an empty list. {@code damageAssignments} is {@code null} when the request assigns nothing, which isn't
 * the same as an empty assignment.
 *
 * <p>The card: {@code cardIndex} is its index in the hand (or the cards it is cast from instead,
 * {@code GameData.castingSourceCards}) or, for a cast from a graveyard, in that graveyard; {@code cardId} names an
 * exiled card, or a graveyard card by id; {@code fromGraveyard} casts {@code cardIndex} of the graveyard through the
 * hand's route; {@code libraryOwnerId} names the library whose top card is cast, {@code null} the first one open.
 *
 * <p>How it is cast: {@code xValue}, the X it announces (0 by default), or a modal spell's mode selection or a modal
 * double-faced card's face, and
 * {@code modalXValue}, the X of a modal spell with {X} in its cost; {@code forceAlternateCost} casts it for an
 * alternative cost no other component names (evoke, prowl, warp); {@code adventure} as its Adventure (CR 716.3);
 * {@code overloaded} for its overload cost (CR 702.96a); {@code castFaceDown} face down (CR 708.4);
 * {@code flashforwardCast} for a cast from exile its flashforward cost permits.
 *
 * <p>How its costs are paid: {@code convokeCreatureIds} tap for convoke, {@code phyrexianLifeCount} Phyrexian symbols
 * are paid with life, {@code waterbendPaid} pays an optional waterbend cost ({@code null}: when
 * {@code additionalCostSacrificePermanentIds} names any permanent, {@link #paysWaterbend()}). The others name what an
 * additional or alternative cost sacrifices, taps, discards, exiles, beholds or reveals, which also announces the
 * alternative of an "[A] or [B]" cost paid; {@code costChoices} carries them for a cast from a graveyard, exile or the
 * top of a library ({@link CastCostChoices}).
 */
public record CastRequest(int cardIndex, UUID cardId, int xValue, Integer modalXValue, UUID targetId,
                          List<UUID> targetIds, Map<UUID, Integer> damageAssignments, boolean fromGraveyard,
                          boolean forceAlternateCost, boolean adventure, boolean overloaded, boolean castFaceDown,
                          boolean flashforwardCast, UUID libraryOwnerId, List<UUID> convokeCreatureIds,
                          Integer phyrexianLifeCount, Boolean waterbendPaid, UUID sacrificePermanentId,
                          List<UUID> alternateCostSacrificePermanentIds, List<Integer> exileGraveyardCardIndices,
                          boolean kicked, Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                          List<UUID> imposedSacrificePermanentIds, List<UUID> additionalCostSacrificePermanentIds,
                          List<String> repeatedAdditionalCosts, boolean buyback,
                          Integer alternativeCostDiscardHandCardIndex, UUID beholdPermanentId,
                          Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                          List<Integer> beholdHandCardIndices, CardSubtype beholdChosenSubtype,
                          CardSubtype chosenCreatureType, Boolean payLifeForAdditionalCost,
                          UUID chosenAdditionalCostObjectId, boolean giftPromised, List<UUID> casualtyCreatureIds,
                          List<UUID> conspireCreatureIds, List<Integer> spliceHandCardIndices,
                          List<UUID> spliceCostPermanentIds, CardType chosenGraveyardType,
                          List<UUID> tapPermanentIds, Integer retraceDiscardHandCardIndex,
                          List<UUID> counterCostPermanentIds, CastCostChoices costChoices) {

    public CastRequest {
        targetIds = copyOrEmpty(targetIds);
        damageAssignments = damageAssignments == null ? null
                : Collections.unmodifiableMap(new LinkedHashMap<>(damageAssignments));
        convokeCreatureIds = copyOrEmpty(convokeCreatureIds);
        alternateCostSacrificePermanentIds = copyOrEmpty(alternateCostSacrificePermanentIds);
        exileGraveyardCardIndices = exileGraveyardCardIndices == null ? null : copyOrEmpty(exileGraveyardCardIndices);
        discardHandCardIndices = copyOrEmpty(discardHandCardIndices);
        imposedSacrificePermanentIds = copyOrEmpty(imposedSacrificePermanentIds);
        additionalCostSacrificePermanentIds = copyOrEmpty(additionalCostSacrificePermanentIds);
        repeatedAdditionalCosts = copyOrEmpty(repeatedAdditionalCosts);
        beholdPermanentIds = copyOrEmpty(beholdPermanentIds);
        beholdHandCardIndices = copyOrEmpty(beholdHandCardIndices);
        casualtyCreatureIds = copyOrEmpty(casualtyCreatureIds);
        conspireCreatureIds = copyOrEmpty(conspireCreatureIds);
        spliceHandCardIndices = copyOrEmpty(spliceHandCardIndices);
        spliceCostPermanentIds = copyOrEmpty(spliceCostPermanentIds);
        tapPermanentIds = copyOrEmpty(tapPermanentIds);
        counterCostPermanentIds = copyOrEmpty(counterCostPermanentIds);
        costChoices = costChoices == null ? CastCostChoices.NONE : costChoices;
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

    /**
     * Whether the cast pays its optional waterbend cost: as {@code waterbendPaid} says, or, when it says nothing,
     * when {@code additionalCostSacrificePermanentIds} names a permanent to tap for it.
     */
    public boolean paysWaterbend() {
        return waterbendPaid != null ? waterbendPaid : !additionalCostSacrificePermanentIds.isEmpty();
    }

    private static <T> List<T> copyOrEmpty(List<T> list) {
        return list == null || list.isEmpty() ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }

    /**
     * Builds a {@link CastRequest}. Each component starts at its default: {@code cardIndex} -1, {@code xValue} 0, a
     * boolean {@code false}, a list empty, {@code costChoices} {@link CastCostChoices#NONE} and everything else
     * {@code null}.
     */
    public static final class Builder {
        private int cardIndex = -1;
        private UUID cardId;
        private int xValue;
        private Integer modalXValue;
        private UUID targetId;
        private List<UUID> targetIds = List.of();
        private Map<UUID, Integer> damageAssignments;
        private boolean fromGraveyard;
        private boolean forceAlternateCost;
        private boolean adventure;
        private boolean overloaded;
        private boolean castFaceDown;
        private boolean flashforwardCast;
        private UUID libraryOwnerId;
        private List<UUID> convokeCreatureIds = List.of();
        private Integer phyrexianLifeCount;
        private Boolean waterbendPaid;
        private UUID sacrificePermanentId;
        private List<UUID> alternateCostSacrificePermanentIds = List.of();
        private List<Integer> exileGraveyardCardIndices;
        private boolean kicked;
        private Integer discardHandCardIndex;
        private List<Integer> discardHandCardIndices = List.of();
        private List<UUID> imposedSacrificePermanentIds = List.of();
        private List<UUID> additionalCostSacrificePermanentIds = List.of();
        private List<String> repeatedAdditionalCosts = List.of();
        private boolean buyback;
        private Integer alternativeCostDiscardHandCardIndex;
        private UUID beholdPermanentId;
        private Integer beholdHandCardIndex;
        private List<UUID> beholdPermanentIds = List.of();
        private List<Integer> beholdHandCardIndices = List.of();
        private CardSubtype beholdChosenSubtype;
        private CardSubtype chosenCreatureType;
        private Boolean payLifeForAdditionalCost;
        private UUID chosenAdditionalCostObjectId;
        private boolean giftPromised;
        private List<UUID> casualtyCreatureIds = List.of();
        private List<UUID> conspireCreatureIds = List.of();
        private List<Integer> spliceHandCardIndices = List.of();
        private List<UUID> spliceCostPermanentIds = List.of();
        private CardType chosenGraveyardType;
        private List<UUID> tapPermanentIds = List.of();
        private Integer retraceDiscardHandCardIndex;
        private List<UUID> counterCostPermanentIds = List.of();
        private CastCostChoices costChoices = CastCostChoices.NONE;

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
            fromGraveyard = request.fromGraveyard;
            forceAlternateCost = request.forceAlternateCost;
            adventure = request.adventure;
            overloaded = request.overloaded;
            castFaceDown = request.castFaceDown;
            flashforwardCast = request.flashforwardCast;
            libraryOwnerId = request.libraryOwnerId;
            convokeCreatureIds = request.convokeCreatureIds;
            phyrexianLifeCount = request.phyrexianLifeCount;
            waterbendPaid = request.waterbendPaid;
            sacrificePermanentId = request.sacrificePermanentId;
            alternateCostSacrificePermanentIds = request.alternateCostSacrificePermanentIds;
            exileGraveyardCardIndices = request.exileGraveyardCardIndices;
            kicked = request.kicked;
            discardHandCardIndex = request.discardHandCardIndex;
            discardHandCardIndices = request.discardHandCardIndices;
            imposedSacrificePermanentIds = request.imposedSacrificePermanentIds;
            additionalCostSacrificePermanentIds = request.additionalCostSacrificePermanentIds;
            repeatedAdditionalCosts = request.repeatedAdditionalCosts;
            buyback = request.buyback;
            alternativeCostDiscardHandCardIndex = request.alternativeCostDiscardHandCardIndex;
            beholdPermanentId = request.beholdPermanentId;
            beholdHandCardIndex = request.beholdHandCardIndex;
            beholdPermanentIds = request.beholdPermanentIds;
            beholdHandCardIndices = request.beholdHandCardIndices;
            beholdChosenSubtype = request.beholdChosenSubtype;
            chosenCreatureType = request.chosenCreatureType;
            payLifeForAdditionalCost = request.payLifeForAdditionalCost;
            chosenAdditionalCostObjectId = request.chosenAdditionalCostObjectId;
            giftPromised = request.giftPromised;
            casualtyCreatureIds = request.casualtyCreatureIds;
            conspireCreatureIds = request.conspireCreatureIds;
            spliceHandCardIndices = request.spliceHandCardIndices;
            spliceCostPermanentIds = request.spliceCostPermanentIds;
            chosenGraveyardType = request.chosenGraveyardType;
            tapPermanentIds = request.tapPermanentIds;
            retraceDiscardHandCardIndex = request.retraceDiscardHandCardIndex;
            counterCostPermanentIds = request.counterCostPermanentIds;
            costChoices = request.costChoices;
        }

        public Builder cardIndex(int cardIndex) {
            this.cardIndex = cardIndex;
            return this;
        }

        public Builder cardId(UUID cardId) {
            this.cardId = cardId;
            return this;
        }

        /** The X the cast announces; {@code null}, as a wire request that names none sends, is 0. */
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

        public Builder fromGraveyard(boolean fromGraveyard) {
            this.fromGraveyard = fromGraveyard;
            return this;
        }

        public Builder forceAlternateCost(boolean forceAlternateCost) {
            this.forceAlternateCost = forceAlternateCost;
            return this;
        }

        public Builder adventure(boolean adventure) {
            this.adventure = adventure;
            return this;
        }

        public Builder overloaded(boolean overloaded) {
            this.overloaded = overloaded;
            return this;
        }

        public Builder castFaceDown(boolean castFaceDown) {
            this.castFaceDown = castFaceDown;
            return this;
        }

        public Builder flashforwardCast(boolean flashforwardCast) {
            this.flashforwardCast = flashforwardCast;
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

        public Builder sacrificePermanentId(UUID sacrificePermanentId) {
            this.sacrificePermanentId = sacrificePermanentId;
            return this;
        }

        public Builder alternateCostSacrificePermanentIds(List<UUID> alternateCostSacrificePermanentIds) {
            this.alternateCostSacrificePermanentIds = alternateCostSacrificePermanentIds;
            return this;
        }

        public Builder exileGraveyardCardIndices(List<Integer> exileGraveyardCardIndices) {
            this.exileGraveyardCardIndices = exileGraveyardCardIndices;
            return this;
        }

        public Builder kicked(boolean kicked) {
            this.kicked = kicked;
            return this;
        }

        public Builder discardHandCardIndex(Integer discardHandCardIndex) {
            this.discardHandCardIndex = discardHandCardIndex;
            return this;
        }

        public Builder discardHandCardIndices(List<Integer> discardHandCardIndices) {
            this.discardHandCardIndices = discardHandCardIndices;
            return this;
        }

        public Builder imposedSacrificePermanentIds(List<UUID> imposedSacrificePermanentIds) {
            this.imposedSacrificePermanentIds = imposedSacrificePermanentIds;
            return this;
        }

        public Builder additionalCostSacrificePermanentIds(List<UUID> additionalCostSacrificePermanentIds) {
            this.additionalCostSacrificePermanentIds = additionalCostSacrificePermanentIds;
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

        public Builder alternativeCostDiscardHandCardIndex(Integer alternativeCostDiscardHandCardIndex) {
            this.alternativeCostDiscardHandCardIndex = alternativeCostDiscardHandCardIndex;
            return this;
        }

        public Builder beholdPermanentId(UUID beholdPermanentId) {
            this.beholdPermanentId = beholdPermanentId;
            return this;
        }

        public Builder beholdHandCardIndex(Integer beholdHandCardIndex) {
            this.beholdHandCardIndex = beholdHandCardIndex;
            return this;
        }

        public Builder beholdPermanentIds(List<UUID> beholdPermanentIds) {
            this.beholdPermanentIds = beholdPermanentIds;
            return this;
        }

        public Builder beholdHandCardIndices(List<Integer> beholdHandCardIndices) {
            this.beholdHandCardIndices = beholdHandCardIndices;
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

        public Builder payLifeForAdditionalCost(Boolean payLifeForAdditionalCost) {
            this.payLifeForAdditionalCost = payLifeForAdditionalCost;
            return this;
        }

        public Builder chosenAdditionalCostObjectId(UUID chosenAdditionalCostObjectId) {
            this.chosenAdditionalCostObjectId = chosenAdditionalCostObjectId;
            return this;
        }

        public Builder giftPromised(boolean giftPromised) {
            this.giftPromised = giftPromised;
            return this;
        }

        public Builder casualtyCreatureIds(List<UUID> casualtyCreatureIds) {
            this.casualtyCreatureIds = casualtyCreatureIds;
            return this;
        }

        public Builder conspireCreatureIds(List<UUID> conspireCreatureIds) {
            this.conspireCreatureIds = conspireCreatureIds;
            return this;
        }

        public Builder spliceHandCardIndices(List<Integer> spliceHandCardIndices) {
            this.spliceHandCardIndices = spliceHandCardIndices;
            return this;
        }

        public Builder spliceCostPermanentIds(List<UUID> spliceCostPermanentIds) {
            this.spliceCostPermanentIds = spliceCostPermanentIds;
            return this;
        }

        public Builder chosenGraveyardType(CardType chosenGraveyardType) {
            this.chosenGraveyardType = chosenGraveyardType;
            return this;
        }

        public Builder tapPermanentIds(List<UUID> tapPermanentIds) {
            this.tapPermanentIds = tapPermanentIds;
            return this;
        }

        public Builder retraceDiscardHandCardIndex(Integer retraceDiscardHandCardIndex) {
            this.retraceDiscardHandCardIndex = retraceDiscardHandCardIndex;
            return this;
        }

        public Builder counterCostPermanentIds(List<UUID> counterCostPermanentIds) {
            this.counterCostPermanentIds = counterCostPermanentIds;
            return this;
        }

        public Builder costChoices(CastCostChoices costChoices) {
            this.costChoices = costChoices;
            return this;
        }

        public CastRequest build() {
            return new CastRequest(cardIndex, cardId, xValue, modalXValue, targetId, targetIds, damageAssignments,
                    fromGraveyard, forceAlternateCost, adventure, overloaded, castFaceDown, flashforwardCast,
                    libraryOwnerId, convokeCreatureIds, phyrexianLifeCount, waterbendPaid, sacrificePermanentId,
                    alternateCostSacrificePermanentIds, exileGraveyardCardIndices, kicked, discardHandCardIndex,
                    discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds,
                    repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId,
                    beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, beholdChosenSubtype,
                    chosenCreatureType, payLifeForAdditionalCost, chosenAdditionalCostObjectId, giftPromised,
                    casualtyCreatureIds, conspireCreatureIds, spliceHandCardIndices, spliceCostPermanentIds,
                    chosenGraveyardType, tapPermanentIds, retraceDiscardHandCardIndex, counterCostPermanentIds,
                    costChoices);
        }
    }
}
