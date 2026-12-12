package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;

import java.util.List;
import java.util.UUID;

/**
 * The round a graveyard cast offer of {@link CastCardEffect} belongs to: the offers made with it, of which only one is
 * cast (its choice group), and for "up to N" / "any number" the next round. Accepting an offer only proposes the cast
 * ({@link #propose}); the round's other offers stay and its next round isn't made until the spell is cast
 * ({@link #cast}). A cast that turns out illegal (no legal target, a cost that can't be paid, a target gone as it is
 * chosen) returns the game to before it was proposed (CR 601.2), so the player may still cast another of the round's
 * spells and the round keeps its count (CR 608.2g).
 */
public final class GraveyardCastOfferRounds {

    private GraveyardCastOfferRounds() {
    }

    /** Records the accepted graveyard cast offer of the card with id {@code cardId}, replacing any earlier one. */
    public static void propose(GameData gameData, UUID cardId, CastCardEffect offer) {
        if (offer.choiceGroupId() == null && offer.nextOffers() == null) {
            gameData.proposedGraveyardCastOffers.remove(cardId);
        } else {
            gameData.proposedGraveyardCastOffers.put(cardId, offer);
        }
    }

    /** Forgets any graveyard cast offer proposed for the card with id {@code cardId}, for a cast made another way. */
    public static void forget(GameData gameData, UUID cardId) {
        gameData.proposedGraveyardCastOffers.remove(cardId);
    }

    /**
     * The spell of the card with id {@code cardId} is being put on the stack: its proposed offer's round withdraws its
     * other offers and makes its next round, as part of the resolving ability, after this spell is cast.
     */
    public static void cast(GameData gameData, UUID cardId) {
        CastCardEffect offer = gameData.proposedGraveyardCastOffers.remove(cardId);
        if (offer == null) {
            return;
        }
        if (offer.choiceGroupId() != null) {
            gameData.pendingMayAbilities.removeIf(pending -> pending.offersCastInChoiceGroup(offer.choiceGroupId()));
        }
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        if (offer.nextOffers() != null && resolving != null) {
            resolving.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(offer.nextOffers()));
        }
    }
}
