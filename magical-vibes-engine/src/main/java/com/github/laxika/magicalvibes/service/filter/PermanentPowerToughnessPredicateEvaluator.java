package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControlledCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastPowerAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastToughnessAmongOpponentCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastSourceControllerLifeTotalPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCreatureCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCreatureCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostTriggeringPermanentPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerDifferentFromBasePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerEqualsToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanActivePlayerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanBasePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostControlledSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostXWhenMadnessOtherwisePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessLessThanBasicLandTypesAmongControlledLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.CreatureCountSupport;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentPowerToughnessPredicate}, about its power or toughness. */
@RequiredArgsConstructor
final class PermanentPowerToughnessPredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;

    boolean matches(Permanent permanent, PermanentPowerToughnessPredicate predicate, FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentBasePowerAtMostPredicate basePowerAtMostPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                int basePower;
                if (layered != null) {
                    basePower = layered.getBasePower();
                } else if (gameData == null) {
                    basePower = permanent.getBasePower();
                } else {
                    GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                    basePower = bonus.basePTOverridden()
                            ? bonus.basePowerOverride() : permanent.getBasePower();
                }
                yield basePower <= basePowerAtMostPredicate.maxPower();
            }
            case PermanentBasePowerToughnessPredicate baseStats -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.getBasePower() == baseStats.power()
                            && layered.getBaseToughness() == baseStats.toughness();
                }
                if (gameData == null) {
                    yield permanent.getBasePower() == baseStats.power()
                            && permanent.getBaseToughness() == baseStats.toughness();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride() : permanent.getBasePower();
                int baseToughness = bonus.basePTOverridden()
                        ? bonus.baseToughnessOverride() : permanent.getBaseToughness();
                yield basePower == baseStats.power() && baseToughness == baseStats.toughness();
            }
            case PermanentBaseToughnessAtMostPredicate baseToughnessAtMostPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                int baseToughness;
                if (layered != null) {
                    baseToughness = layered.getBaseToughness();
                } else if (gameData == null) {
                    baseToughness = permanent.getBaseToughness();
                } else {
                    GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                    baseToughness = bonus.basePTOverridden()
                            ? bonus.baseToughnessOverride() : permanent.getBaseToughness();
                }
                yield baseToughness <= baseToughnessAtMostPredicate.maxToughness();
            }
            // The null-GameData branches of the P/T leaves are the recursion-safe path taken
            // from inside the layered pass. They no longer read the permanent's printed numbers:
            // powerForStaticFilter answers with the layered value wherever that is reachable
            // without re-entering the assembly (see GameQueryService#powerForStaticFilter).
            case PermanentPowerAtMostPredicate powerAtMostPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) <= powerAtMostPredicate.maxPower();
                }
                int power = permanent.getLastKnownPower() != null
                        && gameQueryService.findPermanentById(gameData, permanent.getId()) == null
                        ? permanent.getLastKnownPower() : gameQueryService.getEffectivePower(gameData, permanent);
                yield power <= powerAtMostPredicate.maxPower();
            }
            case PermanentPowerToughnessTotalAtMostPredicate totalPredicate -> {
                int power = gameData == null
                        ? gameQueryService.powerForStaticFilter(permanent)
                        : gameQueryService.getEffectivePower(gameData, permanent);
                int toughness = gameData == null
                        ? gameQueryService.toughnessForStaticFilter(permanent)
                        : gameQueryService.getEffectiveToughness(gameData, permanent);
                yield power + toughness <= totalPredicate.maxTotal();
            }
            case PermanentPowerAtMostXPredicate ignored -> {
                int xVal = filterContext != null && filterContext.xValue() != null ? filterContext.xValue() : 0;
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) <= xVal;
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= xVal;
            }
            case PermanentPowerAtMostTriggeringPermanentPowerPredicate ignored -> {
                if (gameData == null || filterContext == null) {
                    yield false;
                }
                UUID triggeringPermanentId = filterContext.triggeringPermanentId();
                Permanent trackedPermanent = predicates.liveTriggeringPermanent(filterContext);
                if (trackedPermanent == null && triggeringPermanentId != null) {
                    trackedPermanent = gameData.turnRecords.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(triggeringPermanentId))
                            .findFirst().orElse(null);
                }
                if (trackedPermanent == null) {
                    trackedPermanent = filterContext.triggeringPermanentSnapshot();
                }
                yield trackedPermanent != null
                        && gameQueryService.getEffectivePower(gameData, permanent)
                        <= gameQueryService.getEffectivePower(gameData, trackedPermanent);
            }
            case PermanentPowerLessThanXPredicate ignored -> {
                int xVal = filterContext != null && filterContext.xValue() != null ? filterContext.xValue() : 0;
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) < xVal;
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) < xVal;
            }
            case PermanentPowerLessThanControllerGraveyardCountPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int graveyardCount = gameData.playerGraveyards
                        .getOrDefault(sourceControllerId, List.of())
                        .size();
                yield gameQueryService.getEffectivePower(gameData, permanent) < graveyardCount;
            }
            case PermanentPowerLessThanSourceControllerHandSizePredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int handSize = LayerSystemService.handOf(gameData, sourceControllerId).size();
                yield gameQueryService.getEffectivePower(gameData, permanent) < handSize;
            }
            case PermanentPowerAtMostControlledCreatureCountPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int creatureCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent p : controllerBattlefield) {
                        if (gameQueryService.isCreature(gameData, p)) {
                            creatureCount += CreatureCountSupport.creatureCount(gameData, p, gameQueryService);
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= creatureCount;
            }
            case PermanentPowerAtMostControlledCountPredicate countPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int matchingCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (predicates.matchesPermanentPredicate(
                                controlledPermanent, countPredicate.countFilter(), filterContext)) {
                            matchingCount += CreatureCountSupport.countsCreatures(countPredicate.countFilter())
                                    ? CreatureCountSupport.creatureCount(gameData, controlledPermanent, gameQueryService) : 1;
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= matchingCount;
            }
            case PermanentPowerAtMostControlledCreatureCountersPredicate countersPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int counterCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (gameQueryService.isCreature(gameData, controlledPermanent)) {
                            counterCount += controlledPermanent.getCounterCount(countersPredicate.counterType());
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= counterCount;
            }
            case PermanentPowerGreaterThanActivePlayerHandSizePredicate ignored -> {
                if (gameData == null || gameData.activePlayerId == null) {
                    yield false;
                }
                int handSize = LayerSystemService.handOf(gameData, gameData.activePlayerId).size();
                yield gameQueryService.getEffectivePower(gameData, permanent) > handSize;
            }
            case PermanentPowerGreaterThanSourceControllerHandSizePredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int handSize = LayerSystemService.handOf(gameData, sourceControllerId).size();
                yield gameQueryService.getEffectivePower(gameData, permanent) > handSize;
            }
            case PermanentPowerGreaterThanBasePowerPredicate ignored -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (gameData == null) {
                    yield layered != null
                            ? layered.getEffectivePower() > layered.getBasePower()
                            : gameQueryService.powerForStaticFilter(permanent) > permanent.getBasePower();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride()
                        : permanent.getBasePower();
                yield gameQueryService.getEffectivePower(gameData, permanent) > basePower;
            }
            case PermanentPowerDifferentFromBasePowerPredicate ignored -> {
                if (permanent.getLastKnownPower() != null) {
                    yield permanent.getLastKnownPower() != permanent.getBasePower();
                }
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (gameData == null) {
                    yield layered != null
                            ? layered.getEffectivePower() != layered.getBasePower()
                            : gameQueryService.powerForStaticFilter(permanent) != permanent.getBasePower();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride()
                        : permanent.getBasePower();
                yield gameQueryService.getEffectivePower(gameData, permanent) != basePower;
            }
            case PermanentBasePowerEqualsPredicate basePowerEqualsPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.getBasePower() == basePowerEqualsPredicate.basePower();
                }
                if (gameData == null) {
                    yield permanent.getBasePower() == basePowerEqualsPredicate.basePower();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride()
                        : permanent.getBasePower();
                yield basePower == basePowerEqualsPredicate.basePower();
            }
            case PermanentBaseToughnessEqualsPredicate baseToughnessEqualsPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.getBaseToughness() == baseToughnessEqualsPredicate.baseToughness();
                }
                if (gameData == null) {
                    yield permanent.getBaseToughness() == baseToughnessEqualsPredicate.baseToughness();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int baseToughness = bonus.basePTOverridden()
                        ? bonus.baseToughnessOverride() : permanent.getBaseToughness();
                yield baseToughness == baseToughnessEqualsPredicate.baseToughness();
            }
            case PermanentPowerAtMostControlledSubtypeCountPredicate subtypeCountPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int subtypeCount = 0;
                if (controllerBattlefield != null) {
                    PermanentHasSubtypePredicate subtypePredicate =
                            new PermanentHasSubtypePredicate(subtypeCountPredicate.subtype());
                    for (Permanent p : controllerBattlefield) {
                        if (predicates.matchesPermanentPredicate(gameData, p, subtypePredicate)) {
                            subtypeCount++;
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= subtypeCount;
            }
            case PermanentPowerAtMostSubtypeCountPredicate subtypeCountPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                PermanentHasSubtypePredicate subtypePredicate =
                        new PermanentHasSubtypePredicate(subtypeCountPredicate.subtype());
                int subtypeCount = 0;
                for (UUID playerId : gameData.orderedPlayerIds) {
                    List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                    if (battlefield != null) {
                        for (Permanent battlefieldPermanent : battlefield) {
                            if (predicates.matchesPermanentPredicate(
                                    battlefieldPermanent, subtypePredicate, filterContext)) {
                                subtypeCount++;
                            }
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= subtypeCount;
            }
            case PermanentToughnessAtMostControlledSubtypeCountPredicate countPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int subtypeCount = 0;
                if (controllerBattlefield != null) {
                    PermanentHasSubtypePredicate subtypePredicate =
                            new PermanentHasSubtypePredicate(countPredicate.subtype());
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (predicates.matchesPermanentPredicate(gameData, controlledPermanent, subtypePredicate)) {
                            subtypeCount++;
                        }
                    }
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= subtypeCount;
            }
            case PermanentToughnessLessThanBasicLandTypesAmongControlledLandsPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                Set<CardSubtype> basicLandTypes = EnumSet.noneOf(CardSubtype.class);
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (controlledPermanent.getCard().hasType(CardType.LAND)) {
                            basicLandTypes.addAll(gameQueryService.effectiveBasicLandTypes(
                                    gameData, controlledPermanent));
                        }
                    }
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) < basicLandTypes.size();
            }
            case PermanentPowerAtLeastPredicate powerAtLeastPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) >= powerAtLeastPredicate.minPower();
                }
                int power = permanent.getLastKnownPower() != null
                        && gameQueryService.findPermanentById(gameData, permanent.getId()) == null
                        ? permanent.getLastKnownPower() : gameQueryService.getEffectivePower(gameData, permanent);
                yield power >= powerAtLeastPredicate.minPower();
            }
            case PermanentPowerToughnessTotalAtLeastPredicate totalAtLeastPredicate -> {
                int total = gameData == null
                        ? gameQueryService.powerForStaticFilter(permanent)
                                + gameQueryService.toughnessForStaticFilter(permanent)
                        : gameQueryService.getEffectivePower(gameData, permanent)
                                + gameQueryService.getEffectiveToughness(gameData, permanent);
                yield total >= totalAtLeastPredicate.minTotal();
            }
            case PermanentPowerAtLeastSourceControllerLifeTotalPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                yield gameQueryService.getEffectivePower(gameData, permanent)
                        >= gameData.getLife(sourceControllerId);
            }
            case PermanentToughnessAtMostPredicate toughnessAtMostPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) <= toughnessAtMostPredicate.maxToughness();
                }
                // A permanent that has left the battlefield keeps the toughness it last had there,
                // static bonuses from its controller's permanents included (CR 603.10a).
                if (permanent.getLastKnownToughness() != null
                        && gameQueryService.findPermanentById(gameData, permanent.getId()) == null) {
                    yield permanent.getLastKnownToughness() <= toughnessAtMostPredicate.maxToughness();
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= toughnessAtMostPredicate.maxToughness();
            }
            case PermanentToughnessAtMostXPredicate ignored -> {
                int xVal = filterContext != null && filterContext.xValue() != null ? filterContext.xValue() : 0;
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) <= xVal;
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= xVal;
            }
            case PermanentToughnessAtMostXWhenMadnessOtherwisePredicate madnessPredicate -> {
                int maxToughness = filterContext != null && filterContext.madness()
                        ? filterContext.xValue() != null ? filterContext.xValue() : 0
                        : madnessPredicate.normalMaxToughness();
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) <= maxToughness;
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= maxToughness;
            }
            case PermanentToughnessAtLeastPredicate toughnessAtLeastPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) >= toughnessAtLeastPredicate.minToughness();
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) >= toughnessAtLeastPredicate.minToughness();
            }
            case PermanentPowerEqualsToughnessPredicate ignored -> {
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent)
                            == gameQueryService.toughnessForStaticFilter(permanent);
                }
                yield gameQueryService.getEffectivePower(gameData, permanent)
                        == gameQueryService.getEffectiveToughness(gameData, permanent);
            }
            case PermanentToughnessGreaterThanPowerPredicate ignored -> {
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent)
                            > gameQueryService.powerForStaticFilter(permanent);
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent)
                        > gameQueryService.getEffectivePower(gameData, permanent);
            }
            case PermanentPowerLessThanTargetPredicate ignored -> false;
            // Bound to its amount by its reader (AmountEvaluationService.bindAmounts).
            case com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate ignored -> false;
            case PermanentToughnessLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                int sourcePower = predicates.sourcePower(gameData, sourcePermanent);
                int targetToughness = gameQueryService.getEffectiveToughness(gameData, permanent);
                yield targetToughness < sourcePower;
            }
            case PermanentPowerAtMostSourceCountersPredicate countersPredicate -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // CR 608.2b: the source is sacrificed to pay the ability's cost, so at the
                // resolution-time re-check its last known information supplies the counter count.
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                int counters = sourcePermanent.getCounterCount(countersPredicate.counterType());
                yield gameQueryService.getEffectivePower(gameData, permanent) <= counters;
            }
            case PermanentPowerAtMostSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // "target creature with power <= this creature's power" (Earthshaker Khenra). When the
                // source is already on the battlefield (e.g. the 4/4 Eternalize token choosing its
                // target at trigger time), use its effective power. Once the source has left the
                // battlefield (e.g. a bounced token), its last known information supplies the power.
                // During cast-time ETB validation the source isn't a permanent yet, so fall back to the
                // source card's base power.
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                boolean sourceIsLive = sourcePermanent != null
                        && (filterContext == null || filterContext.sourcePermanentSnapshot() == null
                        || sourcePermanent.getId().equals(filterContext.sourcePermanentSnapshot().getId()));
                if (!sourceIsLive && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                Integer sourcePower = sourcePermanent != null
                        ? Integer.valueOf(predicates.sourcePower(gameData, sourcePermanent))
                        : predicates.basePowerOfCardInAnyZone(gameData, sourceCardId);
                if (sourcePower == null) {
                    yield false;
                }
                int targetPower = gameQueryService.getEffectivePower(gameData, permanent);
                yield targetPower <= sourcePower;
            }
            case PermanentPowerLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                boolean sourceIsLive = sourcePermanent != null
                        && (filterContext == null || filterContext.sourcePermanentSnapshot() == null
                        || sourcePermanent.getId().equals(filterContext.sourcePermanentSnapshot().getId()));
                if (!sourceIsLive && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                Integer sourcePower = sourcePermanent != null
                        ? Integer.valueOf(predicates.sourcePower(gameData, sourcePermanent))
                        : predicates.basePowerOfCardInAnyZone(gameData, sourceCardId);
                if (sourcePower == null) {
                    yield false;
                }
                int targetPower = gameQueryService.getEffectivePower(gameData, permanent);
                yield targetPower < sourcePower;
            }
            case PermanentHasGreatestPowerAmongAllCreaturesPredicate ignored ->
                    gameQueryService.hasGreatestPowerAmongAllCreatures(gameData, permanent);
            case PermanentHasGreatestPowerAmongControllerCreaturesPredicate ignored -> {
                if (gameData == null || !gameQueryService.isCreature(gameData, permanent)) {
                    yield false;
                }
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId == null) {
                    controllerId = gameData.controllerAsItLeft(permanent.getId());
                }
                if (controllerId == null && filterContext != null
                        && permanent.getId().equals(filterContext.triggeringPermanentId())) {
                    // A creature that died, as a death trigger's filter sees it: its last-known controller.
                    controllerId = filterContext.triggeringPermanentControllerId();
                }
                if (controllerId == null) {
                    controllerId = sourceControllerId;
                }
                List<Permanent> controllerBattlefield = controllerId == null
                        ? null
                        : gameData.playerBattlefields.get(controllerId);
                if (controllerBattlefield == null) {
                    yield false;
                }
                DepartureSnapshot own = gameData.leavingTogether.get(permanent.getId());
                int ownPower = own != null && own.creature()
                        ? own.power() : gameQueryService.getEffectivePower(gameData, permanent);
                int maxPower = Math.max(ownPower,
                        controllerBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .mapToInt(p -> gameQueryService.getEffectivePower(gameData, p))
                        .max().orElse(Integer.MIN_VALUE));
                UUID powerControllerId = controllerId;
                for (DepartureSnapshot leaving : gameData.leavingTogether.values()) {
                    if (leaving.creature() && powerControllerId.equals(leaving.controllerId())) {
                        maxPower = Math.max(maxPower, leaving.power());
                    }
                }
                yield ownPower == maxPower;
            }
            case PermanentHasLeastPowerAmongAllCreaturesPredicate ignored ->
                    gameQueryService.hasLeastPowerAmongAllCreatures(gameData, permanent);
            case PermanentHasLeastPowerAmongControllerCreaturesPredicate ignored -> {
                if (gameData == null || !gameQueryService.isCreature(gameData, permanent)) {
                    yield false;
                }
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId == null) {
                    controllerId = sourceControllerId;
                }
                List<Permanent> controllerBattlefield = controllerId == null
                        ? null
                        : gameData.playerBattlefields.get(controllerId);
                if (controllerBattlefield == null) {
                    yield false;
                }
                int minPower = Math.min(gameQueryService.getEffectivePower(gameData, permanent),
                        controllerBattlefield.stream()
                                .filter(p -> gameQueryService.isCreature(gameData, p))
                                .mapToInt(p -> gameQueryService.getEffectivePower(gameData, p))
                                .min().orElse(0));
                yield gameQueryService.getEffectivePower(gameData, permanent) == minPower;
            }
            case PermanentHasLeastToughnessAmongOpponentCreaturesPredicate least -> {
                if (gameData == null || (sourceControllerId == null && least.scope() != CountScope.ANY_PLAYER)
                        || !gameQueryService.isCreature(gameData, permanent)) {
                    yield false;
                }
                UUID permanentControllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                java.util.function.Predicate<UUID> inScope = switch (least.scope()) {
                    case CONTROLLER -> playerId -> playerId.equals(sourceControllerId);
                    case ANY_PLAYER -> playerId -> true;
                    default -> playerId -> !playerId.equals(sourceControllerId);
                };
                if (permanentControllerId == null || !inScope.test(permanentControllerId)) {
                    yield false;
                }
                int leastToughness = gameData.playerBattlefields.entrySet().stream()
                        .filter(entry -> inScope.test(entry.getKey()))
                        .flatMap(entry -> entry.getValue().stream())
                        .filter(candidate -> gameQueryService.isCreature(gameData, candidate))
                        .mapToInt(candidate -> gameQueryService.getEffectiveToughness(gameData, candidate))
                        .min()
                        .orElse(Integer.MAX_VALUE);
                yield gameQueryService.getEffectiveToughness(gameData, permanent) == leastToughness;
            }
            case PermanentHasGreatestPowerAmongControlledCreaturesPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) yield false;
                List<Permanent> controllerBf = gameData.playerBattlefields.get(sourceControllerId);
                if (controllerBf == null || !controllerBf.contains(permanent)) yield false;
                if (!gameQueryService.isCreature(gameData, permanent)) yield false;
                int maxPower = controllerBf.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .mapToInt(p -> gameQueryService.getEffectivePower(gameData, p))
                        .max().orElse(0);
                yield gameQueryService.getEffectivePower(gameData, permanent) == maxPower;
            }
        };
    }
}
