package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllArtifactsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControlledCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostOwnCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueGreaterThanSourceCardManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueLessThanSourceManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentManaValuePredicate}, about its mana value. */
@RequiredArgsConstructor
final class PermanentManaValuePredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;

    boolean matches(Permanent permanent, PermanentManaValuePredicate predicate, FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentManaValueAtMostControlledCountPredicate countPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int matchingCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (predicates.matchesPermanentPredicate(
                                controlledPermanent, countPredicate.countFilter(), filterContext)) {
                            matchingCount++;
                        }
                    }
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= matchingCount;
            }
            case PermanentManaValueAtMostSourceControllerHandSizePredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int handSize = LayerSystemService.handOf(gameData, sourceControllerId).size();
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= handSize;
            }
            case PermanentManaValueAtMostControllerGraveyardCountPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId == null) {
                    yield false;
                }
                List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
                int graveyardSize = graveyard == null
                        ? 0
                        : (int) graveyard.stream().filter(card -> !card.isToken()).count();
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= graveyardSize;
            }
            case PermanentManaValueAtMostXPredicate ignored -> {
                // Before X is known (target enumeration / static filters) treat every permanent as
                // potentially matching, since X can be any non-negative integer.
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= filterContext.xValue();
            }
            case PermanentManaValueEqualsXPredicate ignored -> {
                // When xValue is null (e.g. during valid-target checks before X is chosen),
                // any creature is potentially valid since X can be any non-negative integer.
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) == filterContext.xValue();
            }
            case PermanentManaValueLessThanXPredicate ignored -> {
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) < filterContext.xValue();
            }
            case PermanentMaxManaValueXPredicate ignored -> {
                // Same permissive fallback as the equals-X sibling: with no X chosen yet, every
                // permanent is potentially legal because X can be arbitrarily large.
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= filterContext.xValue();
            }
            case PermanentManaValueAtMostEventValuePredicate ignored ->
                    // "That amount" is the event's value; with none given the restriction can't be met.
                    filterContext != null && filterContext.eventValue() != null
                            && gameQueryService.getPermanentManaValue(gameData, permanent)
                            <= filterContext.eventValue();
            case PermanentMaxManaValuePredicate maxManaValuePredicate ->
                    gameQueryService.getPermanentManaValue(gameData, permanent) <= maxManaValuePredicate.maxManaValue();
            case PermanentMinManaValuePredicate minManaValuePredicate ->
                    gameQueryService.getPermanentManaValue(gameData, permanent) >= minManaValuePredicate.minManaValue();
            case PermanentManaValueParityPredicate parityPredicate ->
                    parityPredicate.parity().matches(gameQueryService.getPermanentManaValue(gameData, permanent));
            case PermanentManaValueEqualsSourceCountersPredicate equalsSourceCounters -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = filterContext.sourcePermanentId() == null
                        ? predicates.findPermanentByOriginalCardId(gameData, sourceCardId)
                        : gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                if (sourcePermanent == null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent)
                        == sourcePermanent.getCounterCount(equalsSourceCounters.counterType());
            }
            // Bound to the resolving entry's triggering spell by AmountEvaluationService.bindTriggeringSpellManaValue.
            case PermanentManaValueEqualsTriggeringSpellPredicate ignored -> false;
            case PermanentManaValueEqualsTriggeringPermanentPredicate ignored -> {
                UUID triggeringPermanentId = filterContext == null
                        ? null : filterContext.triggeringPermanentId();
                Permanent triggeringPermanent = gameData == null || triggeringPermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, triggeringPermanentId);
                yield triggeringPermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent)
                        == gameQueryService.getPermanentManaValue(gameData, triggeringPermanent);
            }
            case PermanentManaValueGreaterThanSourceCardManaValuePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Integer sourceManaValue = predicates.baseManaValueOfCardInAnyZone(gameData, sourceCardId);
                yield sourceManaValue != null && gameQueryService.getPermanentManaValue(gameData, permanent) > sourceManaValue;
            }
            case PermanentManaValueLessThanSourceManaValuePredicate lesser -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = lesser.useTriggeringPermanent() && filterContext != null
                        && filterContext.triggeringPermanentId() != null
                        ? gameQueryService.findPermanentById(gameData, filterContext.triggeringPermanentId())
                        : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                yield sourcePermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent) < gameQueryService.getPermanentManaValue(gameData, sourcePermanent);
            }
            case PermanentManaValueAtMostControlledCountersPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int controlledCounters = 0;
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        controlledCounters += controlledPermanent.getTotalCounterCount();
                    }
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= controlledCounters;
            }
            case PermanentManaValueAtMostOwnCountersPredicate atMostOwnCounters ->
                    gameQueryService.getPermanentManaValue(gameData, permanent)
                            <= permanent.getCounterCount(atMostOwnCounters.counterType());
            case PermanentManaValueAtMostSourceCountersPredicate atMostSourceCounters -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                yield sourcePermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent)
                        <= sourcePermanent.getCounterCount(atMostSourceCounters.counterType());
            }
            case PermanentHasGreatestManaValueAmongAllCreaturesPredicate ignored ->
                    gameQueryService.hasGreatestManaValueAmongAllCreatures(gameData, permanent);
            case PermanentHasGreatestManaValueAmongAllArtifactsPredicate ignored ->
                    gameQueryService.hasGreatestManaValueAmongAllArtifacts(gameData, permanent);
            case PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate ignored ->
                    gameQueryService.hasGreatestManaValueAmongControllerCreaturesOrPlaneswalkers(gameData, permanent);
            case PermanentHasGreatestManaValueAmongControllerPermanentsPredicate greatest ->
                    hasGreatestManaValueAmongControllerPermanents(gameData, permanent, greatest.among());
            case PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate ignored ->
                    gameQueryService.hasLowestManaValueAmongAllNonlandPermanents(gameData, permanent);
        };
    }

    /** Whether {@code permanent} has the greatest mana value among every permanent its controller controls. */
    boolean hasGreatestManaValueAmongControllerPermanents(GameData gameData, Permanent permanent,
                                                          PermanentPredicate among) {
        if (gameData == null || permanent == null) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return false;
        }
        int greatest = battlefield.stream()
                .filter(p -> among == null || predicates.matchesPermanentPredicate(gameData, p, among))
                .mapToInt(p -> gameQueryService.getPermanentManaValue(gameData, p)).max().orElse(-1);
        return gameQueryService.getPermanentManaValue(gameData, permanent) == greatest;
    }
}
