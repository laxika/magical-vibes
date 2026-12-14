package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;

/**
 * The single translation from a {@link PlayCardRequest} onto {@link GameService} cast calls,
 * shared by the backend message handler and the AI's action adapter. Every request field is
 * consumed here exactly once — when a field is added to {@link PlayCardRequest}, this is the
 * only place that must learn about it. (Two hand-maintained copies of this dispatch previously
 * drifted apart twice: an AI chain missing {@code discardHandCardIndex}, then a flashback
 * branch missing tap/retrace payments.)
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
            if (!Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.adventure())) {
                throw new IllegalArgumentException("Only a cast from a graveyard names a cast permission");
            }
            gameService.castThroughGraveyardPermission(gameData, request.castPermissionId(),
                    () -> dispatch(gameData, player, request.withoutCastPermission()));
            return;
        }
        if (request.alternativeCostId() != null) {
            // Naming the mana cost declines a free cast, which a cast from exile or the top of a library may be
            // offered too (CR 118.9, 601.2b); a graveyard cast pays its own permission's cost. An Adventure cast from
            // hand may pay an alternative cost the Adventure has (CR 716.3a, 118.9).
            boolean namesManaCost = HandAlternativeCost.MANA_COST_ID.equals(request.alternativeCostId());
            if (Boolean.TRUE.equals(request.foretell())
                    || Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback())
                    || !namesManaCost && (Boolean.TRUE.equals(request.fromLibraryTop())
                    || request.fromExileCardId() != null)) {
                throw new IllegalArgumentException("Only a cast from hand names an alternative cost");
            }
            gameService.castForAlternativeCost(gameData, request.alternativeCostId(),
                    () -> dispatch(gameData, player, request.withoutAlternativeCost()));
            return;
        }
        if (request.modalXValue() != null && !announcesModalX(gameData, player, request)) {
            throw new IllegalArgumentException("This cast can't announce X for a modal spell");
        }
        if (Boolean.TRUE.equals(request.foretell())) {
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
            gameService.playCardFromExile(gameData, player, CastRequest.forCard(request.fromExileCardId())
                    .xValue(request.xValue()).targetId(request.targetId()).targetIds(request.targetIds())
                    .pay(named(request, CostId.COUNTER_REMOVAL))
                    .convokeCreatureIds(request.convokeCreatureIds())
                    .pay(named(request, CostId.ADDITIONAL_COST_SACRIFICE))
                    .waterbendPaid(request.waterbendPaid()).costChoices(costChoices(request)).adventure(true).build());
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && Boolean.TRUE.equals(request.fromGraveyard())) {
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
            gameService.playCardFromLibraryTop(gameData, player, CastRequest.builder().xValue(request.xValue())
                    .targetId(request.targetId()).targetIds(request.targetIds())
                    .pay(named(request, CostId.COUNTER_REMOVAL))
                    .pay(named(request, CostId.ADDITIONAL_COST_SACRIFICE))
                    .castFaceDown(Boolean.TRUE.equals(request.morph()))
                    .adventure(Boolean.TRUE.equals(request.adventure())).libraryOwnerId(request.libraryOwnerId())
                    .costChoices(costChoices(request)).build());
            return;
        }
        if (Boolean.TRUE.equals(request.flashback())) {
            gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(request.cardIndex())
                    .xValue(request.xValue()).targetId(request.targetId()).targetIds(request.targetIds())
                    .pay(named(request, CostId.GRAVEYARD_EXILE))
                    .chosenGraveyardType(request.chosenGraveyardType() != null
                            ? CardType.valueOf(request.chosenGraveyardType()) : null)
                    .pay(CostPayment.permanents(CostId.TAP, request.payment(CostId.ALTERNATIVE_COST).permanentIds()))
                    .pay(CostPayment.handCard(CostId.RETRACE_DISCARD, request.payment(CostId.DISCARD).handCardIndex()))
                    .pay(named(request, CostId.SACRIFICE))
                    .pay(named(request, CostId.ADDITIONAL_COST_SACRIFICE))
                    .damageAssignments(request.damageAssignments())
                    .pay(named(request, CostId.BEHOLD_SELECTION))
                    .pay(named(request, CostId.DISCARDS))
                    .convokeCreatureIds(request.convokeCreatureIds()).costChoices(costChoices(request)).build());
            return;
        }
        if (request.fromExileCardId() != null) {
            gameService.playCardFromExile(gameData, player, exileCast(request));
            return;
        }
        requireNoOptionalCostObjectsApart(request);
        // A cast forced onto its alternative cost announces every other choice with it (CR 601.2b, 118.9d), so it
        // takes the main route below; that route also casts an adventurer or Omen card's other face and plots.
        boolean alternateCost = Boolean.TRUE.equals(request.alternateCost());
        if (!alternateCost && Boolean.TRUE.equals(request.morph())) {
            gameService.playCardWithMorph(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(), listOrEmpty(request.targetIds()),
                    request.payment(CostId.DISCARD).handCardIndex());
            return;
        }
        if (!alternateCost && isPlotAlternateCast(gameData, player, request)) {
            gameService.playCardWithAlternateCost(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), request.damageAssignments(), listOrEmpty(request.targetIds()));
            return;
        }
        castFromHand(gameData, player, request,
                alternateCost || isWarpAlternateCast(gameData, player, request), false);
    }

    /**
     * Casts from hand (or the command zone, or another player's hand) through the fullest {@code playCard}, with
     * every cost and choice the request announces (CR 601.2b): for an alternative cost no other field names when
     * {@code forceAlternateCost}, and as an adventurer card's Adventure when {@code adventure} (CR 716.3).
     */
    private void castFromHand(GameData gameData, Player player, PlayCardRequest request, boolean forceAlternateCost,
                              boolean adventure) {
        CardSubtype chosenBeholdType = request.beholdCreatureType() != null
                ? CardSubtype.valueOf(request.beholdCreatureType()) : null;
        CardSubtype chosenCreatureType = request.chosenCreatureType() != null
                ? CardSubtype.valueOf(request.chosenCreatureType()) : null;
        gameService.playCard(gameData, player, CastRequest.forCard(request.cardIndex()).xValue(request.xValue())
                .targetId(request.targetId()).damageAssignments(request.damageAssignments())
                .targetIds(request.targetIds()).convokeCreatureIds(request.convokeCreatureIds())
                .fromGraveyard(Boolean.TRUE.equals(request.fromGraveyard()))
                .phyrexianLifeCount(request.phyrexianLifeCount())
                .costPayments(request.costPayments().stream()
                        .filter(payment -> HAND_CAST_COSTS.contains(payment.costId())).toList())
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
                .adventure(adventure).build());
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
     * The cast from exile {@code request} makes. A flashforward cast naming no other cost announces only its X and
     * target. Any other announces its counter-removal cost and convoke; with cost choices also its targets and those
     * choices; with cost choices, a waterbend answer or permanents for its additional cost also those permanents and
     * the answer, and otherwise its targets.
     */
    private static CastRequest exileCast(PlayCardRequest request) {
        CastRequest.Builder cast = CastRequest.forCard(request.fromExileCardId()).xValue(request.xValue())
                .targetId(request.targetId());
        boolean flashforwardCast = Boolean.TRUE.equals(request.alternateCost());
        if (flashforwardCast && request.waterbendPaid() == null
                && request.payment(CostId.ADDITIONAL_COST_SACRIFICE).permanentIds().isEmpty()
                && request.payment(CostId.COUNTER_REMOVAL).permanentIds().isEmpty()
                && listOrEmpty(request.convokeCreatureIds()).isEmpty()) {
            return cast.flashforwardCast(true).build();
        }
        cast.pay(named(request, CostId.COUNTER_REMOVAL)).convokeCreatureIds(request.convokeCreatureIds());
        CastCostChoices costChoices = costChoices(request);
        if (!costChoices.isEmpty()) {
            cast.targetIds(request.targetIds()).costChoices(costChoices);
        }
        if (!costChoices.isEmpty() || request.waterbendPaid() != null
                || !request.payment(CostId.ADDITIONAL_COST_SACRIFICE).permanentIds().isEmpty()) {
            return cast.pay(named(request, CostId.ADDITIONAL_COST_SACRIFICE))
                    .waterbendPaid(request.waterbendPaid()).build();
        }
        return cast.targetIds(request.targetIds()).build();
    }

    /**
     * The objects a cast from a graveyard, from exile or from the top of a library names to pay its additional costs,
     * whether it is kicked, the payments of its repeatable costs and a modal spell's X, read from the payments a cast
     * from hand names them with, so each announces an "[A] or [B]" alternative, a kicker, repeated payments and X
     * alike (CR 601.2b): the permanent of {@link CostId#SACRIFICE}, those of {@link CostId#ALTERNATIVE_COST} as the
     * ones a tap alternative taps ({@link CostId#TAP}), the graveyard cards of {@link CostId#GRAVEYARD_EXILE} and the
     * hand card of {@link CostId#DISCARD}. The objects its kicker and its repeated payments name come from payments of
     * their own, a repeated payment's hand and graveyard cards alone.
     */
    private static CastCostChoices costChoices(PlayCardRequest request) {
        CostPayment repeated = request.payment(CostId.REPEATED_COST);
        return new CastCostChoices(List.of(
                CostPayment.permanents(CostId.SACRIFICE, nullableList(request.payment(CostId.SACRIFICE).permanentId())),
                CostPayment.permanents(CostId.TAP, request.payment(CostId.ALTERNATIVE_COST).permanentIds()),
                CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE,
                        request.payment(CostId.GRAVEYARD_EXILE).graveyardCardIndices()),
                CostPayment.handCards(CostId.DISCARD, nullableList(request.payment(CostId.DISCARD).handCardIndex())),
                request.payment(CostId.KICKER),
                CostPayment.of(CostId.REPEATED_COST, List.of(), repeated.handCardIndices(),
                        repeated.graveyardCardIndices())),
                Boolean.TRUE.equals(request.payLifeForAdditionalCost()), Boolean.TRUE.equals(request.kicked()),
                listOrEmpty(request.repeatedAdditionalCosts()), request.modalXValue(), null);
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

    private static <T> List<T> listOrEmpty(List<T> list) {
        return list != null ? list : List.of();
    }

    private static <T> List<T> nullIfEmpty(List<T> list) {
        return list.isEmpty() ? null : list;
    }

    private static <T> List<T> nullableList(T value) {
        return value == null ? List.of() : List.of(value);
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
