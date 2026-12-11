package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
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
 * <p>Validation failures surface as {@link IllegalArgumentException}/{@link IllegalStateException}
 * from the engine; callers decide whether to report them to a connection (backend) or swallow
 * them as a no-op (AI).
 */
@Service
@RequiredArgsConstructor
public class PlayCardRequestDispatchService {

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
        if (request.castPermissionId() != null) {
            if (!Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.adventure())) {
                throw new IllegalArgumentException("Only a cast from a graveyard names a cast permission");
            }
            gameService.castThroughGraveyardPermission(gameData, request.castPermissionId(),
                    () -> dispatch(gameData, player, request.withoutCastPermission()));
            return;
        }
        if (request.alternativeCostId() != null) {
            if (Boolean.TRUE.equals(request.foretell()) || Boolean.TRUE.equals(request.fromLibraryTop())
                    || Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback())
                    || request.fromExileCardId() != null || Boolean.TRUE.equals(request.adventure())) {
                throw new IllegalArgumentException("Only a cast from hand names an alternative cost");
            }
            gameService.castForAlternativeCost(gameData, request.alternativeCostId(),
                    () -> dispatch(gameData, player, request.withoutAlternativeCost()));
            return;
        }
        if (request.modalXValue() != null && !isMainCastRoute(gameData, player, request)) {
            throw new IllegalArgumentException("Only a cast from hand for its mana cost announces X for a modal spell");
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
            gameService.playCardFromExile(gameData, player, request.fromExileCardId(), request.xValue(),
                    request.targetId(), listOrEmpty(request.targetIds()),
                    listOrEmpty(request.exileCounterCostPermanentIds()), listOrEmpty(request.convokeCreatureIds()),
                    listOrEmpty(request.additionalCostSacrificePermanentIds()), waterbendPaid(request),
                    costChoices(request), true);
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && Boolean.TRUE.equals(request.fromGraveyard())) {
            gameService.playAdventureCardFromGraveyard(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), listOrEmpty(request.targetIds()), request.damageAssignments(),
                    costChoices(request));
            return;
        }
        if (Boolean.TRUE.equals(request.adventure()) && !Boolean.TRUE.equals(request.fromLibraryTop())) {
            requireNoOptionalCostObjectsApart(request);
            gameService.playCardWithAdventure(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), request.damageAssignments(), listOrEmpty(request.targetIds()),
                    request.sacrificePermanentId());
            return;
        }
        if (Boolean.TRUE.equals(request.fromLibraryTop())) {
            CastCostChoices costChoices = costChoices(request);
            if (!costChoices.isEmpty() || !listOrEmpty(request.targetIds()).isEmpty()) {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId(),
                        listOrEmpty(request.targetIds()), listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()),
                        Boolean.TRUE.equals(request.morph()), Boolean.TRUE.equals(request.adventure()),
                        request.libraryOwnerId(), costChoices);
                return;
            }
            if (request.libraryOwnerId() != null) {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId(),
                        listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()),
                        Boolean.TRUE.equals(request.morph()), Boolean.TRUE.equals(request.adventure()),
                        request.libraryOwnerId());
                return;
            }
            if (Boolean.TRUE.equals(request.adventure())) {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId(),
                        listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()),
                        Boolean.TRUE.equals(request.morph()), true);
                return;
            }
            if (Boolean.TRUE.equals(request.morph())) {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId(),
                        listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()), true);
                return;
            }
            List<UUID> counterCostPermanentIds = listOrEmpty(request.exileCounterCostPermanentIds());
            List<UUID> additionalCostSacrificePermanentIds = listOrEmpty(request.additionalCostSacrificePermanentIds());
            if (counterCostPermanentIds.isEmpty() && additionalCostSacrificePermanentIds.isEmpty()) {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId());
            } else if (additionalCostSacrificePermanentIds.isEmpty()) {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId(),
                        counterCostPermanentIds);
            } else {
                gameService.playCardFromLibraryTop(gameData, player, request.xValue(), request.targetId(),
                        counterCostPermanentIds, additionalCostSacrificePermanentIds);
            }
            return;
        }
        if (Boolean.TRUE.equals(request.flashback())) {
            CardType chosenGraveyardType = request.chosenGraveyardType() != null
                    ? CardType.valueOf(request.chosenGraveyardType()) : null;
            gameService.playFlashbackSpell(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    listOrEmpty(request.targetIds()), request.exileGraveyardCardIndices(), chosenGraveyardType,
                    listOrEmpty(request.alternateCostSacrificePermanentIds()), request.discardHandCardIndex(),
                    request.sacrificePermanentId(), listOrEmpty(request.additionalCostSacrificePermanentIds()),
                    request.damageAssignments(), listOrEmpty(request.beholdPermanentIds()),
                    listOrEmpty(request.beholdHandCardIndices()),
                    nullIfEmpty(request.discardHandCardIndices()),
                    listOrEmpty(request.convokeCreatureIds()), costChoices(request));
            return;
        }
        if (request.fromExileCardId() != null) {
            boolean flashforwardCast = Boolean.TRUE.equals(request.alternateCost());
            if (flashforwardCast
                    && request.waterbendPaid() == null
                    && (request.additionalCostSacrificePermanentIds() == null
                    || request.additionalCostSacrificePermanentIds().isEmpty())
                    && (request.exileCounterCostPermanentIds() == null
                    || request.exileCounterCostPermanentIds().isEmpty())
                    && (request.convokeCreatureIds() == null || request.convokeCreatureIds().isEmpty())) {
                gameService.playCardFromExile(gameData, player, request.fromExileCardId(), request.xValue(),
                        request.targetId(), true);
                return;
            }
            CastCostChoices costChoices = costChoices(request);
            if (!costChoices.isEmpty() && !listOrEmpty(request.targetIds()).isEmpty()) {
                gameService.playCardFromExile(gameData, player, request.fromExileCardId(), request.xValue(),
                        request.targetId(), listOrEmpty(request.targetIds()),
                        listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.convokeCreatureIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()), waterbendPaid(request),
                        costChoices);
            } else if (!costChoices.isEmpty()) {
                gameService.playCardFromExile(gameData, player, request.fromExileCardId(), request.xValue(),
                        request.targetId(), listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.convokeCreatureIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()), waterbendPaid(request),
                        costChoices);
            } else if (request.waterbendPaid() != null
                    || request.additionalCostSacrificePermanentIds() != null
                    && !request.additionalCostSacrificePermanentIds().isEmpty()) {
                gameService.playCardFromExile(gameData, player, request.fromExileCardId(), request.xValue(),
                        request.targetId(), listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.convokeCreatureIds()),
                        listOrEmpty(request.additionalCostSacrificePermanentIds()), waterbendPaid(request));
            } else if (!listOrEmpty(request.targetIds()).isEmpty()) {
                gameService.playCardFromExileWithTargets(gameData, player, request.fromExileCardId(),
                        request.xValue(), request.targetId(), listOrEmpty(request.targetIds()),
                        listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.convokeCreatureIds()));
            } else {
                gameService.playCardFromExile(gameData, player, request.fromExileCardId(), request.xValue(),
                        request.targetId(), listOrEmpty(request.exileCounterCostPermanentIds()),
                        listOrEmpty(request.convokeCreatureIds()));
            }
            return;
        }
        requireNoOptionalCostObjectsApart(request);
        if (Boolean.TRUE.equals(request.alternateCost())) {
            gameService.playCardWithAlternateCost(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), request.damageAssignments(), listOrEmpty(request.targetIds()),
                    request.sacrificePermanentId());
            return;
        }
        if (Boolean.TRUE.equals(request.morph())) {
            gameService.playCardWithMorph(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(), listOrEmpty(request.targetIds()), request.discardHandCardIndex());
            return;
        }
        if (Boolean.TRUE.equals(request.adventure())) {
            gameService.playAdventureCard(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), listOrEmpty(request.targetIds()), request.damageAssignments());
            return;
        }
        if (isPlotAlternateCast(gameData, player, request)
                || isWarpAlternateCast(gameData, player, request)) {
            gameService.playCardWithAlternateCost(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), request.damageAssignments(), listOrEmpty(request.targetIds()));
            return;
        }
        CardSubtype chosenBeholdType = request.beholdCreatureType() != null
                ? CardSubtype.valueOf(request.beholdCreatureType()) : null;
        CardSubtype chosenCreatureType = request.chosenCreatureType() != null
                ? CardSubtype.valueOf(request.chosenCreatureType()) : null;
        List<UUID> casualtyCreatureIds = listOrEmpty(request.casualtyCreatureIds());
        if (!casualtyCreatureIds.isEmpty()) {
            gameService.playCardWithCasualty(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(), listOrEmpty(request.targetIds()), listOrEmpty(request.convokeCreatureIds()),
                    Boolean.TRUE.equals(request.fromGraveyard()), request.sacrificePermanentId(),
                    request.phyrexianLifeCount(), nullIfEmpty(request.alternateCostSacrificePermanentIds()),
                    nullIfEmpty(request.exileGraveyardCardIndices()),
                    Boolean.TRUE.equals(request.kicked()), request.discardHandCardIndex(),
                    nullIfEmpty(request.discardHandCardIndices()),
                    nullIfEmpty(request.imposedSacrificePermanentIds()),
                    nullIfEmpty(request.additionalCostSacrificePermanentIds()),
                    request.repeatedAdditionalCosts() != null ? request.repeatedAdditionalCosts() : List.of(),
                    Boolean.TRUE.equals(request.buyback()), request.alternativeCostDiscardHandCardIndex(),
                    request.beholdPermanentId(), request.beholdHandCardIndex(),
                    listOrEmpty(request.beholdPermanentIds()), listOrEmpty(request.beholdHandCardIndices()),
                    chosenBeholdType, casualtyCreatureIds);
            return;
        }
        if (Boolean.TRUE.equals(request.giftPromised())) {
            gameService.playCardWithGift(gameData, player, request.cardIndex(), request.xValue(),
                    request.targetId(), request.damageAssignments(), listOrEmpty(request.targetIds()), true);
            return;
        }
        // The empty-to-null normalization on the two list costs mirrors the presence checks the
        // former per-field branches keyed on, so an empty list still means "cost not used".
        if (request.alternativeCostDiscardHandCardIndex() != null) {
            gameService.playCard(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(),
                    listOrEmpty(request.targetIds()), listOrEmpty(request.convokeCreatureIds()),
                    Boolean.TRUE.equals(request.fromGraveyard()), request.sacrificePermanentId(),
                    request.phyrexianLifeCount(), nullIfEmpty(request.alternateCostSacrificePermanentIds()),
                    nullIfEmpty(request.exileGraveyardCardIndices()),
                    Boolean.TRUE.equals(request.kicked()), request.discardHandCardIndex(),
                    nullIfEmpty(request.discardHandCardIndices()),
                    nullIfEmpty(request.imposedSacrificePermanentIds()),
                    nullIfEmpty(request.additionalCostSacrificePermanentIds()),
                    request.repeatedAdditionalCosts() != null ? request.repeatedAdditionalCosts() : List.of(),
                    Boolean.TRUE.equals(request.buyback()), request.alternativeCostDiscardHandCardIndex());
            return;
        }
        if (chosenCreatureType == null) {
            gameService.playCard(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                    request.damageAssignments(),
                    listOrEmpty(request.targetIds()), listOrEmpty(request.convokeCreatureIds()),
                    Boolean.TRUE.equals(request.fromGraveyard()), request.sacrificePermanentId(),
                    request.phyrexianLifeCount(), nullIfEmpty(request.alternateCostSacrificePermanentIds()),
                    nullIfEmpty(request.exileGraveyardCardIndices()),
                    Boolean.TRUE.equals(request.kicked()), request.discardHandCardIndex(),
                    nullIfEmpty(request.discardHandCardIndices()),
                    nullIfEmpty(request.imposedSacrificePermanentIds()),
                    nullIfEmpty(request.additionalCostSacrificePermanentIds()),
                    request.repeatedAdditionalCosts() != null ? request.repeatedAdditionalCosts() : List.of(),
                    Boolean.TRUE.equals(request.buyback()),
                    request.beholdPermanentId(), request.beholdHandCardIndex(),
                    listOrEmpty(request.beholdPermanentIds()), listOrEmpty(request.beholdHandCardIndices()),
                    chosenBeholdType, null, waterbendPaid(request), request.payLifeForAdditionalCost(),
                    request.chosenAdditionalCostObjectId(), request.modalXValue());
            return;
        }
        gameService.playCard(gameData, player, request.cardIndex(), request.xValue(), request.targetId(),
                request.damageAssignments(), listOrEmpty(request.targetIds()), listOrEmpty(request.convokeCreatureIds()),
                Boolean.TRUE.equals(request.fromGraveyard()), request.sacrificePermanentId(),
                request.phyrexianLifeCount(), nullIfEmpty(request.alternateCostSacrificePermanentIds()),
                nullIfEmpty(request.exileGraveyardCardIndices()),
                Boolean.TRUE.equals(request.kicked()), request.discardHandCardIndex(),
                nullIfEmpty(request.discardHandCardIndices()), nullIfEmpty(request.imposedSacrificePermanentIds()),
                nullIfEmpty(request.additionalCostSacrificePermanentIds()),
                request.repeatedAdditionalCosts() != null ? request.repeatedAdditionalCosts() : List.of(),
                Boolean.TRUE.equals(request.buyback()), request.beholdPermanentId(), request.beholdHandCardIndex(),
                listOrEmpty(request.beholdPermanentIds()), listOrEmpty(request.beholdHandCardIndices()),
                chosenBeholdType, chosenCreatureType, waterbendPaid(request),
                request.payLifeForAdditionalCost(), request.chosenAdditionalCostObjectId(), request.modalXValue());
    }

    /**
     * Whether the request reaches one of the two {@code playCard} calls at the end of {@link #dispatch} — the only
     * route that announces a modal spell's X ({@link PlayCardRequest#modalXValue()}). Every zone, Adventure,
     * face-down and alternative-cost route above them leaves it out, so a request naming one is refused rather than
     * cast with its X silently dropped.
     */
    private static boolean isMainCastRoute(GameData gameData, Player player, PlayCardRequest request) {
        return !Boolean.TRUE.equals(request.foretell()) && !Boolean.TRUE.equals(request.adventure())
                && !Boolean.TRUE.equals(request.fromLibraryTop()) && !Boolean.TRUE.equals(request.flashback())
                && request.fromExileCardId() == null && !Boolean.TRUE.equals(request.alternateCost())
                && !Boolean.TRUE.equals(request.morph())
                && !isPlotAlternateCast(gameData, player, request) && !isWarpAlternateCast(gameData, player, request)
                && listOrEmpty(request.casualtyCreatureIds()).isEmpty()
                && !Boolean.TRUE.equals(request.giftPromised())
                && request.alternativeCostDiscardHandCardIndex() == null;
    }

    /**
     * The objects a cast from a graveyard, from exile or from the top of a library names to pay its additional costs,
     * whether it is kicked and the payments of its repeatable costs, read from the fields a cast from hand names them
     * with, so each announces an "[A] or [B]" alternative, a kicker and repeated payments alike (CR 601.2b); the
     * objects its kicker and its repeated payments name come from fields of their own.
     */
    private static CastCostChoices costChoices(PlayCardRequest request) {
        return new CastCostChoices(request.sacrificePermanentId(), request.alternateCostSacrificePermanentIds(),
                request.exileGraveyardCardIndices(), request.discardHandCardIndex(),
                Boolean.TRUE.equals(request.payLifeForAdditionalCost()), Boolean.TRUE.equals(request.kicked()),
                listOrEmpty(request.repeatedAdditionalCosts()),
                new CastCostChoices.CostObjects(request.kickerPermanentIds(),
                        request.kickerHandCardIndex() == null ? List.of() : List.of(request.kickerHandCardIndex()),
                        request.kickerGraveyardCardIndices()),
                new CastCostChoices.CostObjects(List.of(), request.repeatedCostHandCardIndices(),
                        request.repeatedCostGraveyardCardIndices()));
    }

    /**
     * Refuses a cast from hand that names its kicker's or its repeated payments' objects in the fields a cast from a
     * graveyard, from exile or from the top of a library uses for them, which a cast from hand doesn't read.
     */
    private static void requireNoOptionalCostObjectsApart(PlayCardRequest request) {
        if (!listOrEmpty(request.kickerPermanentIds()).isEmpty() || request.kickerHandCardIndex() != null
                || !listOrEmpty(request.kickerGraveyardCardIndices()).isEmpty()
                || !listOrEmpty(request.repeatedCostHandCardIndices()).isEmpty()
                || !listOrEmpty(request.repeatedCostGraveyardCardIndices()).isEmpty()) {
            throw new IllegalArgumentException("A cast from hand names its optional costs' objects with its other costs");
        }
    }

    private static <T> List<T> listOrEmpty(List<T> list) {
        return list != null ? list : List.of();
    }

    private static <T> List<T> nullIfEmpty(List<T> list) {
        return list == null || list.isEmpty() ? null : list;
    }

    private static boolean waterbendPaid(PlayCardRequest request) {
        return Boolean.TRUE.equals(request.waterbendPaid())
                || (request.waterbendPaid() == null
                && request.additionalCostSacrificePermanentIds() != null
                && !request.additionalCostSacrificePermanentIds().isEmpty());
    }

    private static boolean isPlotAlternateCast(GameData gameData, Player player, PlayCardRequest request) {
        List<UUID> alternateCostIds = request.alternateCostSacrificePermanentIds();
        if (alternateCostIds == null || !alternateCostIds.isEmpty() || Boolean.TRUE.equals(request.fromGraveyard())
                || request.cardIndex() < 0) {
            return false;
        }
        List<Card> hand = gameData.castingSourceCards(player.getId());
        return hand != null && request.cardIndex() < hand.size()
                && hand.get(request.cardIndex()).getKeywords().contains(Keyword.PLOT);
    }

    private static boolean isWarpAlternateCast(GameData gameData, Player player, PlayCardRequest request) {
        List<UUID> alternateCostIds = request.alternateCostSacrificePermanentIds();
        if (alternateCostIds == null || !alternateCostIds.isEmpty() || Boolean.TRUE.equals(request.fromGraveyard())
                || request.cardIndex() < 0) {
            return false;
        }
        List<Card> hand = gameData.castingSourceCards(player.getId());
        return hand != null && request.cardIndex() < hand.size()
                && (hand.get(request.cardIndex()).getKeywords().contains(Keyword.WARP)
                || gameData.hasGrantedCardAbility(hand.get(request.cardIndex()).getId(), GrantedCardAbilityEffect.Ability.WARP));
    }
}
