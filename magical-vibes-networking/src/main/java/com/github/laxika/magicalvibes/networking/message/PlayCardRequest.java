package com.github.laxika.magicalvibes.networking.message;

import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A request to play a card. {@code alternativeCostId} names which of a hand card's alternative costs the cast pays
 * ({@code AlternativeCostView.id}, CR 601.2b), or is {@code null} when it names none. {@code castPermissionId} names
 * which permission a graveyard cast uses ({@code CastPermissionView.id}, CR 601.2b, 118.9a), or is {@code null} when
 * it names none. {@code modalXValue} is the X announced for a modal spell with {@code {X}} in its cost, whose mode
 * selection {@code xValue} carries instead (CR 601.2b), or is {@code null} when the request announces none; a "choose X"
 * modal (Doomsday Confluence) must announce it, and its X equals the number of modes chosen.
 *
 * <p>{@code costPayments} name the objects each cost of the cast uses, one entry per cost ({@link CostKey},
 * {@link #payment}): each pays the one cost the card view lists under its key, on every route. The
 * objects the spell's own additional costs take are named under their {@code ADDITIONAL} keys, an "[A] or [B]" cost's
 * under the key of the side paid, which announces that side (CR 601.2b); a payment keyed to a side naming no object
 * announces a side that takes none, such as paying life or mana ({@link CostPayment}). The objects a kicker, a buyback or a repeatable cost's payments take (squad) are named under
 * their {@code KICKER}, {@code BUYBACK} and {@code REPEATED} keys, and those the alternative cost the cast pays takes
 * under its {@code ALTERNATIVE} keys, on every route, apart from the spell's own costs (CR 601.2b). A sacrifice tax a
 * permanent imposes is paid under its {@code IMPOSED} key, a granted casualty or a conspire under the key of its
 * instance ({@code CASUALTY}, {@code CONSPIRE}), and the cards spliced onto the spell and the permanents their splice
 * costs take under their {@code SPLICE} keys. A warp cast names
 * its warp cost as its {@code alternativeCostId}, as any other alternative cost. A graveyard index on a cast from a graveyard
 * counts that graveyard without the card being cast.
 *
 * <p>{@code grantedAdventure} on an {@code adventure} cast from the player's own hand casts the Adventure a static
 * effect grants the card (Starting Town NPC) rather than its printed one, the one the caster chooses (CR 716.3).
 *
 * <p>{@code prototyped} casts a card with prototype prototyped when set, or with its normal characteristics when
 * {@code false}, from any zone (CR 719.3); left out, a cast made step by step asks its caster.
 *
 * <p>{@code plot} plots the card at {@code cardIndex} of the player's own hand rather than casting it: a special action
 * (CR 116.2k), so the request names no cost payment, target or other cast choice.
 */
public record PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              Integer phyrexianLifeCount, UUID fromExileCardId, Boolean flashback, Boolean kicked,
                              Boolean fromLibraryTop, String chosenGraveyardType,
                              List<String> repeatedAdditionalCosts, Boolean buyback, String beholdCreatureType,
                              Boolean morph, String chosenCreatureType, Boolean foretell, Boolean waterbendPaid,
                              Boolean adventure, Boolean alternateCost,
                              Boolean giftPromised, UUID chosenAdditionalCostObjectId, UUID commandCardId,
                              UUID handOwnerId, UUID libraryOwnerId, String alternativeCostId,
                              String castPermissionId, Integer modalXValue, Boolean grantedAdventure,
                              Boolean plot, Boolean prototyped, List<CostPayment> costPayments) {

    public PlayCardRequest {
        costPayments = CostPayment.normalize(costPayments);
    }

    /** A request to play the card at {@code cardIndex}. */
    public static Builder forCard(int cardIndex) {
        return new Builder().cardIndex(cardIndex);
    }

    /** A request whose card index is 0, as one naming its card another way (exile, library top, command zone) sends. */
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

    /** This request naming {@code payment} in place of any payment of the same cost; unchanged when it is null. */
    public PlayCardRequest withPayment(CostPayment payment) {
        return toBuilder().costPayments(CostPayment.with(costPayments, payment)).build();
    }

    /** This request played from the command zone no longer, its card index reset. */
    public PlayCardRequest withoutCommandSource() {
        return toBuilder().cardIndex(0).commandCardId(null).build();
    }

    /** This request playing the command zone card {@code id}, its card index reset. */
    public PlayCardRequest withCommandSource(UUID id) {
        return toBuilder().cardIndex(0).commandCardId(id).build();
    }

    /** This request without the other player's hand it plays from, once that hand has been selected. */
    public PlayCardRequest withoutHandOwner() {
        return toBuilder().handOwnerId(null).build();
    }

    /** This request without the alternative cost it names, once that cost has been announced. */
    public PlayCardRequest withoutAlternativeCost() {
        return toBuilder().alternativeCostId(null).build();
    }

    /** This request without the graveyard cast permission it names, once that permission has been announced. */
    public PlayCardRequest withoutCastPermission() {
        return toBuilder().castPermissionId(null).build();
    }

    /** This request announcing {@code x} as the X of the modal spell it casts (CR 601.2b). */
    public PlayCardRequest withModalXValue(Integer x) {
        return toBuilder().modalXValue(x).build();
    }

    /** This request naming {@code id} as the alternative cost its hand cast pays (CR 601.2b, 118.9a). */
    public PlayCardRequest withAlternativeCostId(String id) {
        return toBuilder().alternativeCostId(id).build();
    }

    /** This request playing its card from {@code ownerId}'s hand (Sen Triplets). */
    public PlayCardRequest withHandOwner(UUID ownerId) {
        return toBuilder().handOwnerId(ownerId).build();
    }

    /** This request without naming the granted Adventure it casts, once that choice has been announced. */
    public PlayCardRequest withoutGrantedAdventure() {
        return toBuilder().grantedAdventure(null).build();
    }

    /**
     * Builds a {@link PlayCardRequest}. Each component starts as a wire request that leaves it out sends it:
     * {@code cardIndex} 0, no cost payment and everything else {@code null}.
     */
    public static final class Builder {
        private int cardIndex;
        private Integer xValue;
        private UUID targetId;
        private Map<UUID, Integer> damageAssignments;
        private List<UUID> targetIds;
        private List<UUID> convokeCreatureIds;
        private Boolean fromGraveyard;
        private Integer phyrexianLifeCount;
        private UUID fromExileCardId;
        private Boolean flashback;
        private Boolean kicked;
        private Boolean fromLibraryTop;
        private String chosenGraveyardType;
        private List<String> repeatedAdditionalCosts;
        private Boolean buyback;
        private String beholdCreatureType;
        private Boolean morph;
        private String chosenCreatureType;
        private Boolean foretell;
        private Boolean waterbendPaid;
        private Boolean adventure;
        private Boolean alternateCost;
        private Boolean giftPromised;
        private UUID chosenAdditionalCostObjectId;
        private UUID commandCardId;
        private UUID handOwnerId;
        private UUID libraryOwnerId;
        private String alternativeCostId;
        private String castPermissionId;
        private Integer modalXValue;
        private Boolean grantedAdventure;
        private Boolean prototyped;
        private Boolean plot;
        private List<CostPayment> costPayments = List.of();

        private Builder() {
        }

        private Builder(PlayCardRequest request) {
            cardIndex = request.cardIndex;
            xValue = request.xValue;
            targetId = request.targetId;
            damageAssignments = request.damageAssignments;
            targetIds = request.targetIds;
            convokeCreatureIds = request.convokeCreatureIds;
            fromGraveyard = request.fromGraveyard;
            phyrexianLifeCount = request.phyrexianLifeCount;
            fromExileCardId = request.fromExileCardId;
            flashback = request.flashback;
            kicked = request.kicked;
            fromLibraryTop = request.fromLibraryTop;
            chosenGraveyardType = request.chosenGraveyardType;
            repeatedAdditionalCosts = request.repeatedAdditionalCosts;
            buyback = request.buyback;
            beholdCreatureType = request.beholdCreatureType;
            morph = request.morph;
            chosenCreatureType = request.chosenCreatureType;
            foretell = request.foretell;
            waterbendPaid = request.waterbendPaid;
            adventure = request.adventure;
            alternateCost = request.alternateCost;
            giftPromised = request.giftPromised;
            chosenAdditionalCostObjectId = request.chosenAdditionalCostObjectId;
            commandCardId = request.commandCardId;
            handOwnerId = request.handOwnerId;
            libraryOwnerId = request.libraryOwnerId;
            alternativeCostId = request.alternativeCostId;
            castPermissionId = request.castPermissionId;
            modalXValue = request.modalXValue;
            grantedAdventure = request.grantedAdventure;
            prototyped = request.prototyped;
            plot = request.plot;
            costPayments = request.costPayments;
        }

        public Builder cardIndex(int cardIndex) {
            this.cardIndex = cardIndex;
            return this;
        }

        public Builder xValue(Integer xValue) {
            this.xValue = xValue;
            return this;
        }

        public Builder targetId(UUID targetId) {
            this.targetId = targetId;
            return this;
        }

        public Builder damageAssignments(Map<UUID, Integer> damageAssignments) {
            this.damageAssignments = damageAssignments;
            return this;
        }

        public Builder targetIds(List<UUID> targetIds) {
            this.targetIds = targetIds;
            return this;
        }

        public Builder convokeCreatureIds(List<UUID> convokeCreatureIds) {
            this.convokeCreatureIds = convokeCreatureIds;
            return this;
        }

        public Builder fromGraveyard(Boolean fromGraveyard) {
            this.fromGraveyard = fromGraveyard;
            return this;
        }

        public Builder phyrexianLifeCount(Integer phyrexianLifeCount) {
            this.phyrexianLifeCount = phyrexianLifeCount;
            return this;
        }

        public Builder fromExileCardId(UUID fromExileCardId) {
            this.fromExileCardId = fromExileCardId;
            return this;
        }

        public Builder flashback(Boolean flashback) {
            this.flashback = flashback;
            return this;
        }

        public Builder kicked(Boolean kicked) {
            this.kicked = kicked;
            return this;
        }

        public Builder fromLibraryTop(Boolean fromLibraryTop) {
            this.fromLibraryTop = fromLibraryTop;
            return this;
        }

        public Builder chosenGraveyardType(String chosenGraveyardType) {
            this.chosenGraveyardType = chosenGraveyardType;
            return this;
        }

        public Builder repeatedAdditionalCosts(List<String> repeatedAdditionalCosts) {
            this.repeatedAdditionalCosts = repeatedAdditionalCosts;
            return this;
        }

        public Builder buyback(Boolean buyback) {
            this.buyback = buyback;
            return this;
        }

        public Builder beholdCreatureType(String beholdCreatureType) {
            this.beholdCreatureType = beholdCreatureType;
            return this;
        }

        public Builder morph(Boolean morph) {
            this.morph = morph;
            return this;
        }

        public Builder chosenCreatureType(String chosenCreatureType) {
            this.chosenCreatureType = chosenCreatureType;
            return this;
        }

        public Builder foretell(Boolean foretell) {
            this.foretell = foretell;
            return this;
        }

        public Builder waterbendPaid(Boolean waterbendPaid) {
            this.waterbendPaid = waterbendPaid;
            return this;
        }

        public Builder adventure(Boolean adventure) {
            this.adventure = adventure;
            return this;
        }

        public Builder alternateCost(Boolean alternateCost) {
            this.alternateCost = alternateCost;
            return this;
        }

        public Builder giftPromised(Boolean giftPromised) {
            this.giftPromised = giftPromised;
            return this;
        }

        public Builder chosenAdditionalCostObjectId(UUID chosenAdditionalCostObjectId) {
            this.chosenAdditionalCostObjectId = chosenAdditionalCostObjectId;
            return this;
        }

        public Builder commandCardId(UUID commandCardId) {
            this.commandCardId = commandCardId;
            return this;
        }

        public Builder handOwnerId(UUID handOwnerId) {
            this.handOwnerId = handOwnerId;
            return this;
        }

        public Builder libraryOwnerId(UUID libraryOwnerId) {
            this.libraryOwnerId = libraryOwnerId;
            return this;
        }

        public Builder alternativeCostId(String alternativeCostId) {
            this.alternativeCostId = alternativeCostId;
            return this;
        }

        public Builder castPermissionId(String castPermissionId) {
            this.castPermissionId = castPermissionId;
            return this;
        }

        public Builder modalXValue(Integer modalXValue) {
            this.modalXValue = modalXValue;
            return this;
        }

        public Builder grantedAdventure(Boolean grantedAdventure) {
            this.grantedAdventure = grantedAdventure;
            return this;
        }

        public Builder prototyped(Boolean prototyped) {
            this.prototyped = prototyped;
            return this;
        }

        public Builder plot(Boolean plot) {
            this.plot = plot;
            return this;
        }

        /** Names {@code costPayments} in place of every payment named so far. */
        public Builder costPayments(List<CostPayment> costPayments) {
            this.costPayments = costPayments == null ? List.of() : costPayments;
            return this;
        }

        /**
         * Names {@code payment}'s objects to pay its cost, with those named for it so far; a {@code null} payment or
         * one naming no object names nothing. {@link #announce} names a cost without objects.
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

        public PlayCardRequest build() {
            return new PlayCardRequest(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds,
                    fromGraveyard, phyrexianLifeCount, fromExileCardId, flashback, kicked, fromLibraryTop,
                    chosenGraveyardType, repeatedAdditionalCosts, buyback, beholdCreatureType, morph,
                    chosenCreatureType, foretell, waterbendPaid, adventure, alternateCost,
                    giftPromised, chosenAdditionalCostObjectId, commandCardId, handOwnerId, libraryOwnerId,
                    alternativeCostId, castPermissionId, modalXValue, grantedAdventure, plot, prototyped,
                    costPayments);
        }
    }
}
