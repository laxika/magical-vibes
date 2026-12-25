package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The single translation from a {@link PlayCardRequest} onto {@link GameService} cast calls,
 * shared by the backend message handler and the AI's action adapter. Every request field is
 * consumed here exactly once — when a field is added to {@link PlayCardRequest}, this is the
 * only place that must learn about it. (Two hand-maintained copies of this dispatch previously
 * drifted apart twice: an AI chain missing {@code discardHandCardIndex}, then a flashback
 * branch missing tap/retrace payments.)
 *
 * <p>Each payment, keyed to a cost of the spell ({@link CostKey}), goes through to the cast as it is on every route
 * that casts through the hand's pipeline, which checks it against the costs the cast has; a route that carries no cost
 * payments (a face-down card, plotting, foretelling, a land played from a graveyard) refuses one rather than
 * dropping it. Every cost group passes through alike: the permission's costs a graveyard, exile or library-top cast
 * uses, the alternative cost's, the spell's own, its kicker's, buyback's and repeated payments', an imposed sacrifice,
 * casualty, conspire and splice.
 *
 * <p>A cast begun step by step ({@link #beginCast}) takes the same routes with every choice of the cast left open
 * ({@link CastRequest#openSteps}), so the engine asks its caster each in turn (CR 601.2b); a route that can't ask them
 * (foretelling, plotting, a face-down cast, a land played from a graveyard) refuses it.
 *
 * <p>Validation failures surface as {@link IllegalArgumentException}/{@link IllegalStateException}
 * from the engine; callers decide whether to report them to a connection (backend) or swallow
 * them as a no-op (AI).
 */
@Service
@RequiredArgsConstructor
public class PlayCardRequestDispatchService {

    private final GameService gameService;

    public void dispatch(GameData gameData, Player player, PlayCardRequest request) {
        dispatch(gameData, player, request, false);
    }

    /**
     * Begins the cast {@code request} names, the card, where it is cast from and the way it is cast alone, with every
     * other choice left for the engine to ask its caster in turn (CR 601.2b).
     */
    public void beginCast(GameData gameData, Player player, BeginCastRequest request) {
        dispatchStepwise(gameData, player, request.toPlayCardRequest());
    }

    /**
     * Makes the cast {@code request} names through the route {@link #dispatch} takes, with every choice it doesn't
     * announce left for the engine to ask its caster in turn ({@link CastRequest#openSteps}, CR 601.2b); the face is
     * asked only of a cast that may be made as another face and doesn't name it.
     *
     * @throws IllegalArgumentException for a route that can't be made step by step: foretelling, plotting, a face-down
     *                                  cast or a land played from a graveyard
     */
    public void dispatchStepwise(GameData gameData, Player player, PlayCardRequest request) {
        dispatch(gameData, player, request, true);
    }

    private void dispatch(GameData gameData, Player player, PlayCardRequest request, boolean stepwise) {
        if (Boolean.TRUE.equals(request.prototyped()) && (Boolean.TRUE.equals(request.adventure())
                || Boolean.TRUE.equals(request.morph()) || Boolean.TRUE.equals(request.foretell())
                || Boolean.TRUE.equals(request.plot()))) {
            throw new IllegalArgumentException("A prototyped cast has only its prototype characteristics");
        }
        if (request.handOwnerId() != null) {
            if (request.commandCardId() != null || Boolean.TRUE.equals(request.foretell())
                    || Boolean.TRUE.equals(request.fromLibraryTop()) || Boolean.TRUE.equals(request.fromGraveyard())
                    || Boolean.TRUE.equals(request.flashback()) || request.fromExileCardId() != null) {
                throw new IllegalArgumentException("Conflicting hand casting source");
            }
            gameService.playFromHandOf(gameData, player, request.handOwnerId(),
                    () -> dispatch(gameData, player, request.withoutHandOwner(), stepwise));
            return;
        }
        if (request.commandCardId() != null) {
            if (Boolean.TRUE.equals(request.foretell()) || Boolean.TRUE.equals(request.fromLibraryTop())
                    || Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback())
                    || request.fromExileCardId() != null) {
                throw new IllegalArgumentException("Conflicting commander casting source");
            }
            gameService.castCommander(gameData, player, request.commandCardId(),
                    () -> dispatch(gameData, player, request.withoutCommandSource(), stepwise));
            return;
        }
        if (Boolean.TRUE.equals(request.grantedAdventure())) {
            // A card with two Adventures, one granted by a static effect, is cast as the one named (CR 716.3).
            if (!Boolean.TRUE.equals(request.adventure()) || request.fromExileCardId() != null
                    || Boolean.TRUE.equals(request.fromLibraryTop()) || Boolean.TRUE.equals(request.fromGraveyard())
                    || Boolean.TRUE.equals(request.flashback())) {
                throw new IllegalArgumentException("Only an Adventure cast from hand names a granted Adventure");
            }
            gameService.castAsGrantedAdventure(gameData,
                    () -> dispatch(gameData, player, request.withoutGrantedAdventure(), stepwise));
            return;
        }
        if (request.castPermissionId() != null) {
            // A cast from the top of a library names the permission it uses, which the cast checks.
            // A graveyard cast names its permission whichever route it takes: a flashback-flagged cast, an Adventure
            // cast from a graveyard, or one paying a discard rather than its mana cost; a land played from there is
            // not cast (CR 601.2b, 118.9a, 116.2a).
            boolean graveyardCast = Boolean.TRUE.equals(request.fromGraveyard())
                    && (Boolean.TRUE.equals(request.adventure()) || namesGrantedDiscard(request))
                    || Boolean.TRUE.equals(request.flashback()) && !Boolean.TRUE.equals(request.adventure());
            if (!graveyardCast && !Boolean.TRUE.equals(request.fromLibraryTop())) {
                throw new IllegalArgumentException(
                        "Only a cast from a graveyard or the top of a library names a cast permission");
            }
            gameService.castThroughPermission(gameData, request.castPermissionId(),
                    () -> dispatch(gameData, player, request.withoutCastPermission(), stepwise));
            return;
        }
        if (request.alternativeCostId() != null) {
            // A cast from a graveyard names one only through a permission that has it pay its mana cost, which the cast
            // checks; a card played from there as a land pays none. A cast from the top of a library or from exile
            // names its alternative cost as a cast from hand does, naming the mana cost to decline a free cast
            // (CR 118.9, 601.2b), and an Adventure cast from hand may pay an alternative cost the Adventure has
            // (CR 716.3a, 118.9).
            if (Boolean.TRUE.equals(request.foretell()) || Boolean.TRUE.equals(request.plot())
                    || Boolean.TRUE.equals(request.fromGraveyard()) && !Boolean.TRUE.equals(request.adventure())
                    && !namesGrantedDiscard(request)) {
                throw new IllegalArgumentException("Only a cast names an alternative cost");
            }
            gameService.castForAlternativeCost(gameData, request.alternativeCostId(),
                    () -> dispatch(gameData, player, request.withoutAlternativeCost(), stepwise));
            return;
        }
        if (request.modalXValue() != null && !announcesModalX(request)) {
            throw new IllegalArgumentException("This cast can't announce X for a modal spell");
        }
        if (Boolean.TRUE.equals(request.foretell())) {
            refuseStepwise(stepwise, "Foretelling");
            requireNoPayments(request);
            gameService.foretellCard(gameData, player, request.cardIndex());
            return;
        }
        if (Boolean.TRUE.equals(request.plot())) {
            // Plotting is a special action, not a cast: there are no costs to announce (CR 116.2k).
            if (Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback())
                    || request.fromExileCardId() != null
                    || (request.libraryOwnerId() != null && !request.libraryOwnerId().equals(player.getId()))
                    || Boolean.TRUE.equals(request.adventure()) || Boolean.TRUE.equals(request.alternateCost())
                    || Boolean.TRUE.equals(request.morph())) {
                throw new IllegalArgumentException("Only a card in your hand or on top of your library can be plotted");
            }
            refuseStepwise(stepwise, "Plotting");
            requireNoPayments(request);
            if (Boolean.TRUE.equals(request.fromLibraryTop())) {
                gameService.plotFromLibraryTop(gameData, player);
                return;
            }
            gameService.plotCard(gameData, player, request.cardIndex());
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && request.fromExileCardId() != null) {
            // An exile play or cast permission may cast an adventurer card as its Adventure (CR 716.3, 601.3e).
            if (Boolean.TRUE.equals(request.fromLibraryTop()) || Boolean.TRUE.equals(request.fromGraveyard())
                    || Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.alternateCost())
                    || Boolean.TRUE.equals(request.morph())) {
                throw new IllegalArgumentException("Conflicting Adventure casting source");
            }
            gameService.playCardFromExile(gameData, player, exileCast(request, true, stepwise));
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && Boolean.TRUE.equals(request.fromGraveyard())) {
            if (stepwise) {
                // The Adventure is cast from the graveyard as any graveyard cast is (CR 716.3a).
                gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(request.cardIndex())
                        .adventure(true).openSteps(openSteps(true, false)).build());
                return;
            }
            gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(request.cardIndex())
                    .xValue(request.xValue()).targetId(request.targetId()).targetIds(listOrEmpty(request.targetIds()))
                    .damageAssignments(request.damageAssignments()).costPayments(request.costPayments())
                    .costChoices(costChoices(request)).adventure(true).build());
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && !Boolean.TRUE.equals(request.fromLibraryTop())) {
            // The Adventure is announced with every other cost and choice of the cast (CR 601.2b, 716.3), an
            // alternative cost it pays included (CR 118.9): with the Adventure already named, `alternateCost` can't
            // mean "cast the other face" as it does for a request that doesn't name it.
            castFromHand(gameData, player, request, Boolean.TRUE.equals(request.alternateCost()), true, stepwise);
            return;
        }
        if (Boolean.TRUE.equals(request.fromLibraryTop())) {
            // A cast from the top of a library goes through the hand's cast pipeline, so it announces every cost and
            // choice a cast from hand does (CR 601.2b), its permission's, kicker's, buyback's and repeated payments'
            // costs among its payments.
            if (Boolean.TRUE.equals(request.morph())) {
                refuseStepwise(stepwise, "A face-down cast");
            }
            gameService.playCardFromLibraryTop(gameData, player, handCastRequest(request,
                    Boolean.TRUE.equals(request.alternateCost()), Boolean.TRUE.equals(request.adventure()), stepwise)
                    .castFaceDown(Boolean.TRUE.equals(request.morph()))
                    .libraryOwnerId(request.libraryOwnerId())
                    .build());
            return;
        }
        if (Boolean.TRUE.equals(request.flashback())) {
            if (Boolean.TRUE.equals(request.morph())) {
                refuseStepwise(stepwise, "A face-down cast");
            }
            gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(request.cardIndex())
                    .xValue(request.xValue()).targetId(request.targetId()).targetIds(request.targetIds())
                    .costPayments(request.costPayments())
                    .chosenGraveyardType(request.chosenGraveyardType() != null
                            ? CardType.valueOf(request.chosenGraveyardType()) : null)
                    .damageAssignments(request.damageAssignments())
                    .convokeCreatureIds(request.convokeCreatureIds()).costChoices(costChoices(request))
                    .prototyped(Boolean.TRUE.equals(request.prototyped()))
                    .castFaceDown(Boolean.TRUE.equals(request.morph()))
                    .openSteps(openSteps(stepwise, false)).build());
            return;
        }
        if (request.fromExileCardId() != null) {
            if (Boolean.TRUE.equals(request.morph())) {
                refuseStepwise(stepwise, "A face-down cast");
            }
            gameService.playCardFromExile(gameData, player, exileCast(request, false, stepwise));
            return;
        }
        if (Boolean.TRUE.equals(request.fromGraveyard())) {
            if (HandAlternativeCost.Source.GRANTED_DISCARD.id().equals(gameData.announcedAlternativeCostId)) {
                // A graveyard spell cast for a discard rather than its mana cost (Dream Halls), announced above, is a
                // cast from the graveyard.
                gameService.playFlashbackSpell(gameData, player, handCastRequest(request,
                        Boolean.TRUE.equals(request.alternateCost()), false, stepwise)
                        .openSteps(openSteps(stepwise, false)).build());
            } else {
                // Playing a land from a graveyard is a special action of its own (CR 116.2a).
                refuseStepwise(stepwise, "Playing a land from a graveyard");
                requireNoPayments(request);
                gameService.playGraveyardLand(gameData, player,
                        ownGraveyardCardId(gameData, player, request.cardIndex()), request.xValue());
            }
            return;
        }
        // A cast forced onto its alternative cost announces every other choice with it (CR 601.2b, 118.9d), so it
        // takes the main route below; that route also casts an adventurer or Omen card's other face. A warp cast names
        // its warp cost like any other alternative cost.
        boolean alternateCost = Boolean.TRUE.equals(request.alternateCost());
        if (!alternateCost && Boolean.TRUE.equals(request.morph())) {
            refuseStepwise(stepwise, "A face-down cast");
            requireNoPayments(request);
            gameService.playCardWithMorph(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(), listOrEmpty(request.targetIds()));
            return;
        }
        castFromHand(gameData, player, request, alternateCost, false, stepwise);
    }

    /**
     * The steps a cast made step by step ({@code stepwise}) leaves open: every one, its face only when
     * {@code faceOpen} (not for a cast that names its face, nor for one from a graveyard, whose permission decides its
     * face); none for a cast announced in full.
     */
    private static Set<CastStep> openSteps(boolean stepwise, boolean faceOpen) {
        if (!stepwise) {
            return Set.of();
        }
        EnumSet<CastStep> open = EnumSet.allOf(CastStep.class);
        if (!faceOpen) {
            open.remove(CastStep.FACE);
        }
        return open;
    }

    /** Refuses {@code route}, which can't ask its choices one at a time, for a cast made step by step. */
    private static void refuseStepwise(boolean stepwise, String route) {
        if (stepwise) {
            throw new IllegalArgumentException(route + " can't be begun step by step");
        }
    }

    /** Whether the request names the discard a permanent offers rather than the mana cost (Dream Halls). */
    private static boolean namesGrantedDiscard(PlayCardRequest request) {
        return HandAlternativeCost.Source.GRANTED_DISCARD.id().equals(request.alternativeCostId());
    }

    /** The id of the card at {@code cardIndex} of {@code player}'s graveyard. */
    private static UUID ownGraveyardCardId(GameData gameData, Player player, int cardIndex) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(player.getId(), List.of());
        if (cardIndex < 0 || cardIndex >= graveyard.size()) {
            throw new IllegalArgumentException("Invalid graveyard card index");
        }
        return graveyard.get(cardIndex).getId();
    }

    /**
     * Casts from hand (or the command zone, or another player's hand) through the fullest {@code playCard}, with
     * every cost and choice the request announces (CR 601.2b): for an alternative cost no other field names when
     * {@code forceAlternateCost}, and as an adventurer card's Adventure when {@code adventure} (CR 716.3).
     */
    private void castFromHand(GameData gameData, Player player, PlayCardRequest request, boolean forceAlternateCost,
                              boolean adventure, boolean stepwise) {
        gameService.playCard(gameData, player, handCastRequest(request, forceAlternateCost, adventure, stepwise)
                .build());
    }

    /**
     * The cast {@code request} announces through the hand's cast pipeline, from hand or the top of a library: every
     * cost and choice it names (CR 601.2b), forced onto an alternative cost no other field names when
     * {@code forceAlternateCost}, and as an adventurer card's Adventure when {@code adventure} (CR 716.3); with every
     * other choice left open when {@code stepwise}, its face too unless it names it.
     */
    private static CastRequest.Builder handCastRequest(PlayCardRequest request, boolean forceAlternateCost,
                                                       boolean adventure, boolean stepwise) {
        CardSubtype chosenBeholdType = request.beholdCreatureType() != null
                ? CardSubtype.valueOf(request.beholdCreatureType()) : null;
        CardSubtype chosenCreatureType = request.chosenCreatureType() != null
                ? CardSubtype.valueOf(request.chosenCreatureType()) : null;
        return CastRequest.forCard(request.cardIndex()).xValue(request.xValue())
                .targetId(request.targetId()).damageAssignments(request.damageAssignments())
                .targetIds(request.targetIds()).convokeCreatureIds(request.convokeCreatureIds())
                .phyrexianLifeCount(request.phyrexianLifeCount())
                .costPayments(request.costPayments())
                .kicked(Boolean.TRUE.equals(request.kicked()))
                .repeatedAdditionalCosts(request.repeatedAdditionalCosts())
                .buyback(Boolean.TRUE.equals(request.buyback())).beholdChosenSubtype(chosenBeholdType)
                .chosenCreatureType(chosenCreatureType).waterbendPaid(request.waterbendPaid())
                .chosenAdditionalCostObjectId(request.chosenAdditionalCostObjectId())
                .modalXValue(request.modalXValue())
                .forceAlternateCost(forceAlternateCost).giftPromised(Boolean.TRUE.equals(request.giftPromised()))
                .adventure(adventure).prototyped(Boolean.TRUE.equals(request.prototyped()))
                .openSteps(openSteps(stepwise, !adventure && request.prototyped() == null));
    }

    /**
     * Whether the request takes a route that announces a modal spell's X ({@link PlayCardRequest#modalXValue()}):
     * the {@code playCard} call at the end of {@link #dispatch} for a cast from hand for its mana cost, and the casts
     * from a graveyard, the top of a library and exile, which carry it in their {@link CastCostChoices}, each as an
     * Adventure too. The graveyard Adventure, face-down, plot and foretell routes leave it out, so a request naming one
     * is refused rather than cast with its X silently dropped; a forced alternative cost reaches a cast too, but the
     * engine checks its X only against the mode selection, so it is refused as well.
     */
    private static boolean announcesModalX(PlayCardRequest request) {
        if (Boolean.TRUE.equals(request.foretell()) || Boolean.TRUE.equals(request.alternateCost())
                || Boolean.TRUE.equals(request.morph()) || Boolean.TRUE.equals(request.plot())) {
            return false;
        }
        if (Boolean.TRUE.equals(request.adventure())) {
            return !Boolean.TRUE.equals(request.fromGraveyard());
        }
        if (Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.fromLibraryTop())
                || request.fromExileCardId() != null) {
            return true;
        }
        return true;
    }

    /**
     * The cast from exile {@code request} makes, through the hand's cast pipeline as a cast from the top of a library
     * does: every cost and choice a cast from hand announces (CR 601.2b), its permission's, kicker's, buyback's and
     * repeated payments' costs among its payments; as an adventurer card's Adventure when {@code adventure}
     * (CR 716.3), or face down when the request says so (CR 702.37c). Forcing the alternative cost of a card not cast
     * face down casts it for its flashforward cost.
     */
    private static CastRequest exileCast(PlayCardRequest request, boolean adventure, boolean stepwise) {
        boolean castFaceDown = Boolean.TRUE.equals(request.morph());
        return handCastRequest(request, false, adventure, stepwise)
                .cardIndex(-1).cardId(request.fromExileCardId())
                .castFaceDown(castFaceDown)
                .flashforwardCast(!castFaceDown && Boolean.TRUE.equals(request.alternateCost()))
                .build();
    }

    /**
     * Whether a cast from a graveyard announces its kicker, the payments of its repeatable costs and a modal spell's
     * X, read from the fields a cast from hand names them with (CR 601.2b). The objects each of its costs takes, and
     * the side of an "[A] or [B]" additional cost it pays, come keyed to their parts, with the other payments.
     */
    private static CastCostChoices costChoices(PlayCardRequest request) {
        return new CastCostChoices(Boolean.TRUE.equals(request.kicked()),
                listOrEmpty(request.repeatedAdditionalCosts()), request.modalXValue());
    }

    /**
     * Refuses a request whose route carries no cost payments, so a payment of a cost of the spell isn't dropped
     * unchecked.
     */
    private static void requireNoPayments(PlayCardRequest request) {
        if (!request.costPayments().isEmpty()) {
            throw new IllegalArgumentException("This cast pays no cost " + request.costPayments().getFirst().key());
        }
    }

    private static <T> List<T> listOrEmpty(List<T> list) {
        return list != null ? list : List.of();
    }
}
