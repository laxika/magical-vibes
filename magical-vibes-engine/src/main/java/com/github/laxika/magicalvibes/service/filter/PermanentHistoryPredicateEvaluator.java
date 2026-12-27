package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentActivatedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedDuringControllersLastTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedOrBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedOrWasBlockedBySubtypeThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedOrWasBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastBySourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastForWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledContinuouslySinceBeginningOfTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCrewedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCrewedThisTurnBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageThisTurnBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToAnythingThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToSourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtExcessDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtNoncombatDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnlistedCreatureThisCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisOrLastTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredOrCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentFoughtThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHistoryPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPutOntoBattlefieldBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentReturnedWhenSourceLeftPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTappedForSourceAbilitiesThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentThatSaddledSourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTurnedFaceUpThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentWasCastPredicate;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentHistoryPredicate}, about what it did or how it entered. */
@RequiredArgsConstructor
final class PermanentHistoryPredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;

    boolean matches(Permanent permanent, PermanentHistoryPredicate predicate, FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentActivatedThisTurnPredicate ignored ->
                    gameData != null && ActivationHistory.activations(gameData.turnHistory())
                            .anyMatch(ActivationHistory.ofPermanent(permanent.getId()));
            case PermanentAttackedDuringControllersLastTurnPredicate ignored ->
                    attackedDuringControllersLastTurn(gameData, permanent);
            case PermanentAttackedThisTurnPredicate ignored ->
                    gameData != null && AttackHistory.creatureAttacked(gameData.turnHistory(), permanent.getId());
            case PermanentEnlistedCreatureThisCombatPredicate ignored ->
                    gameData != null && CombatHistory.enlisted(gameData.turnHistory(), permanent.getId());
            case PermanentAttackedOrBlockedThisTurnPredicate ignored ->
                    gameData != null && (AttackHistory.creatureAttacked(gameData.turnHistory(), permanent.getId())
                            || BlockHistory.blocked(gameData.turnHistory(), permanent.getId()));
            case PermanentBlockedOrWasBlockedThisTurnPredicate ignored ->
                    gameData != null && BlockHistory.blockedOrWasBlocked(gameData.turnHistory(), permanent.getId());
            case PermanentBlockedThisTurnPredicate ignored ->
                    gameData != null && BlockHistory.blocked(gameData.turnHistory(), permanent.getId());
            case PermanentBlockedOrWasBlockedBySubtypeThisTurnPredicate p -> {
                if (gameData == null) {
                    yield false;
                }
                yield BlockHistory.blockedOrWasBlockedBy(gameData.turnHistory(), permanent.getId(),
                        opponent -> opponent.hasSubtype(p.subtype()));
            }
            case PermanentPutOntoBattlefieldBySourcePredicate ignored -> {
                UUID sourceId = filterContext == null ? null : filterContext.sourcePermanentId() != null
                        ? filterContext.sourcePermanentId()
                        : filterContext.sourcePermanentSnapshot() == null
                        ? null : filterContext.sourcePermanentSnapshot().getId();
                yield sourceId != null && sourceId.equals(permanent.getPutOntoBattlefieldWithAbilitySourcePermanentId());
            }
            case PermanentTappedForSourceAbilitiesThisTurnPredicate ignored -> {
                UUID sourceId = sourcePermanentId(filterContext);
                yield gameData != null && sourceId != null
                        && ActivationHistory.permanentsTappedFor(gameData.turnHistory(), sourceId)
                        .contains(permanent.getId());
            }
            case PermanentCreatedBySourcePredicate ignored -> gameData != null && filterContext != null
                    && filterContext.sourcePermanentId() != null
                    && gameData.sourceCreatedTokens.getOrDefault(filterContext.sourcePermanentId(), java.util.Set.of())
                    .contains(permanent.getId());
            case PermanentControlledContinuouslySinceBeginningOfTurnPredicate ignored ->
                    !permanent.isSummoningSick();
            case PermanentEnteredBattlefieldThisTurnPredicate enteredPredicate ->
                    enteredBattlefieldThisTurn(gameData, permanent,
                            enteredPredicate.underSourceControllersControl() ? sourceControllerId : null);
            case PermanentTurnedFaceUpThisTurnPredicate ignored ->
                    gameData != null
                            && PermanentStatusHistory.turnedFaceUp(gameData.turnHistory(), permanent.getId());
            case PermanentCrewedThisTurnBySourcePredicate ignored -> gameData != null && filterContext != null
                    && filterContext.sourcePermanentId() != null
                    && CrewHistory.creaturesThatCrewed(gameData.turnHistory(), permanent.getId())
                    .contains(filterContext.sourcePermanentId());
            case PermanentCrewedBySourceThisTurnPredicate ignored -> {
                UUID vehicleId = sourcePermanentId(filterContext);
                yield gameData != null && vehicleId != null
                        && CrewHistory.creaturesThatCrewed(gameData.turnHistory(), vehicleId).contains(permanent.getId());
            }
            case PermanentEnteredBattlefieldThisOrLastTurnPredicate ignored -> {
                if (gameData == null || !gameData.pastTurns.hasTurnOf(sourceControllerId)) {
                    yield false;
                }
                yield EntryHistory.permanentEntered(gameData.turnHistory(), permanent)
                        || gameData.pastTurns.afterLastTurnOf(sourceControllerId).stream()
                        .anyMatch(turn -> EntryHistory.permanentEntered(turn, permanent));
            }
            case PermanentFoughtThisTurnPredicate ignored ->
                    gameData != null
                            && gameQueryService.isCreature(gameData, permanent)
                            && KeywordActionHistory.fought(gameData.turnHistory(), permanent.getId());
            case PermanentCastFromZonePredicate castFrom -> permanent.wasCastFrom(castFrom.zone());
            case PermanentEnteredOrCastFromZonePredicate cameFrom -> (cameFrom.zone() == Zone.GRAVEYARD
                    ? permanent.getEnteredFromGraveyardOwnerId() != null
                    : permanent.getEnteredFromZone() == cameFrom.zone())
                    || (permanent.isCast() && permanent.wasCastFrom(cameFrom.zone()));
            case PermanentReturnedWhenSourceLeftPredicate returned ->
                    returned.sourcePermanentId().equals(permanent.getReturnedWhenSourceLeftId());
            case PermanentWasCastPredicate ignored -> permanent.isCast();
            case PermanentCastBySourceControllerThisTurnPredicate ignored -> {
                // "Target creature you cast this turn" — identity match against the spells the
                // source's controller cast this turn, so tokens and non-cast arrivals never match.
                if (gameData == null || sourceControllerId == null || !permanent.isCast()
                        || !sourceControllerId.equals(permanent.getCastControllerId())) {
                    yield false;
                }
                UUID cardId = permanent.getCard().getId();
                yield gameData.getSpellsCastThisTurn(sourceControllerId).stream()
                        .anyMatch(cast -> cast.getId().equals(cardId));
            }
            case PermanentCastForWarpCostPredicate ignored -> permanent.isCastWithWarp();
            case PermanentBlockedBySourceThisTurnPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID sourcePermanentId = filterContext != null ? filterContext.sourcePermanentId() : null;
                if (sourcePermanentId == null && filterContext != null
                        && filterContext.sourcePermanentSnapshot() != null) {
                    sourcePermanentId = filterContext.sourcePermanentSnapshot().getId();
                }
                if (sourcePermanentId == null && sourceCardId != null) {
                    Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                    if (sourcePermanent != null) {
                        sourcePermanentId = sourcePermanent.getId();
                    }
                }
                yield sourcePermanentId != null
                        && BlockHistory.wasBlocked(gameData.turnHistory(), permanent.getId())
                        && BlockHistory.combatOpponents(gameData.turnHistory(), permanent.getId())
                                .contains(sourcePermanentId);
            }
            case PermanentThatSaddledSourceThisTurnPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID sourcePermanentId = filterContext != null ? filterContext.sourcePermanentId() : null;
                if (sourcePermanentId == null && filterContext != null
                        && filterContext.sourcePermanentSnapshot() != null) {
                    sourcePermanentId = filterContext.sourcePermanentSnapshot().getId();
                }
                if (sourcePermanentId == null && sourceCardId != null) {
                    Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                    if (sourcePermanent != null) {
                        sourcePermanentId = sourcePermanent.getId();
                    }
                }
                yield sourcePermanentId != null
                        && CrewHistory.creaturesThatSaddled(gameData.turnHistory(), sourcePermanentId)
                                .contains(permanent.getId());
            }
            case PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate receivedPredicate ->
                    receivedPlusOneCountersThisTurn(gameData, permanent, receivedPredicate,
                            filterContext == null ? null : filterContext.sourceControllerId());
            case PermanentDealtDamageThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(),
                            DamageHistory.toPermanent(permanent.getId()));
            case PermanentDealtDamageThisTurnBySourcePredicate bySource -> gameData != null
                    && DamageHistory.any(gameData.turnHistory(), DamageHistory.toPermanent(permanent.getId())
                    .and(DamageHistory.by(bySource.sourceId())));
            case PermanentDealtDamageToSourceThisTurnPredicate ignored -> {
                Permanent damagedSource = sourceAsItLastExisted(filterContext);
                yield damagedSource != null
                        && gameData != null && DamageHistory.any(gameData.turnHistory(),
                        DamageHistory.toPermanent(damagedSource.getId()).and(DamageHistory.by(permanent.getId())));
            }
            case PermanentDealtExcessDamageThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(),
                            DamageHistory.toPermanent(permanent.getId()).and(DamageHistory.toCreature())
                                    .and(DamageHistory.excess()));
            case PermanentDealtNoncombatDamageThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(),
                            DamageHistory.toPermanent(permanent.getId()).and(DamageHistory.noncombat()));
            case PermanentDealtDamageToAnythingThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.by(permanent.getId()));
            case PermanentDealtCombatDamageToPlayerThisCombatPredicate ignored ->
                    gameData != null
                            && !CombatHistory.playersDealtCombatDamageBy(gameData.turnHistory(), permanent.getId()).isEmpty();
            case PermanentDealtCombatDamageToPlayerThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                            .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toAnyPlayer()));
            case PermanentDealtCombatDamageToSourceControllerThisTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                yield DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toPlayer(sourceControllerId)));
            }
            case PermanentDealtDamageToSourceControllerThisTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                yield DamageHistory.any(gameData.turnHistory(), DamageHistory.by(permanent.getId())
                        .and(DamageHistory.toPlayer(sourceControllerId)));
            }
            case PermanentAttackedSourceControllerThisTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                yield AttackHistory.attackedPlayer(gameData.turnHistory(), permanent.getId(), sourceControllerId);
            }
        };
    }

    boolean receivedPlusOneCountersThisTurn(GameData gameData, Permanent permanent,
    PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate predicate, UUID controllerId) {
        if (gameData == null) return false;
        if (!predicate.byController()) {
            return CounterHistory.plusOneCountersPutOn(gameData.turnHistory(), permanent.getId());
        }
        UUID placingPlayerId = controllerId != null ? controllerId
                : gameQueryService.findPermanentController(gameData, permanent.getId());
        return CounterHistory.putPlusOneCountersOn(gameData.turnHistory(), placingPlayerId, permanent.getId());
    }

    static boolean enteredBattlefieldThisTurn(GameData gameData, Permanent permanent,
                                              UUID enteredUnderControlOf) {
        if (gameData == null) {
            return false;
        }
        TurnHistory history = gameData.turnHistory();
        return enteredUnderControlOf == null ? EntryHistory.permanentEntered(history, permanent)
                : EntryHistory.permanentEnteredUnder(history, permanent, enteredUnderControlOf);
    }

    boolean attackedDuringControllersLastTurn(GameData gameData, Permanent permanent) {
        return gameData != null && AttackHistory.creatureAttacked(gameData.pastTurns.lastTurnOf(
                gameQueryService.findPermanentController(gameData, permanent.getId())), permanent.getId());
    }

    /** The source permanent's id, on the battlefield or as it last existed, or {@code null} when {@code context} has none. */
    static UUID sourcePermanentId(FilterContext context) {
        if (context == null || context.sourcePermanentId() != null) {
            return context == null ? null : context.sourcePermanentId();
        }
        return context.sourcePermanentSnapshot() == null ? null : context.sourcePermanentSnapshot().getId();
    }

    /**
     * The source permanent a filter is judged against: as a death trigger's dying source last existed (its triggering
     * permanent, CR 603.10a), else as it is on the battlefield, else as it last existed there (CR 608.2h).
     */
    private Permanent sourceAsItLastExisted(FilterContext filterContext) {
        if (filterContext == null) {
            return null;
        }
        Permanent triggering = filterContext.triggeringPermanentSnapshot();
        UUID sourceId = filterContext.sourcePermanentId();
        if (triggering != null && (sourceId == null || sourceId.equals(triggering.getId()))) {
            return triggering;
        }
        Permanent live = sourceId == null || filterContext.gameData() == null
                ? null : gameQueryService.findPermanentById(filterContext.gameData(), sourceId);
        return live != null ? live : filterContext.sourcePermanentSnapshot();
    }
}
