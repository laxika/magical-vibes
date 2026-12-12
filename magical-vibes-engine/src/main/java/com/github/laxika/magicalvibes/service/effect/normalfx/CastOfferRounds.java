package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The round a free cast offer from a hand, a graveyard or exile belongs to: the offers made with it, of which only one
 * is cast (its choice group), and for "up to N" / "any number" the next round. Accepting an offer only proposes the
 * cast ({@link #propose}); the round's other offers stay and its next round isn't made until the spell is cast
 * ({@link #cast}). A cast that turns out illegal (no legal target, a cost that can't be paid, a target gone as it is
 * chosen) returns the game to before it was proposed (CR 601.2), so the player may still cast another of the round's
 * spells and the round keeps its count (CR 608.2g).
 */
public final class CastOfferRounds {

    private CastOfferRounds() {
    }

    /** Records the accepted graveyard cast offer of the card with id {@code cardId}, replacing any earlier one. */
    public static void propose(GameData gameData, UUID cardId, CastCardEffect offer) {
        propose(gameData, cardId, offer.choiceGroupId(), offer.nextOffers());
    }

    /**
     * Records the accepted offer of the card with id {@code cardId}, of the round {@code choiceGroupId} followed by
     * {@code nextOffers} (either {@code null} for none), replacing any earlier one.
     */
    public static void propose(GameData gameData, UUID cardId, UUID choiceGroupId, CardEffect nextOffers) {
        propose(gameData, cardId, choiceGroupId, nextOffers, null);
    }

    /**
     * As {@link #propose(GameData, UUID, UUID, CardEffect)}, for an offer that also withdraws the pending offers
     * {@code withdrawnOffers} matches once its spell is cast ({@code null} for none): a single spell offered from
     * among several cards without a choice group (Mindclaw Shaman, Shell of the Last Kappa, Kaya's emblem).
     */
    public static void propose(GameData gameData, UUID cardId, UUID choiceGroupId, CardEffect nextOffers,
                               Predicate<PendingMayAbility> withdrawnOffers) {
        if (choiceGroupId == null && nextOffers == null && withdrawnOffers == null) {
            gameData.proposedCastOfferRounds.remove(cardId);
        } else {
            gameData.proposedCastOfferRounds.put(cardId,
                    new GameData.ProposedCastOfferRound(choiceGroupId, nextOffers, withdrawnOffers));
        }
    }

    /**
     * The pending offers the cast proposed for the card with id {@code cardId} withdraws once its spell is cast, or
     * {@code null} for none: what a paused cast proposes again as it goes on.
     */
    public static Predicate<PendingMayAbility> withdrawnOffers(GameData gameData, UUID cardId) {
        GameData.ProposedCastOfferRound round = gameData.proposedCastOfferRounds.get(cardId);
        return round == null ? null : round.withdrawnOffers();
    }

    /** Forgets any cast offer proposed for the card with id {@code cardId}, for a cast made another way. */
    public static void forget(GameData gameData, UUID cardId) {
        gameData.proposedCastOfferRounds.remove(cardId);
    }

    /** {@code spell} is being put on the stack: {@link #cast(GameData, UUID)} for its card, unless it is a copy. */
    public static void cast(GameData gameData, StackEntry spell) {
        if (!spell.isCopy() && spell.getPhysicalCard() != null) {
            cast(gameData, spell.getPhysicalCard().getId());
        }
    }

    /**
     * The spell of the card with id {@code cardId} is being put on the stack: its proposed offer's round withdraws its
     * other offers and makes its next round, as part of the resolving ability, after this spell is cast.
     */
    public static void cast(GameData gameData, UUID cardId) {
        GameData.ProposedCastOfferRound round = gameData.proposedCastOfferRounds.remove(cardId);
        if (round == null) {
            return;
        }
        if (round.choiceGroupId() != null) {
            gameData.pendingMayAbilities.removeIf(pending -> pending.offersCastInChoiceGroup(round.choiceGroupId()));
        }
        if (round.withdrawnOffers() != null) {
            gameData.pendingMayAbilities.removeIf(round.withdrawnOffers());
        }
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        if (round.nextOffers() != null && resolving != null) {
            resolving.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(round.nextOffers()));
        }
    }
}
