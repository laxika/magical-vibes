package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.cast.CastOption;

import java.util.UUID;

/**
 * The request that casts or plays a card the way a {@link CastOption} lists it, for a caller that takes one of
 * {@link com.github.laxika.magicalvibes.service.cast.CastLegality#legalCasts} as it is. The request names the card, its
 * zone, the permission and the face, and no other choice: a cast goes through
 * {@link PlayCardRequestDispatchService#dispatchStepwise}, which asks its caster for the rest (CR 601.2b), and a land
 * played, a special action with nothing to ask (CR 116.2a), through {@link PlayCardRequestDispatchService#dispatch}.
 */
public final class CastOptionRequests {

    private CastOptionRequests() {
    }

    /**
     * The request by which {@code playerId} casts or plays {@code option}. The face is always named, the front face
     * too, so the cast never asks which one the option meant; a split card's half is a mode, which the cast asks.
     *
     * @throws IllegalArgumentException for a card cast face down, which can't be cast step by step, and for the faces
     *                                  no request names: an Omen and the second Adventure of a card granted another
     */
    public static PlayCardRequest of(CastOption option, UUID playerId) {
        PlayCardRequest.Builder request = switch (option.zone()) {
            case GRAVEYARD -> fromGraveyard(option);
            case EXILE, OUTSIDE_GAME -> PlayCardRequest.builder().fromExileCardId(option.cardId());
            case HAND -> PlayCardRequest.forCard(option.index())
                    .handOwnerId(option.zoneOwnerId().equals(playerId) ? null : option.zoneOwnerId());
            case COMMAND -> PlayCardRequest.builder().commandCardId(option.cardId());
            case LIBRARY -> PlayCardRequest.builder().fromLibraryTop(true).libraryOwnerId(option.zoneOwnerId());
            default -> throw new IllegalArgumentException("No request for a cast from " + option.zone());
        };
        switch (option.face()) {
            case FRONT -> request.prototyped(option.landPlay() ? null : false);
            case BACK -> request.xValue(1).prototyped(option.landPlay() ? null : false);
            case PROTOTYPED -> request.prototyped(true);
            case ADVENTURE -> request.adventure(true);
            default -> throw new IllegalArgumentException("No request for a card cast as " + option.face());
        }
        return request.build();
    }

    /**
     * A card in a graveyard, named by its index there: a land played, or a cast through the permission the option
     * names. Its Adventure takes the Adventure's own route, and every other face the one that casts through a
     * permission.
     */
    private static PlayCardRequest.Builder fromGraveyard(CastOption option) {
        PlayCardRequest.Builder request = PlayCardRequest.forCard(option.index());
        if (!(option.route() instanceof CastOption.Route.GraveyardPermission permission)) {
            return request.fromGraveyard(true);
        }
        request.castPermissionId(permission.permissionId());
        return option.face() == CastOption.Face.ADVENTURE ? request.fromGraveyard(true) : request.flashback(true);
    }
}
