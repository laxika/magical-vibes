package com.github.laxika.magicalvibes.networking.message;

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
 */
public record PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds, UUID commandCardId,
                              UUID handOwnerId, UUID libraryOwnerId, String alternativeCostId, String castPermissionId,
                              Integer modalXValue) {
    /** As the canonical constructor, announcing no X for a modal spell. */
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds, UUID commandCardId,
                              UUID handOwnerId, UUID libraryOwnerId, String alternativeCostId, String castPermissionId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, libraryOwnerId, alternativeCostId, castPermissionId, null);
    }
    /** As the canonical constructor, naming no graveyard cast permission. */
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds, UUID commandCardId,
                              UUID handOwnerId, UUID libraryOwnerId, String alternativeCostId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, libraryOwnerId, alternativeCostId, null);
    }
    /** As the canonical constructor, naming none of the card's alternative costs. */
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds, UUID commandCardId,
                              UUID handOwnerId, UUID libraryOwnerId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, libraryOwnerId, null);
    }
    /** As the canonical constructor, playing a library-top card from the first library open to the player. */
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds, UUID commandCardId,
                              UUID handOwnerId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, null);
    }
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds, UUID commandCardId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, null);
    }
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId, List<UUID> casualtyCreatureIds) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, null);
    }
    public PlayCardRequest withoutCommandSource() {
        return new PlayCardRequest(0, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, null, handOwnerId, libraryOwnerId, alternativeCostId, castPermissionId, modalXValue);
    }
    public PlayCardRequest withCommandSource(UUID id) {
        return new PlayCardRequest(0, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, id, handOwnerId, libraryOwnerId, alternativeCostId, castPermissionId, modalXValue);
    }
    /** This request without the other player's hand it plays from, once that hand has been selected. */
    public PlayCardRequest withoutHandOwner() {
        return new PlayCardRequest(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, null, libraryOwnerId, alternativeCostId, castPermissionId, modalXValue);
    }
    /** This request without the alternative cost it names, once that cost has been announced. */
    public PlayCardRequest withoutAlternativeCost() {
        return new PlayCardRequest(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, libraryOwnerId, null, castPermissionId, modalXValue);
    }
    /** This request without the graveyard cast permission it names, once that permission has been announced. */
    public PlayCardRequest withoutCastPermission() {
        return new PlayCardRequest(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, libraryOwnerId, alternativeCostId, null, modalXValue);
    }
    /** This request announcing {@code x} as the X of the modal spell it casts (CR 601.2b). */
    public PlayCardRequest withModalXValue(Integer x) {
        return new PlayCardRequest(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, handOwnerId, libraryOwnerId, alternativeCostId, castPermissionId, x);
    }
    /** This request playing its card from {@code ownerId}'s hand (Sen Triplets). */
    public PlayCardRequest withHandOwner(UUID ownerId) {
        return new PlayCardRequest(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, casualtyCreatureIds, commandCardId, ownerId, libraryOwnerId, alternativeCostId, castPermissionId, modalXValue);
    }

    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                              List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                              UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                              List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                              Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                              Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                              List<UUID> imposedSacrificePermanentIds,
                              List<UUID> additionalCostSacrificePermanentIds,
                              List<String> repeatedAdditionalCosts,
                              Boolean buyback,
                              Integer alternativeCostDiscardHandCardIndex,
                              UUID beholdPermanentId,
                              Integer beholdHandCardIndex,
                              List<UUID> beholdPermanentIds,
                              List<Integer> beholdHandCardIndices,
                              List<UUID> exileCounterCostPermanentIds,
                              String beholdCreatureType,
                              Boolean morph,
                              String chosenCreatureType,
                              Boolean foretell,
                              Boolean waterbendPaid,
                              Boolean payLifeForAdditionalCost,
                              Boolean adventure,
                              Boolean alternateCost,
                              Boolean giftPromised,
                              UUID chosenAdditionalCostObjectId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds, flashback, exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType, discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback, alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex, beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds, beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid, payLifeForAdditionalCost, adventure, alternateCost, giftPromised, chosenAdditionalCostObjectId, null);
    }


    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId,
                           Map<UUID, Integer> damageAssignments,
                           List<UUID> targetIds, List<UUID> convokeCreatureIds,
                           Boolean fromGraveyard, UUID sacrificePermanentId,
                           Integer phyrexianLifeCount, UUID fromExileCardId,
                           List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                           Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                           Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                           List<UUID> imposedSacrificePermanentIds,
                           List<UUID> additionalCostSacrificePermanentIds,
                           List<String> repeatedAdditionalCosts, Boolean buyback,
                           Integer alternativeCostDiscardHandCardIndex, UUID beholdPermanentId,
                           Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                           List<Integer> beholdHandCardIndices,
                           List<UUID> exileCounterCostPermanentIds, String beholdCreatureType,
                           Boolean morph, String chosenCreatureType, Boolean foretell,
                           Boolean waterbendPaid, Boolean payLifeForAdditionalCost,
                           Boolean adventure, Boolean alternateCost) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds,
                fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId,
                alternateCostSacrificePermanentIds, flashback,
                exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType,
                discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds,
                additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback,
                alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex,
                beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds,
                 beholdCreatureType, morph, chosenCreatureType, foretell, waterbendPaid,
                 payLifeForAdditionalCost, adventure, alternateCost, null, null);
     }

    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId,
                           Map<UUID, Integer> damageAssignments,
                           List<UUID> targetIds, List<UUID> convokeCreatureIds,
                           Boolean fromGraveyard, UUID sacrificePermanentId,
                           Integer phyrexianLifeCount, UUID fromExileCardId,
                           List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                           Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                           Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                           List<UUID> imposedSacrificePermanentIds,
                           List<UUID> additionalCostSacrificePermanentIds,
                           List<String> repeatedAdditionalCosts, Boolean buyback,
                           Integer alternativeCostDiscardHandCardIndex, UUID beholdPermanentId,
                           Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                           List<Integer> beholdHandCardIndices,
                           List<UUID> exileCounterCostPermanentIds, String beholdCreatureType,
                           Boolean morph, String chosenCreatureType, Boolean foretell,
                           Boolean adventure, UUID chosenAdditionalCostObjectId) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds,
                fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId,
                alternateCostSacrificePermanentIds, flashback,
                exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType,
                discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds,
                additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback,
                alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex,
                beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds,
                beholdCreatureType, morph, chosenCreatureType, foretell, null, null,
                adventure, null, null, chosenAdditionalCostObjectId);
    }

    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                           List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                           UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                           List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                           Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                           Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                           List<UUID> imposedSacrificePermanentIds,
                           List<UUID> additionalCostSacrificePermanentIds,
                           List<String> repeatedAdditionalCosts, Boolean buyback,
                           Integer alternativeCostDiscardHandCardIndex, UUID beholdPermanentId,
                           Integer beholdHandCardIndex, List<UUID> beholdPermanentIds,
                           List<Integer> beholdHandCardIndices, List<UUID> exileCounterCostPermanentIds,
                           String beholdCreatureType, Boolean morph, String chosenCreatureType) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds,
                fromGraveyard, sacrificePermanentId, phyrexianLifeCount, fromExileCardId,
                alternateCostSacrificePermanentIds, flashback,
                exileGraveyardCardIndices, kicked, fromLibraryTop, chosenGraveyardType,
                discardHandCardIndex, discardHandCardIndices, imposedSacrificePermanentIds,
                additionalCostSacrificePermanentIds, repeatedAdditionalCosts, buyback,
                alternativeCostDiscardHandCardIndex, beholdPermanentId, beholdHandCardIndex,
                beholdPermanentIds, beholdHandCardIndices, exileCounterCostPermanentIds,
                beholdCreatureType, morph, chosenCreatureType, null, null, null, null, null, null, null);
    }

    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                           List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                           UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                           List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                           Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                           Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                           List<UUID> imposedSacrificePermanentIds,
                           List<UUID> additionalCostSacrificePermanentIds,
                           List<String> repeatedAdditionalCosts,
                           Boolean buyback) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard,
                sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds,
                flashback, exileGraveyardCardIndices, kicked, fromLibraryTop,
                chosenGraveyardType, discardHandCardIndex, discardHandCardIndices,
                imposedSacrificePermanentIds, additionalCostSacrificePermanentIds,
                repeatedAdditionalCosts, buyback, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null);
    }

    /** Convenience for the overwhelming majority of casts, which pay no repeatable additional cost. */
    public PlayCardRequest(int cardIndex, Integer xValue, UUID targetId, Map<UUID, Integer> damageAssignments,
                           List<UUID> targetIds, List<UUID> convokeCreatureIds, Boolean fromGraveyard,
                           UUID sacrificePermanentId, Integer phyrexianLifeCount, UUID fromExileCardId,
                           List<UUID> alternateCostSacrificePermanentIds, Boolean flashback, List<Integer> exileGraveyardCardIndices,
                           Boolean kicked, Boolean fromLibraryTop, String chosenGraveyardType,
                           Integer discardHandCardIndex, List<Integer> discardHandCardIndices,
                           List<UUID> imposedSacrificePermanentIds,
                           List<UUID> additionalCostSacrificePermanentIds) {
        this(cardIndex, xValue, targetId, damageAssignments, targetIds, convokeCreatureIds, fromGraveyard,
                sacrificePermanentId, phyrexianLifeCount, fromExileCardId, alternateCostSacrificePermanentIds,
                flashback, exileGraveyardCardIndices, kicked, fromLibraryTop,
                chosenGraveyardType, discardHandCardIndex, discardHandCardIndices,
                imposedSacrificePermanentIds, additionalCostSacrificePermanentIds, List.of(), null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
