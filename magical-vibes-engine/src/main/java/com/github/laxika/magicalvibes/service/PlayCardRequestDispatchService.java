package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;

/**
 * The single translation from a {@link PlayCardRequest} onto {@link GameService} cast calls,
 * shared by the backend message handler and the AI's action adapter. Every request field is
 * consumed here exactly once — when a field is added to {@link PlayCardRequest}, this is the
 * only place that must learn about it. (Two hand-maintained copies of this dispatch previously
 * drifted apart twice: an AI chain missing {@code discardHandCardIndex}, then a flashback
 * branch missing tap/retrace payments.)
 *
 * <p>A payment keyed to a cost of the spell ({@link CostKey}) goes through to the cast unrenamed on every route that
 * casts through the hand's pipeline, which checks it against the costs the cast has; a route that carries no cost
 * payments (a face-down or plotted card, foretelling, a land played from a graveyard, an Adventure cast from a
 * graveyard) refuses one rather than dropping it.
 *
 * <p>Validation failures surface as {@link IllegalArgumentException}/{@link IllegalStateException}
 * from the engine; callers decide whether to report them to a connection (backend) or swallow
 * them as a no-op (AI).
 */
@Service
@RequiredArgsConstructor
public class PlayCardRequestDispatchService {

    /**
     * The costs a cast from hand (or the command zone, or another player's hand) pays with the objects the request
     * names for them, as it names them. Its graveyard exiles count only when it names one ({@link #castFromHand}).
     */
    private static final Set<CostId> HAND_CAST_COSTS = EnumSet.of(CostId.SACRIFICE, CostId.ALTERNATIVE_COST,
            CostId.DISCARD, CostId.DISCARDS, CostId.IMPOSED_SACRIFICE, CostId.ADDITIONAL_COST_SACRIFICE,
            CostId.ALTERNATIVE_COST_DISCARD, CostId.BEHOLD, CostId.BEHOLD_SELECTION, CostId.CASUALTY);

    private final GameService gameService;

