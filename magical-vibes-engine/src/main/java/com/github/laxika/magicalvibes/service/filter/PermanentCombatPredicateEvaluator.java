package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMoreLifeThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksWhileSourceControllerHasMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockingSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentInCombatWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingAlonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOrBlockingAlonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingRememberedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSameTargetAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSourceControllerOrPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentCombatPredicate}, about what it does in combat now. */
@RequiredArgsConstructor
final class PermanentCombatPredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;

    boolean matches(Permanent permanent, PermanentCombatPredicate predicate, FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentIsAttackingPredicate ignored ->
                    permanent.isAttacking();
            case PermanentIsAttackingAlonePredicate ignored ->
                    isAttackingAlone(gameData, permanent);
            case PermanentIsAttackingOrBlockingAlonePredicate ignored ->
                    isAttackingOrBlockingAlone(gameData, permanent);
            case PermanentIsAttackingEnchantedPlayerPredicate ignored -> {
                UUID enchantedPlayerId = sourceAttachedPlayerId(filterContext);
                yield permanent.isAttacking() && enchantedPlayerId != null
                        && enchantedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingRememberedPlayerPredicate ignored -> {
                Permanent source = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (source == null && gameData != null && filterContext != null
                        && filterContext.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                UUID rememberedPlayerId = source == null ? null
                        : PredicateEvaluationService.sourceChoices(source, filterContext).player();
                yield permanent.isAttacking() && rememberedPlayerId != null
                        && rememberedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingDefendingPlayerPredicate ignored ->
                    permanent.isAttacking() && filterContext != null
                            && filterContext.defendingPlayerId() != null
                            && filterContext.defendingPlayerId().equals(permanent.getAttackTarget());
            case PermanentIsAttackingMonarchPredicate ignored ->
                    permanent.isAttacking() && gameData != null
                            && gameData.monarchPlayerId != null
                            && gameData.monarchPlayerId.equals(permanent.getAttackTarget())
                            && gameData.playerIds.contains(permanent.getAttackTarget());
            case PermanentAttacksPlayerWithMostLifePredicate ignored ->
                    attacksPlayerWithMostLife(gameData, permanent);
            case PermanentAttacksWhileSourceControllerHasMostLifePredicate ignored ->
                    attacksWhileSourceControllerHasMostLife(gameData, permanent, sourceControllerId);
            case PermanentAttacksPlayerWithMoreLifeThanControllerPredicate ignored ->
                    attacksPlayerWithMoreLifeThanController(gameData, permanent);
            case PermanentIsAttackingSameTargetAsSourcePredicate ignored ->
                    attacksSameTargetAsSource(gameData, permanent, filterContext);
            case PermanentIsAttackingOpponentOfSourceControllerPredicate ignored ->
                    permanent.isAttacking() && sourceControllerId != null && gameData != null
                            && gameData.playerIds.contains(permanent.getAttackTarget())
                            && !sourceControllerId.equals(permanent.getAttackTarget());
            case PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate ignored -> {
                if (!permanent.isAttacking() || sourceControllerId == null || gameData == null) {
                    yield false;
                }
                UUID attackTargetId = permanent.getAttackTarget();
                if (attackTargetId == null) {
                    yield false;
                }
                if (gameData.playerIds.contains(attackTargetId)) {
                    yield !sourceControllerId.equals(attackTargetId);
                }
                Permanent attackTarget = gameQueryService.findPermanentById(gameData, attackTargetId);
                UUID attackTargetControllerId = attackTarget == null
                        ? null
                        : gameQueryService.findPermanentController(gameData, attackTarget.getId());
                yield attackTarget != null
                        && gameQueryService.isPlaneswalker(gameData, attackTarget)
                        && attackTargetControllerId != null
                        && !sourceControllerId.equals(attackTargetControllerId);
            }
            case PermanentIsAttackingSourceControllerPredicate ignored ->
                    permanent.isAttacking() && sourceControllerId != null
                            && sourceControllerId.equals(permanent.getAttackTarget());
            case PermanentIsAttackingSourceControllerOrPlaneswalkerPredicate ignored ->
                    isAttackingSourceControllerOrPlaneswalker(gameData, permanent, sourceControllerId);
            case PermanentIsBlockingPredicate ignored ->
                    permanent.isBlocking();
            case PermanentIsBlockedPredicate ignored ->
                    gameData != null && permanent.isAttacking() && isBlocked(gameData, permanent);
            case PermanentIsUnblockedAttackingPredicate ignored ->
                    // "Unblocked" only after blockers are declared (Gatherer: Gossamer Chains).
                    gameData != null
                            && gameData.currentStep != null
                            && !gameData.currentStep.isBeforeBlockersDeclared()
                            && permanent.isAttacking()
                            && !isBlocked(gameData, permanent);
            case PermanentBlockedBySourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // CR 608.2b: once the source has left the battlefield (e.g. sacrificed to pay the
                // ability's cost), its last known information answers "creature it's blocking".
                Permanent sourcePermanent = combatSource(gameData, sourceCardId, filterContext);
                yield sourcePermanent != null
                        && sourcePermanent.isBlocking()
                        && sourcePermanent.getBlockingTargetIds().contains(permanent.getId());
            }
            case PermanentBlockingSourcePredicate blockingPredicate
                    when blockingPredicate.blocked() instanceof com.github.laxika.magicalvibes.model.effect.PermanentSubject.Triggering -> {
                // "A creature that's blocking it": the permanent the trigger event was about, as it is now or as it
                // last existed (CR 608.2h).
                UUID blockedId = filterContext == null ? null : filterContext.triggeringPermanentId();
                if (blockedId == null && filterContext != null && filterContext.triggeringPermanentSnapshot() != null) {
                    blockedId = filterContext.triggeringPermanentSnapshot().getId();
                }
                yield blockedId != null && permanent.isBlocking() && permanent.getBlockingTargetIds().contains(blockedId);
            }
            case PermanentBlockingSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // CR 608.2b: once the source has left the battlefield (e.g. sacrificed to pay the
                // ability's cost), its last known information answers "creature blocking it".
                Permanent sourcePermanent = combatSource(gameData, sourceCardId, filterContext);
                if (sourcePermanent == null) {
                    yield false;
                }
                // On an attached Aura or Equipment the ability speaks about the attached creature
                // ("creatures blocking enchanted/equipped creature"): the attachment is never blocked itself.
                UUID blockedId = sourcePermanent.isAttached()
                        && (sourcePermanent.getCard().isAura()
                        || sourcePermanent.getCard().getSubtypes().contains(CardSubtype.EQUIPMENT))
                        ? sourcePermanent.getAttachedTo()
                        : sourcePermanent.getId();
                yield permanent.isBlocking()
                        && permanent.getBlockingTargetIds().contains(blockedId);
            }
            case PermanentInCombatWithSourcePredicate combatWithSource -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = combatSource(gameData, sourceCardId, filterContext);
                if (sourcePermanent == null) {
                    yield false;
                }
                if (gameQueryService.findPermanentById(gameData, sourcePermanent.getId()) != null) {
                    yield areBlockingOrBlocked(permanent, sourcePermanent);
                }
                if (filterContext.activatedAbilitySource() && !combatWithSource.lastKnownCombatForActivatedAbility()) {
                    yield false;
                }
                // The creatures it was blocking or blocked by as it last existed (CR 608.2h), a target among them only
                // while it's still in combat (CR 506.4, 608.2b).
                yield sourcePermanent.getLastKnownCombatOpponentIds() != null
                        && sourcePermanent.getLastKnownCombatOpponentIds().contains(permanent.getId())
                        && (!filterContext.activatedAbilitySource() || permanent.isAttacking() || permanent.isBlocking());
            }
        };
    }

    private boolean attacksPlayerWithMostLife(GameData gameData, Permanent permanent) {
        if (gameData == null || !permanent.isAttacking()
                || !gameData.playerIds.contains(permanent.getAttackTarget())) {
            return false;
        }
        int attackedPlayerLife = gameData.getLife(permanent.getAttackTarget());
        return gameData.orderedPlayerIds.stream()
                .allMatch(playerId -> attackedPlayerLife >= gameData.getLife(playerId));
    }

    private boolean attacksWhileSourceControllerHasMostLife(GameData gameData, Permanent permanent,
                                                             UUID sourceControllerId) {
        if (gameData == null || sourceControllerId == null || !permanent.isAttacking()) {
            return false;
        }
        int controllerLife = gameData.getLife(sourceControllerId);
        return gameData.orderedPlayerIds.stream()
                .allMatch(playerId -> controllerLife >= gameData.getLife(playerId));
    }

    private boolean attacksPlayerWithMoreLifeThanController(GameData gameData, Permanent permanent) {
        if (gameData == null || !permanent.isAttacking()
                || !gameData.playerIds.contains(permanent.getAttackTarget())) {
            return false;
        }
        UUID controllerId = gameData.findControllerOf(permanent);
        return controllerId != null
                && gameData.getLife(permanent.getAttackTarget()) > gameData.getLife(controllerId);
    }

    private boolean attacksSameTargetAsSource(GameData gameData, Permanent permanent,
                                               FilterContext filterContext) {
        if (gameData == null || filterContext == null || !permanent.isAttacking()
                || permanent.getAttackTarget() == null) {
            return false;
        }
        Permanent source = filterContext.sourcePermanentSnapshot();
        if (source == null && filterContext.sourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
        }
        return source != null && source.getAttackTarget() != null
                && source.getAttackTarget().equals(permanent.getAttackTarget());
    }

    /** Whether one of the two creatures is blocking the other. */
    static boolean areBlockingOrBlocked(Permanent first, Permanent second) {
        return first.isBlocking() && first.getBlockingTargetIds().contains(second.getId())
                || second.isBlocking() && second.getBlockingTargetIds().contains(first.getId());
    }

    UUID sourceAttachedPlayerId(FilterContext context) {
        if (context == null || context.gameData() == null) {
            return null;
        }
        Permanent source = context.sourcePermanentSnapshot();
        if (source == null && context.sourceCardId() != null) {
            source = predicates.findPermanentByOriginalCardId(context.gameData(), context.sourceCardId());
        }
        if (source == null || !source.isAttached() || source.getAttachedTo() == null) {
            return null;
        }
        return context.gameData().playerIds.contains(source.getAttachedTo())
                ? source.getAttachedTo() : null;
    }

    /** An attacking creature is blocked if any permanent references its id as a blocking target. */
    boolean isBlocked(GameData gameData, Permanent attacker) {
        if (attacker.isBlockedWithoutBlockers()) {
            return true;
        }
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent blocker : battlefield) {
                if (blocker.isBlocking() && blocker.getBlockingTargetIds().contains(attacker.getId())) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean isAttackingAlone(GameData gameData, Permanent permanent) {
        if (gameData == null || !permanent.isAttacking()) {
            return false;
        }
        Set<UUID> attackingPermanentIds = new HashSet<>();
        attackingPermanentIds.add(permanent.getId());
        gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(Permanent::isAttacking)
                .map(Permanent::getId)
                .forEach(attackingPermanentIds::add);
        gameData.leavingTogether.values().stream()
                .map(DepartureSnapshot::permanent)
                .filter(Permanent::isAttacking)
                .map(Permanent::getId)
                .forEach(attackingPermanentIds::add);
        return attackingPermanentIds.size() == 1;
    }

    boolean isAttackingOrBlockingAlone(GameData gameData, Permanent permanent) {
        if (isAttackingAlone(gameData, permanent)) {
            return true;
        }
        if (gameData == null || !permanent.isBlocking()) {
            return false;
        }

        Set<UUID> blockingPermanentIds = new HashSet<>();
        blockingPermanentIds.add(permanent.getId());
        gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(Permanent::isBlocking)
                .map(Permanent::getId)
                .forEach(blockingPermanentIds::add);
        gameData.leavingTogether.values().stream()
                .map(DepartureSnapshot::permanent)
                .filter(Permanent::isBlocking)
                .map(Permanent::getId)
                .forEach(blockingPermanentIds::add);
        return blockingPermanentIds.size() == 1;
    }

    private boolean isAttackingSourceControllerOrPlaneswalker(GameData gameData, Permanent attacker,
                                                               UUID sourceControllerId) {
        if (gameData == null || sourceControllerId == null || !attacker.isAttacking()) {
            return false;
        }
        UUID attackTargetId = attacker.getAttackTarget();
        if (sourceControllerId.equals(attackTargetId)) {
            return true;
        }
        if (attackTargetId == null || gameData.playerIds.contains(attackTargetId)) {
            return false;
        }
        Permanent attackTarget = gameQueryService.findPermanentById(gameData, attackTargetId);
        return attackTarget != null
                && sourceControllerId.equals(gameData.findControllerOf(attackTarget))
                && gameQueryService.isPlaneswalker(gameData, attackTarget);
    }

    /**
     * The source whose blocks a combat predicate asks about: the permanent {@code filterContext} names, on the
     * battlefield or as it last existed there (CR 608.2h). A source that returned to the battlefield is a new object
     * (CR 400.7), so its card finds it only for a context that names no permanent.
     */
    private Permanent combatSource(GameData gameData, UUID sourceCardId, FilterContext filterContext) {
        UUID sourcePermanentId = filterContext == null ? null : filterContext.sourcePermanentId();
        Permanent snapshot = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
        if (sourcePermanentId == null && snapshot != null) {
            sourcePermanentId = snapshot.getId();
        }
        Permanent source = sourcePermanentId != null
                ? gameQueryService.findPermanentById(gameData, sourcePermanentId)
                : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        return source != null ? source : snapshot;
    }
}
