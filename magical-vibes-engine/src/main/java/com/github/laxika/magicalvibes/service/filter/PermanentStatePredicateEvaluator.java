package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreatureControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanBecomeTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCounterCountAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastAttachedAurasPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAttachedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHostedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBestowedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDamagedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedBySourceControllerAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEquippedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsGoadedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHauntedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLastKnownHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRenownedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRingBearerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSuspectedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTransformedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatePredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentStatePredicate}, about how it is now: tapped, its counters, its attachments. */
@RequiredArgsConstructor
final class PermanentStatePredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;

    boolean matches(Permanent permanent, PermanentStatePredicate predicate, FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentHasAttachedPermanentPredicate p -> {
                if (gameData == null || p.predicate() == null) {
                    yield false;
                }
                yield gameData.anyPermanentMatches(attached -> attached.isAttached()
                        && permanent.getId().equals(attached.getAttachedTo())
                        && predicates.matchesPermanentPredicate(attached, p.predicate(), filterContext));
            }
            case PermanentIsDamagedPredicate ignored -> permanent.getMarkedDamage() > 0;
            case PermanentIsEnchantedPredicate ignored ->
                    gameData != null && gameQueryService.isEnchanted(gameData, permanent);
            case PermanentHasAtLeastAttachedAurasPredicate p ->
                    gameData != null && countAttachedAuras(gameData, permanent) >= p.minimum();
            case PermanentIsEnchantedBySourceControllerAuraPredicate ignored ->
                    hasAuraControlledBySourceControllerAttachedTo(gameData, permanent, sourceControllerId);
            case PermanentIsEquippedPredicate ignored ->
                    gameData != null && gameQueryService.isEquipped(gameData, permanent);
            case PermanentIsGoadedPredicate ignored -> isGoaded(gameData, permanent);
            case PermanentIsModifiedPredicate ignored -> isModified(gameData, permanent, filterContext);
            case PermanentAttachedToCreaturePredicate ignored -> {
                if (gameData == null || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && gameQueryService.isCreature(gameData, host);
            }
            case PermanentAttachedToCreatureControlledBySourceControllerPredicate ignored -> {
                if (gameData == null || sourceControllerId == null || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                UUID hostControllerId = host == null ? null : gameData.findControllerOf(host);
                yield host != null && gameQueryService.isCreature(gameData, host)
                        && sourceControllerId.equals(hostControllerId);
            }
            case PermanentIsAuraAttachedToSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                UUID sourceObjectId = sourceObjectIdForAttachment(gameData, sourceCardId, filterContext);
                yield sourceObjectId != null && permanent.getAttachedTo().equals(sourceObjectId);
            }
            case PermanentIsLastKnownHostOfSourceAuraPredicate ignored -> {
                Permanent sourceSnapshot = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (sourceSnapshot == null) {
                    Permanent sourceAura = gameData == null || sourceCardId == null
                            ? null : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                    yield sourceAura != null && sourceAura.isAttached()
                            && permanent.getId().equals(sourceAura.getAttachedTo());
                }
                yield permanent.getId().equals(sourceSnapshot.getAttachedTo());
            }
            case PermanentIsHostOfSourceAuraPredicate ignored -> {
                Permanent sourceAura = null;
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    sourceAura = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourceAura == null && gameData != null && sourceCardId != null) {
                    sourceAura = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                if ((sourceAura == null || !sourceAura.isAttached()) && filterContext != null
                        && filterContext.sourcePermanentSnapshot() != null
                        && (sourceAura == null || filterContext.sourcePermanentSnapshot().isAttached())) {
                    // An ability that already triggered keeps the host it had when it triggered.
                    sourceAura = filterContext.sourcePermanentSnapshot();
                }
                yield sourceAura != null && sourceAura.isAttached()
                        && sourceAura.getAttachedTo().equals(permanent.getId());
            }
            case PermanentAttachedToSourcePermanentPredicate ignored -> {
                Permanent sourcePermanent = null;
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && permanent.isAttached()
                        && sourcePermanent.getId().equals(permanent.getAttachedTo());
            }
            case PermanentHostedBySourcePredicate ignored -> {
                Permanent sourcePermanent = null;
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null
                        && permanent.getHostedByRealmIds().contains(sourcePermanent.getId());
            }
            case PermanentIsAuraAttachedToCreaturePredicate ignored -> {
                if (gameData == null || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && (GameQueryService.isStaticEvaluationActive()
                        ? isCreatureForStaticEvaluation(host)
                        : gameQueryService.isCreature(gameData, host));
            }
            case PermanentIsAuraAttachedToLandPredicate ignored -> {
                if (gameData == null || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && gameQueryService.isLand(gameData, host);
            }
            case PermanentIsAuraAttachedToPermanentPredicate ignored -> gameData != null
                    && permanent.getCard().isAura() && permanent.isAttached()
                    && gameQueryService.findPermanentById(gameData, permanent.getAttachedTo()) != null;
            case PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate ignored -> {
                if (gameData == null || sourceControllerId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && sourceControllerId.equals(gameData.findControllerOf(host));
            }
            case PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate ignored -> {
                if (gameData == null || sourceControllerId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                UUID hostControllerId = host == null ? null : gameData.findControllerOf(host);
                yield host != null && gameQueryService.isCreature(gameData, host)
                        && host.isAttacking()
                        && hostControllerId != null
                        && !sourceControllerId.equals(hostControllerId);
            }
            case PermanentIsFaceDownPredicate ignored -> permanent.isFaceDown();
            case PermanentIsTappedPredicate ignored ->
                    permanent.isTapped();
            case PermanentCanBecomeTappedPredicate ignored ->
                    !permanent.isTapped() && (permanent.isAttacking() || !permanent.isTapRestrictedUnlessAttacking());
            case PermanentCanHaveCountersPredicate counters -> gameData == null
                    || !gameQueryService.counterReplacements()
                            .cantHaveCounters(gameData, permanent) && switch (counters.counterType()) {
                        case PLUS_ONE_PLUS_ONE -> !gameQueryService.counterReplacements()
                                .cantHavePlusOnePlusOneCounters(gameData, permanent);
                        case MINUS_ONE_MINUS_ONE ->
                                !gameQueryService.counterReplacements()
                                        .cantHaveMinusOneMinusOneCounters(gameData, permanent);
                        default -> true;
                    };
            case PermanentIsBestowedPredicate ignored ->
                    permanent.isBestow();
            case PermanentIsRenownedPredicate ignored ->
                    permanent.isRenowned();
            case PermanentIsSuspectedPredicate ignored ->
                    permanent.isSuspected();
            case PermanentIsHauntedPredicate ignored ->
                    gameData != null && gameData.hauntingCardToPermanentId.containsValue(permanent.getId());
            case PermanentIsTransformedPredicate ignored ->
                    permanent.isTransformed();
            case PermanentIsPairedPredicate ignored -> permanent.getPairedWithId() != null;
            case PermanentIsRingBearerPredicate ignored ->
                    gameData != null && gameQueryService.isRingBearer(gameData, permanent);
            case PermanentAttachedToSourceControllerPredicate ignored ->
                    sourceControllerId != null && permanent.isAttached()
                            && sourceControllerId.equals(permanent.getAttachedTo());
            case PermanentHasCountersPredicate hasCountersPredicate -> {
                if (hasCountersPredicate.counterType() == CounterType.ANY) {
                    boolean any = false;
                    for (CounterType type : CounterType.values()) {
                        if (type == CounterType.ANY || type == CounterType.SILVER) continue;
                        if (permanent.getCounterCount(type) > 0) {
                            any = true;
                            break;
                        }
                    }
                    yield any;
                }
                if (hasCountersPredicate.counterType() == CounterType.CHOSEN) {
                    // "A counter of that kind": the kind chosen earlier in the resolving spell or ability.
                    StackEntry resolving = gameData == null ? null : gameData.resolvingEntry != null
                            ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
                    yield resolving != null && resolving.chosenCounterKind()
                            .map(kind -> permanent.getCounterCount(kind) > 0).orElse(false);
                }
                yield permanent.getCounterCount(hasCountersPredicate.counterType()) > 0
                        && (hasCountersPredicate.expectedLastRemovalVersion() == null
                        || hasCountersPredicate.expectedLastRemovalVersion().equals(permanent.getLastCounterRemovalVersions()
                        .getOrDefault(hasCountersPredicate.counterType(), 0L)));
            }
            case PermanentHasAtLeastCountersPredicate atLeastCountersPredicate ->
                    permanent.getCounterCount(atLeastCountersPredicate.counterType())
                            >= atLeastCountersPredicate.minimum();
            case PermanentCounterCountAtLeastPredicate counterCountPredicate ->
                    permanent.getCounterCount(counterCountPredicate.counterType()) >= counterCountPredicate.threshold();
        };
    }

    /**
     * Goad is represented by the attack requirement's "attack another player if able" marker.
     * Keep this query aligned with {@link com.github.laxika.magicalvibes.service.combat.attack.AttackLegalityService}
     * so combat-damage triggers recognize both static Auras and resolved temporary goad effects.
     */
    boolean isGoaded(GameData gameData, Permanent permanent) {
        return gameData != null && permanent != null && gameQueryService.isGoaded(gameData, permanent);
    }

    boolean isCreatureForStaticEvaluation(Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.hasCardType(CardType.CREATURE);
        }
        return permanent.getCard().hasType(CardType.CREATURE)
                || permanent.getCounterCount(CounterType.AWAKENING) > 0;
    }

    boolean isModified(GameData gameData, Permanent permanent, FilterContext filterContext) {
        for (CounterType type : CounterType.values()) {
            if (type != CounterType.ANY && type != CounterType.SILVER
                    && permanent.getCounterCount(type) > 0) {
                return true;
            }
        }
        if (gameData == null) {
            return false;
        }
        return gameQueryService.isModified(gameData, permanent,
                filterContext == null ? null : filterContext.sourceControllerId());
    }

    boolean hasAuraControlledBySourceControllerAttachedTo(
    GameData gameData, Permanent permanent, UUID sourceControllerId) {
        if (gameData == null || permanent == null || sourceControllerId == null) {
            return false;
        }
        if (gameData.anyPermanentMatches(aura -> aura.getCard().isAura()
                && aura.isAttached()
                && aura.getAttachedTo().equals(permanent.getId())
                && sourceControllerId.equals(gameData.findControllerOf(aura)))) {
            return true;
        }
        return gameData.leavingTogether.values().stream()
                .filter(leaving -> sourceControllerId.equals(leaving.controllerId()))
                .map(DepartureSnapshot::permanent)
                .filter(aura -> aura.getCard().isAura())
                .filter(Permanent::isAttached)
                .anyMatch(aura -> aura.getAttachedTo().equals(permanent.getId()));
    }

    int countAttachedAuras(GameData gameData, Permanent permanent) {
        if (gameData == null || permanent == null) {
            return 0;
        }
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent attached : battlefield) {
                if (attached.getCard().isAura()
                        && attached.isAttached()
                        && permanent.getId().equals(attached.getAttachedTo())) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * The object an "attached to this" filter refers to. An ability whose source has changed zones
     * (blinked, died) keeps referring to that source's last known object (CR 113.7a), so a new object
     * of the same card does not match; otherwise the source is found by its card.
     */
    private UUID sourceObjectIdForAttachment(GameData gameData, UUID sourceCardId, FilterContext filterContext) {
        UUID sourcePermanentId = filterContext == null ? null : filterContext.sourcePermanentId();
        if (sourcePermanentId != null && gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            return sourcePermanentId;
        }
        Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        return sourcePermanent == null ? null : sourcePermanent.getId();
    }
}