    public void dispatch(GameData gameData, Player player, PlayCardRequest request) {
        if (request.handOwnerId() != null) {
            if (request.commandCardId() != null || Boolean.TRUE.equals(request.foretell())
                    || Boolean.TRUE.equals(request.fromLibraryTop()) || Boolean.TRUE.equals(request.fromGraveyard())
                    || Boolean.TRUE.equals(request.flashback()) || request.fromExileCardId() != null) {
                throw new IllegalArgumentException("Conflicting hand casting source");
            }
            gameService.playFromHandOf(gameData, player, request.handOwnerId(),
                    () -> dispatch(gameData, player, request.withoutHandOwner()));
            return;
        }
        if (request.commandCardId() != null) {
            if (Boolean.TRUE.equals(request.foretell()) || Boolean.TRUE.equals(request.fromLibraryTop())
                    || Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback())
                    || request.fromExileCardId() != null) {
                throw new IllegalArgumentException("Conflicting commander casting source");
            }
            gameService.castCommander(gameData, player, request.commandCardId(),
                    () -> dispatch(gameData, player, request.withoutCommandSource()));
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
                    () -> dispatch(gameData, player, request.withoutGrantedAdventure()));
            return;
        }
        if (request.castPermissionId() != null) {
            // A graveyard cast names its permission whichever route it takes: a flashback-flagged cast, an Adventure
            // cast from a graveyard, or one paying a discard rather than its mana cost; a land played from there is
            // not cast (CR 601.2b, 118.9a, 116.2a).
            boolean graveyardCast = Boolean.TRUE.equals(request.fromGraveyard())
                    && (Boolean.TRUE.equals(request.adventure()) || request.names(CostId.ALTERNATIVE_COST_DISCARD))
                    || Boolean.TRUE.equals(request.flashback()) && !Boolean.TRUE.equals(request.adventure());
            if (!graveyardCast) {
                throw new IllegalArgumentException("Only a cast from a graveyard names a cast permission");
            }
            gameService.castThroughGraveyardPermission(gameData, request.castPermissionId(),
                    () -> dispatch(gameData, player, request.withoutCastPermission()));
            return;
        }
        if (request.alternativeCostId() != null) {
            // A graveyard cast pays its own permission's cost. A cast from the top of a library or from exile names its
            // alternative cost as a cast from hand does, naming the mana cost to decline a free cast (CR 118.9,
            // 601.2b), and an Adventure cast from hand may pay an alternative cost the Adventure has (CR 716.3a,
            // 118.9).
            if (Boolean.TRUE.equals(request.foretell())
                    || Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback())) {
                throw new IllegalArgumentException(
                        "Only a cast from hand, exile or a library's top names an alternative cost");
            }
            gameService.castForAlternativeCost(gameData, request.alternativeCostId(),
                    () -> dispatch(gameData, player, request.withoutAlternativeCost()));
            return;
        }
        if (request.modalXValue() != null && !announcesModalX(gameData, player, request)) {
            throw new IllegalArgumentException("This cast can't announce X for a modal spell");
        }
        if (Boolean.TRUE.equals(request.foretell())) {
            requireNoKeyedPayments(request);
            gameService.foretellCard(gameData, player, request.cardIndex());
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && request.fromExileCardId() != null) {
            // An exile play or cast permission may cast an adventurer card as its Adventure (CR 716.3, 601.3e).
            if (Boolean.TRUE.equals(request.fromLibraryTop()) || Boolean.TRUE.equals(request.fromGraveyard())
                    || Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.alternateCost())
                    || Boolean.TRUE.equals(request.morph())) {
                throw new IllegalArgumentException("Conflicting Adventure casting source");
            }
            gameService.playCardFromExile(gameData, player, exileCast(request, true));
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && Boolean.TRUE.equals(request.fromGraveyard())) {
            requireNoKeyedPayments(request);
            gameService.playAdventureCardFromGraveyard(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), listOrEmpty(request.targetIds()), request.damageAssignments(),
                    costChoices(request));
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && !Boolean.TRUE.equals(request.fromLibraryTop())) {
            // The Adventure is announced with every other cost and choice of the cast (CR 601.2b, 716.3), an
            // alternative cost it pays included (CR 118.9): with the Adventure already named, `alternateCost` can't
            // mean "cast the other face" as it does for a request that doesn't name it.
            requireNoOptionalCostObjectsApart(request);
            castFromHand(gameData, player, request, Boolean.TRUE.equals(request.alternateCost()), true);
            return;
        }
        if (Boolean.TRUE.equals(request.fromLibraryTop())) {
            // A cast from the top of a library goes through the hand's cast pipeline, so it announces every cost and
            // choice a cast from hand does (CR 601.2b), with the counters and the sacrifice its permission's costs
            // take, and its kicker's and repeated payments' objects in payments of their own.
            gameService.playCardFromLibraryTop(gameData, player, handCastRequest(request,
                    Boolean.TRUE.equals(request.alternateCost()), Boolean.TRUE.equals(request.adventure()))
                    .pay(named(request, CostId.COUNTER_REMOVAL))
                    .pay(named(request, CostId.PERMISSION_SACRIFICE))
                    .castFaceDown(Boolean.TRUE.equals(request.morph()))
                    .libraryOwnerId(request.libraryOwnerId())
                    .costChoices(CastCostChoices.naming(List.of(request.payment(CostId.KICKER),
                            request.payment(CostId.REPEATED_COST))))
                    .build());
            return;
        }
        if (Boolean.TRUE.equals(request.flashback())) {
            gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(request.cardIndex())
                    .xValue(request.xValue()).targetId(request.targetId()).targetIds(request.targetIds())
                    .costPayments(keyedPayments(request))
                    .pay(named(request, CostId.GRAVEYARD_EXILE))
                    .chosenGraveyardType(request.chosenGraveyardType() != null
                            ? CardType.valueOf(request.chosenGraveyardType()) : null)
                    .pay(request.payment(CostId.ALTERNATIVE_COST).as(CostId.TAP))
                    .pay(request.payment(CostId.DISCARD).as(CostId.RETRACE_DISCARD))
                    .pay(named(request, CostId.SACRIFICE))
                    .pay(named(request, CostId.ADDITIONAL_COST_SACRIFICE))
                    .damageAssignments(request.damageAssignments())
                    .pay(named(request, CostId.BEHOLD_SELECTION))
                    .pay(named(request, CostId.DISCARDS))
                    .convokeCreatureIds(request.convokeCreatureIds()).costChoices(costChoices(request)).build());
            return;
        }
        if (request.fromExileCardId() != null) {
            gameService.playCardFromExile(gameData, player, exileCast(request, false));
            return;
        }
        if (Boolean.TRUE.equals(request.fromGraveyard())) {
            if (request.names(CostId.ALTERNATIVE_COST_DISCARD)) {
                // A graveyard spell cast for a discard rather than its mana cost (Dream Halls) is a cast from the
                // graveyard.
                gameService.playFlashbackSpell(gameData, player, handCastRequest(request,
                        Boolean.TRUE.equals(request.alternateCost()), false).build());
            } else {
                // Playing a land from a graveyard is a special action of its own (CR 116.2a).
                requireNoKeyedPayments(request);
                gameService.playGraveyardLand(gameData, player,
                        ownGraveyardCardId(gameData, player, request.cardIndex()), request.xValue());
            }
            return;
        }
        requireNoOptionalCostObjectsApart(request);
        // A cast forced onto its alternative cost announces every other choice with it (CR 601.2b, 118.9d), so it
        // takes the main route below; that route also casts an adventurer or Omen card's other face and plots.
        boolean alternateCost = Boolean.TRUE.equals(request.alternateCost());
        if (!alternateCost && Boolean.TRUE.equals(request.morph())) {
            requireNoKeyedPayments(request);
            gameService.playCardWithMorph(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(), listOrEmpty(request.targetIds()),
                    request.payment(CostId.DISCARD).handCardIndex());
            return;
        }
        if (!alternateCost && isPlotAlternateCast(gameData, player, request)) {
            requireNoKeyedPayments(request);
            gameService.playCardWithAlternateCost(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), request.damageAssignments(), listOrEmpty(request.targetIds()));
            return;
        }
        castFromHand(gameData, player, request,
                alternateCost || isWarpAlternateCast(gameData, player, request), false);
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
                              boolean adventure) {
        gameService.playCard(gameData, player, handCastRequest(request, forceAlternateCost, adventure).build());
    }

    /**
     * The cast {@code request} announces through the hand's cast pipeline, from hand or the top of a library: every
     * cost and choice it names (CR 601.2b), forced onto an alternative cost no other field names when
     * {@code forceAlternateCost}, and as an adventurer card's Adventure when {@code adventure} (CR 716.3).
     */
    private static CastRequest.Builder handCastRequest(PlayCardRequest request, boolean forceAlternateCost,
                                                       boolean adventure) {
        CardSubtype chosenBeholdType = request.beholdCreatureType() != null
                ? CardSubtype.valueOf(request.beholdCreatureType()) : null;
        CardSubtype chosenCreatureType = request.chosenCreatureType() != null
                ? CardSubtype.valueOf(request.chosenCreatureType()) : null;
        return CastRequest.forCard(request.cardIndex()).xValue(request.xValue())
                .targetId(request.targetId()).damageAssignments(request.damageAssignments())
                .targetIds(request.targetIds()).convokeCreatureIds(request.convokeCreatureIds())
                .phyrexianLifeCount(request.phyrexianLifeCount())
                .costPayments(request.costPayments().stream()
                        .filter(payment -> payment.costId() instanceof CostKey
                                || HAND_CAST_COSTS.contains(payment.costId())).toList())
                .pay(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE,
                        nullIfEmpty(request.payment(CostId.GRAVEYARD_EXILE).graveyardCardIndices())))
                .kicked(Boolean.TRUE.equals(request.kicked()))
                .repeatedAdditionalCosts(request.repeatedAdditionalCosts())
                .buyback(Boolean.TRUE.equals(request.buyback())).beholdChosenSubtype(chosenBeholdType)
                .chosenCreatureType(chosenCreatureType).waterbendPaid(request.waterbendPaid())
                .payLifeForAdditionalCost(request.payLifeForAdditionalCost())
                .chosenAdditionalCostObjectId(request.chosenAdditionalCostObjectId())
                .modalXValue(request.modalXValue())
                .forceAlternateCost(forceAlternateCost).giftPromised(Boolean.TRUE.equals(request.giftPromised()))
                .adventure(adventure);
    }

    /**
     * Whether the request takes a route that announces a modal spell's X ({@link PlayCardRequest#modalXValue()}):
     * the {@code playCard} call at the end of {@link #dispatch} for a cast from hand for its mana cost, and the casts
     * from a graveyard, the top of a library and exile, which carry it in their {@link CastCostChoices}, each as an
     * Adventure too. The graveyard Adventure, face-down and foretell routes leave it out, so a request naming one is
     * refused rather than cast with its X silently dropped; a forced or discard alternative cost, a plot cost and a warp cost reach a cast too, but the
     * engine checks its X only against the mode selection, so they are refused as well.
     */
    private static boolean announcesModalX(GameData gameData, Player player, PlayCardRequest request) {
        if (Boolean.TRUE.equals(request.foretell()) || Boolean.TRUE.equals(request.alternateCost())
                || Boolean.TRUE.equals(request.morph())) {
            return false;
        }
        if (Boolean.TRUE.equals(request.adventure())) {
            return !Boolean.TRUE.equals(request.fromGraveyard());
        }
        if (Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.fromLibraryTop())
                || request.fromExileCardId() != null) {
            return true;
        }
        return !isPlotAlternateCast(gameData, player, request) && !isWarpAlternateCast(gameData, player, request)
                && request.payment(CostId.ALTERNATIVE_COST_DISCARD).handCardIndex() == null;
    }

    /**
     * The cast from exile {@code request} makes, through the hand's cast pipeline as a cast from the top of a library
     * does: every cost and choice a cast from hand announces (CR 601.2b), the counters a permission's counter-removal
     * cost removes, and its kicker's and repeated payments' objects in payments of their own; as an adventurer card's
     * Adventure when {@code adventure} (CR 716.3). Forcing the alternative cost casts it for its flashforward cost.
     */
    private static CastRequest exileCast(PlayCardRequest request, boolean adventure) {
        return handCastRequest(request, false, adventure)
                .cardIndex(-1).cardId(request.fromExileCardId())
                .pay(named(request, CostId.COUNTER_REMOVAL))
                .flashforwardCast(Boolean.TRUE.equals(request.alternateCost()))
                .costChoices(CastCostChoices.naming(List.of(request.payment(CostId.KICKER),
                        request.payment(CostId.REPEATED_COST))))
                .build();
    }

    /**
     * The objects a cast from a graveyard, from exile or from the top of a library names to pay its additional costs,
     * whether it is kicked, the payments of its repeatable costs and a modal spell's X, read from the payments a cast
     * from hand names them with, so each announces an "[A] or [B]" alternative, a kicker, repeated payments and X
     * alike (CR 601.2b): the permanent of {@link CostId#SACRIFICE}, those of {@link CostId#ALTERNATIVE_COST} as the
     * ones a tap alternative taps ({@link CostId#TAP}), the graveyard cards of {@link CostId#GRAVEYARD_EXILE} and the
     * hand card of {@link CostId#DISCARD}. The objects its kicker and its repeated payments name come from payments of
     * their own.
     */
    private static CastCostChoices costChoices(PlayCardRequest request) {
        return new CastCostChoices(List.of(request.payment(CostId.SACRIFICE),
                request.payment(CostId.ALTERNATIVE_COST).as(CostId.TAP), request.payment(CostId.GRAVEYARD_EXILE),
                request.payment(CostId.DISCARD), request.payment(CostId.KICKER), request.payment(CostId.REPEATED_COST)),
                Boolean.TRUE.equals(request.payLifeForAdditionalCost()), Boolean.TRUE.equals(request.kicked()),
                listOrEmpty(request.repeatedAdditionalCosts()), request.modalXValue());
    }

    /**
     * The request's payment of {@code costId} to pass on to the cast as it names it, or {@code null} when it names
     * none, so a payment named with no object stays apart from none named ({@link CostId#GRAVEYARD_EXILE}).
     */
    private static CostPayment named(PlayCardRequest request, CostId costId) {
        return request.names(costId) ? request.payment(costId) : null;
    }

    /**
     * Refuses a cast from hand that names its kicker's or its repeated payments' objects in the payments a cast from
     * a graveyard, from exile or from the top of a library uses for them, which a cast from hand doesn't read.
     */
    private static void requireNoOptionalCostObjectsApart(PlayCardRequest request) {
        if (!request.payment(CostId.KICKER).isEmpty() || !request.payment(CostId.REPEATED_COST).isEmpty()) {
            throw new IllegalArgumentException("A cast from hand names its optional costs' objects with its other costs");
        }
    }

    /** The request's payments keyed to a cost of the spell, which every cast route passes on as they are. */
    private static List<CostPayment> keyedPayments(PlayCardRequest request) {
        return request.costPayments().stream().filter(payment -> payment.costId() instanceof CostKey).toList();
    }

    /**
     * Refuses a request whose route carries no cost payments, so a payment keyed to a cost of the spell isn't
     * dropped unchecked.
     */
    private static void requireNoKeyedPayments(PlayCardRequest request) {
        if (!keyedPayments(request).isEmpty()) {
            throw new IllegalArgumentException("This cast pays no cost " + keyedPayments(request).getFirst().costId());
        }
    }

    private static <T> List<T> listOrEmpty(List<T> list) {
        return list != null ? list : List.of();
    }

    private static <T> List<T> nullIfEmpty(List<T> list) {
        return list.isEmpty() ? null : list;
    }

    /** Whether the request names its alternative cost's objects, and names none (plot, warp). */
    private static boolean namesNoAlternativeCostObjects(PlayCardRequest request) {
        return request.names(CostId.ALTERNATIVE_COST)
                && request.payment(CostId.ALTERNATIVE_COST).permanentIds().isEmpty();
    }

    private static boolean isPlotAlternateCast(GameData gameData, Player player, PlayCardRequest request) {
        if (!namesNoAlternativeCostObjects(request) || Boolean.TRUE.equals(request.fromGraveyard())
                || request.cardIndex() < 0) {
            return false;
        }
        List<Card> hand = gameData.castingSourceCards(player.getId());
        return hand != null && request.cardIndex() < hand.size()
                && hand.get(request.cardIndex()).getKeywords().contains(Keyword.PLOT);
    }

    private static boolean isWarpAlternateCast(GameData gameData, Player player, PlayCardRequest request) {
        if (!namesNoAlternativeCostObjects(request) || Boolean.TRUE.equals(request.fromGraveyard())
                || request.cardIndex() < 0) {
            return false;
        }
        List<Card> hand = gameData.castingSourceCards(player.getId());
        return hand != null && request.cardIndex() < hand.size()
                && (hand.get(request.cardIndex()).getKeywords().contains(Keyword.WARP)
                || gameData.hasGrantedCardAbility(hand.get(request.cardIndex()).getId(), GrantedCardAbilityEffect.Ability.WARP));
    }
}
