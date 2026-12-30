package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAdjacentToSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreatureControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedDuringControllersLastTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanBecomeTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastForWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentCountAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCounterCountAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentFoughtThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastAttachedAurasPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAttachedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasExhaustAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllArtifactsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasManaAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoNonKeywordAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasProtectionFromColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHostedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentInCombatWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingAlonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOrBlockingAlonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingRememberedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBestowedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDamagedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedBySourceControllerAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEquippedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsGoadedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHauntedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsKindredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLastKnownHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRenownedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRingBearerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceOrPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSuspectedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetOfTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTransformedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNameInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPutOntoBattlefieldBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithActivationManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithEquippedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithProducedManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEnchantedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEquippedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTappedForSourceAbilitiesThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTurnedFaceUpThisTurnPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.service.battlefield.ProtectionRules;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Judges the permanent predicates that are asked while the static bonuses are being put together, from the state the
 * layers have so far, never asking for the finished one. A check a family's evaluator makes safely too is asked of it.
 */
@RequiredArgsConstructor
final class StaticFilterEvaluator {

    /** Creature leaf built here rather than taken from an ability, so it never reads the CR 613.6 memo. */
    private static final PermanentIsCreaturePredicate STATIC_CREATURE_LEAF = new PermanentIsCreaturePredicate();

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;
    private final PermanentCharacteristicPredicateEvaluator characteristics;
    private final PermanentRelationPredicateEvaluator relations;
    private final PermanentStatePredicateEvaluator states;
    private final PermanentCombatPredicateEvaluator combat;
    private final PermanentManaValuePredicateEvaluator manaValues;
    private final PermanentHistoryPredicateEvaluator histories;

    /** {@link PredicateEvaluationService#matchesStaticFilter}. */
    boolean matchesStaticFilter(Permanent permanent, PermanentPredicate predicate, FilterContext context) {
        if (predicate == null) return true;
        // CR 613.6: when this exact filter instance was already evaluated by the layer-4 pass
        // (effect parts of one printed ability share the filter object), every later-layer part
        // applies to the layer-4-determined set — re-evaluating against the finished states
        // would let a self-referencing filter (Bludgeon Brawl's "non-Equipment artifact")
        // negate its own output.
        Boolean layer4Verdict = LayerSystemService.activeL4FilterVerdict(predicate, permanent.getId());
        if (layer4Verdict != null) {
            return layer4Verdict;
        }
        return switch (predicate) {
            case PermanentNotPredicate p -> !matchesStaticFilter(permanent, p.predicate(), context);
            case PermanentIsSourceCardPredicate ignored -> context != null
                    && (PermanentRelationPredicateEvaluator.sourceObjectId(context) != null
                    ? permanent.getId().equals(PermanentRelationPredicateEvaluator.sourceObjectId(context))
                    : context.sourceCardId() != null
                    && (permanent.getOriginalCard().getId().equals(context.sourceCardId())
                    || permanent.getCard().getId().equals(context.sourceCardId())));
            case PermanentOwnedBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                UUID currentControllerId = gameData == null ? null : gameData.findControllerOf(permanent);
                UUID ownerId = gameData == null ? null : gameData.defaultControllerOf(permanent.getId());
                yield sourceControllerId != null && sourceControllerId.equals(ownerId)
                        && currentControllerId != null;
            }
            case PermanentControlledBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                UUID currentControllerId = gameData == null ? null : gameData.findControllerOf(permanent);
                yield sourceControllerId != null && sourceControllerId.equals(currentControllerId);
            }
            case PermanentControlledBySourceChosenPlayerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID chosenPlayerId = relations.sourceChosenPlayerId(context);
                yield gameData != null && chosenPlayerId != null
                        && chosenPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentIsRingBearerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameQueryService.isRingBearer(gameData, permanent);
            }
            case PermanentControlledByMonarchPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameData.monarchPlayerId != null
                        && gameData.monarchPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentAllOfPredicate p ->
                    p.predicates().stream().allMatch(nested -> matchesStaticFilter(permanent, nested, context));
            case PermanentAnyOfPredicate p ->
                    p.predicates().stream().anyMatch(nested -> matchesStaticFilter(permanent, nested, context));
            case PermanentAdjacentToSourcePredicate ignored ->
                    relations.isAdjacentToSource(permanent, context);
            case PermanentIsEnchantedPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameQueryService.isEnchanted(gameData, permanent);
            }
            case PermanentHasAtLeastAttachedAurasPredicate p -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && states.countAttachedAuras(gameData, permanent) >= p.minimum();
            }
            case PermanentHasAttachedPermanentPredicate p -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && p.predicate() != null
                        && gameData.anyPermanentMatches(attached -> attached.isAttached()
                        && permanent.getId().equals(attached.getAttachedTo())
                        && matchesStaticFilter(attached, p.predicate(), context));
            }
            case PermanentAttachedToCreatureControlledBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                if (gameData == null || sourceControllerId == null || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                UUID hostControllerId = host == null ? null : gameData.findControllerOf(host);
                yield host != null && matchesStaticLeaf(host, new PermanentIsCreaturePredicate())
                        && sourceControllerId.equals(hostControllerId);
            }
            case PermanentIsEnchantedBySourceControllerAuraPredicate ignored ->
                    states.hasAuraControlledBySourceControllerAttachedTo(
                            context == null ? null : context.gameData(), permanent,
                            context == null ? null : context.sourceControllerId());
            case PermanentIsAuraAttachedToCreaturePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                if (gameData == null || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && states.isCreatureForStaticEvaluation(host);
            }
            case PermanentControllerControlsPermanentPredicate p ->
                    controllerControlsMatchingStatic(permanent, p, context);
            case PermanentControllerControlsPermanentCountAtMostPredicate p ->
                    controllerControlsAtMostMatchingStatic(permanent, p, context);
            case PermanentIsCommanderPredicate commander -> {
                GameData gameData = context == null ? null : context.gameData();
                if (commander.ownedBySourceController()) {
                    yield gameData != null && gameData.isCommanderOf(context.sourceControllerId(), permanent);
                }
                yield gameData == null ? permanent.isCommander() : gameData.isCommander(permanent);
            }
            case PermanentSharesNameWithAnotherControlledPermanentPredicate ignored ->
                    sharesNameWithAnotherControlledPermanentStatic(permanent, context);
            case PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate ignored ->
                    sharesNameWithControlledCreatureOrGraveyardCreatureStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongAllCreaturesPredicate ignored ->
                    hasGreatestManaValueAmongAllCreaturesStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongAllArtifactsPredicate ignored ->
                    hasGreatestManaValueAmongAllArtifactsStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate ignored ->
                    hasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongControllerPermanentsPredicate greatest ->
                    manaValues.hasGreatestManaValueAmongControllerPermanents(
                            context == null ? null : context.gameData(), permanent, greatest.among());
            case PermanentInCombatWithSourcePredicate ignored -> inCombatWithSourceStatic(permanent, context);
            case PermanentDealtCombatDamageToPlayerThisCombatPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && !CombatHistory.playersDealtCombatDamageBy(gameData.turnHistory(), permanent.getId()).isEmpty();
            }
            case PermanentDealtCombatDamageToPlayerThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toAnyPlayer()));
            }
            case PermanentFoughtThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && gameQueryService.isCreature(gameData, permanent)
                        && KeywordActionHistory.fought(gameData.turnHistory(), permanent.getId());
            }
            case PermanentDealtCombatDamageToSourceControllerThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                yield gameData != null && sourceControllerId != null
                        && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toPlayer(sourceControllerId)));
            }
            case PermanentSharesNameWithImprintedCardPredicate ignored -> context != null
                    && relations.sharesNameWithImprintedCard(
                    context.gameData(), permanent, context.sourceCardId(), context);
            case PermanentHasSameNameAsSourcePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceCardId = context == null ? null : context.sourceCardId();
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && context != null) {
                    sourcePermanent = context.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                yield CardNames.share(predicates.names(permanent, context), predicates.names(sourcePermanent, context));
            }
            case PermanentHasSourceChosenSubtypePredicate ignored -> {
                CardSubtype chosen = sourceChosenSubtype(context);
                yield chosen != null
                        && matchesStaticLeaf(permanent, new PermanentHasSubtypePredicate(chosen));
            }
            case PermanentHasSourceChosenNamePredicate chosenNames -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (source == null && context != null && context.gameData() != null
                        && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                ScopedChoices choices = source == null ? ScopedChoices.NONE
                        : PredicateEvaluationService.sourceChoices(source, context);
                yield characteristics.permanentHasChosenName(permanent, choices.name(), context)
                        || chosenNames.includePreviouslyChosenNames()
                        && choices.namesAtResolution().stream()
                        .anyMatch(previous -> characteristics.permanentHasChosenName(permanent, previous, context));
            }
            case PermanentHasSourceChosenColorPredicate ignored -> {
                CardColor chosen = sourceChosenColor(context);
                yield chosen != null
                        && matchesStaticLeaf(permanent, new PermanentColorInPredicate(Set.of(chosen)));
            }
            // What a resolution chose is a resolving effect's, never a static ability's.
            case PermanentHasTypeChosenThisResolutionPredicate ignored -> false;
            case PermanentControlledByPlayersPredicate ignored -> false;
            case PermanentHasChosenParityPredicate ignored -> false;
            // Fixed to the colors they read as the ability resolves (DamageSourceFilters).
            case PermanentSharesColorWithImprintedCardPredicate ignored -> false;
            case PermanentSharesColorWithActivationManaPredicate ignored -> false;
            case PermanentSharesColorWithProducedManaPredicate ignored -> false;
            case PermanentHasSourceChosenParityPredicate parity ->
                    characteristics.hasSourceChosenParity(permanent, parity, context);
            // What each controller chose is a resolving effect's, never a static ability's.
            case PermanentHasChosenSpellColorPredicate chosen when chosen.byItsController() -> false;
            case PermanentHasChosenSpellColorPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameData.chosenSpellColor != null
                        && matchesStaticLeaf(permanent,
                                new PermanentColorInPredicate(Set.of(gameData.chosenSpellColor)));
            }
            case PermanentColorInPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasAnySubtypePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasCountersPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate counterPredicate -> {
                GameData gameData = context == null ? null : context.gameData();
                yield histories.receivedPlusOneCountersThisTurn(gameData, permanent, counterPredicate,
                        context == null ? null : context.sourceControllerId());
            }
            case PermanentEnteredBattlefieldThisTurnPredicate enteredPredicate ->
                    PermanentHistoryPredicateEvaluator.enteredBattlefieldThisTurn(
                            context == null ? null : context.gameData(), permanent,
                            enteredPredicate.underSourceControllersControl() && context != null
                                    ? context.sourceControllerId() : null);
            case PermanentTurnedFaceUpThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && PermanentStatusHistory.turnedFaceUp(gameData.turnHistory(), permanent.getId());
            }
            case PermanentHasAtLeastCountersPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasExhaustAbilityPredicate ignored ->
                    hasExhaustActivatedAbilityForStaticEvaluation(permanent, context);
            case PermanentHasManaAbilityPredicate ignored ->
                    hasManaAbilityForStaticEvaluation(permanent, context);
            case PermanentCounterCountAtLeastPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasKeywordPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasMorphAbilityPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasCyclingPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasNoAbilitiesPredicate ignored ->
                    !characteristics.hasAnyEffectiveAbilityFromLayeredState(permanent,
                            LayerSystemService.activeStateFor(permanent.getId()), context);
            case PermanentHasNoNonKeywordAbilitiesPredicate ignored ->
                    !characteristics.hasAnyEffectiveNonKeywordAbilityFromLayeredState(permanent,
                            LayerSystemService.activeStateFor(permanent.getId()), context);
            case PermanentHasSubtypePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasAdventurePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentCastForWarpCostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasSupertypePredicate p -> gameQueryService.hasEffectiveSupertype(
                    context == null ? null : context.gameData(), permanent, p.supertype());
            case PermanentIsArtifactPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsDoubleFacedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsAttackingPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsAttackingAlonePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield combat.isAttackingAlone(gameData, permanent);
            }
            case PermanentIsAttackingOrBlockingAlonePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield combat.isAttackingOrBlockingAlone(gameData, permanent);
            }
            case PermanentIsAttackingEnchantedPlayerPredicate ignored -> {
                UUID enchantedPlayerId = combat.sourceAttachedPlayerId(context);
                yield permanent.isAttacking() && enchantedPlayerId != null
                        && enchantedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingRememberedPlayerPredicate ignored -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (source == null && context != null && context.gameData() != null
                        && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                UUID rememberedPlayerId = source == null ? null
                        : PredicateEvaluationService.sourceChoices(source, context).player();
                yield permanent.isAttacking() && rememberedPlayerId != null
                        && rememberedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingDefendingPlayerPredicate ignored -> {
                UUID defendingPlayerId = context == null ? null : context.defendingPlayerId();
                yield permanent.isAttacking() && defendingPlayerId != null
                        && defendingPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingMonarchPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield permanent.isAttacking() && gameData != null
                        && gameData.monarchPlayerId != null
                        && gameData.monarchPlayerId.equals(permanent.getAttackTarget())
                        && gameData.playerIds.contains(permanent.getAttackTarget());
            }
            case PermanentAttackedDuringControllersLastTurnPredicate ignored ->
                    histories.attackedDuringControllersLastTurn(context == null ? null : context.gameData(), permanent);
            case PermanentIsAttackingOpponentOfSourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                yield permanent.isAttacking() && sourceControllerId != null && gameData != null
                        && gameData.playerIds.contains(permanent.getAttackTarget())
                        && !sourceControllerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate ignored -> false;
            case PermanentIsAttackingSourceControllerPredicate ignored -> {
                // Recursion-safe: attack state and attack target are stored on the permanent, so
                // "creatures attacking you" only needs the source controller from the context
                // (Boarded Window, Watchdog).
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                yield permanent.isAttacking() && sourceControllerId != null
                        && sourceControllerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsBlockingPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsBlockedPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && permanent.isAttacking() && combat.isBlocked(gameData, permanent);
            }
            case PermanentIsUnblockedAttackingPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && gameData.currentStep != null
                        && !gameData.currentStep.isBeforeBlockersDeclared()
                        && permanent.isAttacking()
                        && !combat.isBlocked(gameData, permanent);
            }
            case PermanentIsCreaturePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsDamagedPredicate ignored -> permanent.getMarkedDamage() > 0;
            case PermanentIsEnchantmentPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasCardTypePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsEquippedPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameQueryService.isEquipped(gameData, permanent);
            }
            case PermanentIsGoadedPredicate ignored ->
                    states.isGoaded(context == null ? null : context.gameData(), permanent);
            case PermanentIsModifiedPredicate ignored ->
                    states.isModified(context == null ? null : context.gameData(), permanent, context);
            case PermanentIsFaceDownPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsHistoricPredicate ignored -> matchesPermanentPredicate(
                    LayerSystemService.activeStateFor(permanent.getId()), permanent, predicate, context);
            case PermanentIsKindredPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                if (gameData == null || sourceControllerId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && sourceControllerId.equals(gameData.findControllerOf(host));
            }
            case PermanentIsLastKnownHostOfSourceAuraPredicate ignored -> {
                Permanent sourceAura = context == null ? null : context.sourcePermanentSnapshot();
                yield sourceAura != null && permanent.getId().equals(sourceAura.getAttachedTo());
            }
            case PermanentIsHostOfSourceAuraPredicate ignored -> {
                // Recursion-safe: attachment state is stored on the source snapshot, not derived
                // through computeStaticBonus. Used by Vampirism-style "other than enchanted creature".
                Permanent sourceAura = context == null ? null : context.sourcePermanentSnapshot();
                yield sourceAura != null && sourceAura.isAttached()
                        && sourceAura.getAttachedTo().equals(permanent.getId());
            }
            case PermanentAttachedToSourcePermanentPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceCardId = context == null ? null : context.sourceCardId();
                Permanent sourcePermanent = null;
                if (gameData != null && context != null && context.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
                }
                if (sourcePermanent == null && context != null) {
                    sourcePermanent = context.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && permanent.isAttached()
                        && sourcePermanent.getId().equals(permanent.getAttachedTo());
            }
            case PermanentHostedBySourcePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceCardId = context == null ? null : context.sourceCardId();
                Permanent sourcePermanent = null;
                if (gameData != null && context != null && context.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
                }
                if (sourcePermanent == null && context != null) {
                    sourcePermanent = context.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null
                        && permanent.getHostedByRealmIds().contains(sourcePermanent.getId());
            }
            case PermanentPutOntoBattlefieldBySourcePredicate ignored -> {
                UUID sourceId = context == null ? null : context.sourcePermanentId() != null
                        ? context.sourcePermanentId()
                        : context.sourcePermanentSnapshot() == null ? null : context.sourcePermanentSnapshot().getId();
                yield sourceId != null && sourceId.equals(permanent.getPutOntoBattlefieldWithAbilitySourcePermanentId());
            }
            case PermanentIsSourcePermanentPredicate ignored -> {
                UUID sourcePermanentId = context == null ? null : context.sourcePermanentId();
                if (sourcePermanentId != null) {
                    yield sourcePermanentId.equals(permanent.getId());
                }
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                yield source != null && source.getId().equals(permanent.getId());
            }
            case PermanentIsPairedPredicate ignored -> permanent.getPairedWithId() != null;
            case PermanentTappedForSourceAbilitiesThisTurnPredicate ignored -> {
                UUID sourceId = PermanentHistoryPredicateEvaluator.sourcePermanentId(context);
                yield sourceId != null && context.gameData() != null
                        && ActivationHistory.permanentsTappedFor(context.gameData().turnHistory(), sourceId)
                        .contains(permanent.getId());
            }
            case PermanentIsSourceOrPairedPredicate ignored -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (context != null && context.gameData() != null && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                yield source != null && (source.getId().equals(permanent.getId())
                        || source.getId().equals(permanent.getPairedWithId()));
            }
            case PermanentIsTriggeringPermanentPredicate ignored -> {
                UUID triggeringPermanentId = context == null ? null : context.triggeringPermanentId();
                yield triggeringPermanentId != null && triggeringPermanentId.equals(permanent.getId());
            }
            case PermanentIsTargetOfTriggeringSpellPredicate ignored -> context != null
                    && context.triggeringSpellTargetIds().contains(permanent.getId());
            case PermanentCreatedBySourcePredicate ignored -> context != null && context.gameData() != null
                    && context.sourcePermanentId() != null
                    && context.gameData().sourceCreatedTokens
                    .getOrDefault(context.sourcePermanentId(), java.util.Set.of()).contains(permanent.getId());
            case PermanentIsChosenPermanentPredicate chosen -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (context != null && context.gameData() != null && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                yield source != null && permanent.getId().equals(source.getLinkedChoice(chosen.link(),
                        context == null ? null : context.gainLink()));
            }
            case PermanentSharesColorWithEquippedCreaturePredicate ignored -> {
                // Recursion-safe: both colour sets come from the in-flight layer state (or the
                // permanents' own stored colours), never from computeStaticBonus. Konda's Banner.
                Permanent equipped = equippedCreatureStatic(context);
                if (equipped == null) {
                    yield false;
                }
                Set<CardColor> equippedColors = recursionSafeColors(context == null ? null : context.gameData(), equipped);
                yield !equippedColors.isEmpty()
                        && recursionSafeColors(context == null ? null : context.gameData(), permanent).stream().anyMatch(equippedColors::contains);
            }
            case PermanentSharesCreatureTypeWithEquippedCreaturePredicate ignored -> {
                Permanent equipped = equippedCreatureStatic(context);
                yield equipped != null && predicates.sharesCreatureType(permanent, equipped);
            }
            case PermanentSharesCreatureTypeWithEnchantedCreaturePredicate ignored -> {
                Permanent enchanted = enchantedCreatureStatic(context);
                yield enchanted != null && predicates.sharesCreatureType(permanent, enchanted);
            }
            case PermanentIsLandPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsColorlessPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsMulticoloredPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsPlaneswalkerPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsBestowedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsRenownedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsSuspectedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsTappedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentCanBecomeTappedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsTokenPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsTransformedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsHauntedPredicate ignored -> context != null && context.gameData() != null
                    && context.gameData().hauntingCardToPermanentId.containsValue(permanent.getId());
            case PermanentNamedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasNoNamePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentNameInPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            // Recursion-safe: asking ProtectionRules.hasProtectionFrom would re-enter the
            // static-bonus assembly that is currently running for another permanent.
            case PermanentHasProtectionFromColorPredicate p ->
                    characteristics.hasRecursionSafeProtectionFrom(permanent, p.color());
            case PermanentPowerAtLeastPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentPowerAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBasePowerAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBasePowerToughnessPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBaseToughnessAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBasePowerEqualsPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBaseToughnessEqualsPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentPowerToughnessTotalAtLeastPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentPowerToughnessTotalAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentMaxManaValuePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentMinManaValuePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentManaValueParityPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentManaValueEqualsTriggeringSpellPredicate ignored -> false;
            case PermanentManaValueEqualsTriggeringPermanentPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID triggeringPermanentId = context == null ? null : context.triggeringPermanentId();
                Permanent triggeringPermanent = gameData == null || triggeringPermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, triggeringPermanentId);
                yield triggeringPermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent)
                        == gameQueryService.getPermanentManaValue(gameData, triggeringPermanent);
            }
            case PermanentToughnessAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentToughnessGreaterThanPowerPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentTruePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            default -> throw new IllegalArgumentException(
                    "Unsupported static filter predicate: " + predicate.getClass().getSimpleName());
        };
    }

    /** {@link PredicateEvaluationService#matchesStaticLeaf}. */
    boolean matchesStaticLeaf(Permanent permanent, PermanentPredicate predicate) {
        return matchesPermanentPredicate(
                LayerSystemService.activeStateFor(permanent.getId()), permanent, predicate, null);
    }

    /**
     * {@link PredicateEvaluationService#matchesPermanentPredicate(CharacteristicState, Permanent, PermanentPredicate,
     * FilterContext)}.
     */
    boolean matchesPermanentPredicate(CharacteristicState state, Permanent permanent, PermanentPredicate predicate,
                                      FilterContext filterContext) {
        if (predicate == null) return false;
        if (state == null) return predicates.matchesPermanentPredicate(permanent, predicate, filterContext);
        GameData gameData = filterContext != null ? filterContext.gameData() : null;

        return switch (predicate) {
            case PermanentHasSubtypePredicate p -> state.hasSubtype(p.subtype());
            case PermanentHasAnySubtypePredicate p -> p.subtypes().stream().anyMatch(state::hasSubtype);
            case PermanentHasAdventurePredicate ignored ->
                    permanent.getCard().getCastingOption(AdventureCast.class).isPresent();
            case PermanentIsCreaturePredicate ignored ->
                    state.hasCardType(CardType.CREATURE) || isOneShotAnimated(permanent);
            case PermanentIsTokenPredicate ignored -> permanent.getCard().isToken() || state.isTokenized();
            case PermanentIsDamagedPredicate ignored -> permanent.getMarkedDamage() > 0;
            case PermanentIsCommanderPredicate commander ->
                    commander.ownedBySourceController()
                            ? gameData != null && gameData.isCommanderOf(filterContext.sourceControllerId(), permanent)
                            : gameData == null ? permanent.isCommander() : gameData.isCommander(permanent);
            case PermanentIsArtifactPredicate ignored ->
                    state.hasCardType(CardType.ARTIFACT);
            case PermanentIsLandPredicate ignored ->
                    state.hasCardType(CardType.LAND);
            case PermanentIsEnchantmentPredicate ignored ->
                    state.hasCardType(CardType.ENCHANTMENT);
            case PermanentIsPlaneswalkerPredicate ignored ->
                    state.hasCardType(CardType.PLANESWALKER);
            case PermanentIsBattlePredicate ignored ->
                    state.hasCardType(CardType.BATTLE);
            case PermanentHasCardTypePredicate p ->
                    state.hasCardType(p.cardType());
            case PermanentIsKindredPredicate ignored ->
                    state.hasCardType(CardType.KINDRED);
            case PermanentHasKeywordPredicate p ->
                    p.printedOnly()
                            ? PermanentCharacteristicPredicateEvaluator.hasPrintedKeyword(permanent, p.keyword())
                            : state.hasKeyword(p.keyword());
            case PermanentNamedPredicate p ->
                    CardNames.share(GameQueryService.namesOf(permanent, state.getName()), List.of(p.cardName()));
            case PermanentHasNoNamePredicate ignored ->
                    GameQueryService.namesOf(permanent, state.getName()).isEmpty();
            case PermanentNameInPredicate p ->
                    CardNames.share(GameQueryService.namesOf(permanent, state.getName()), p.cardNames());
            case PermanentHasProtectionFromColorPredicate p ->
                    state.hasProtectionColor(p.color());
            case PermanentHasSupertypePredicate p ->
                    hasSupertype(permanent, gameData, p.supertype());
            case PermanentIsHistoricPredicate ignored ->
                    state.hasCardType(CardType.ARTIFACT)
                            || hasSupertype(permanent, gameData, CardSupertype.LEGENDARY)
                            || state.hasSubtype(CardSubtype.SAGA);
            case PermanentNotPredicate p ->
                    !matchesPermanentPredicate(state, permanent, p.predicate(), filterContext);
            case PermanentAllOfPredicate p -> {
                for (PermanentPredicate nested : p.predicates()) {
                    if (!matchesPermanentPredicate(state, permanent, nested, filterContext)) {
                        yield false;
                    }
                }
                yield true;
            }
            case PermanentAnyOfPredicate p -> {
                for (PermanentPredicate nested : p.predicates()) {
                    if (matchesPermanentPredicate(state, permanent, nested, filterContext)) {
                        yield true;
                    }
                }
                yield false;
            }
            default -> predicates.matchesPermanentPredicate(permanent, predicate, filterContext);
        };
    }

    /**
     * Recursion-safe "the target's own controller controls a matching permanent" (Favorable
     * Destiny's "as long as its controller controls another creature"). The inner filter is part
     * of the ability's own predicate, so it goes back through the funnel rather than
     * {@link #matchesStaticLeaf}.
     */
    private boolean controllerControlsMatchingStatic(Permanent target,
                                                     PermanentControllerControlsPermanentPredicate predicate,
                                                     FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID controllerId = gameData.findControllerOf(target);
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;
        return battlefield.stream()
                .filter(candidate -> !predicate.excludeSelf() || !candidate.getId().equals(target.getId()))
                .anyMatch(candidate -> matchesStaticFilter(candidate, predicate.filter(), context));
    }

    /** Recursion-safe count of permanents matching a filter on the tested permanent's battlefield. */
    private boolean controllerControlsAtMostMatchingStatic(
            Permanent target, PermanentControllerControlsPermanentCountAtMostPredicate predicate,
            FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID controllerId = gameData.findControllerOf(target);
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;
        long matchingCount = battlefield.stream()
                .filter(candidate -> matchesStaticFilter(candidate, predicate.countFilter(), context))
                .limit((long) predicate.maxCount() + 1)
                .count();
        return matchingCount <= predicate.maxCount();
    }

    private boolean sharesNameWithAnotherControlledPermanentStatic(Permanent permanent, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID controllerId = gameData.findControllerOf(permanent);
        List<Permanent> controllerBattlefield = controllerId == null
                ? null
                : gameData.playerBattlefields.get(controllerId);
        if (controllerBattlefield == null) return false;
        List<String> names = predicates.names(permanent, context);
        return controllerBattlefield.stream()
                .anyMatch(other -> !other.getId().equals(permanent.getId())
                        && CardNames.share(names, predicates.names(other, context)));
    }

    private boolean sharesNameWithControlledCreatureOrGraveyardCreatureStatic(
            Permanent permanent, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID sourceControllerId = context == null ? null : context.sourceControllerId();
        UUID controllerId = sourceControllerId != null
                ? sourceControllerId : gameData.findControllerOf(permanent);
        if (controllerId == null) return false;
        List<String> names = predicates.names(permanent, context);
        List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(controllerId);
        boolean sharesWithControlledCreature = controllerBattlefield != null
                && controllerBattlefield.stream().anyMatch(other ->
                !other.getId().equals(permanent.getId())
                        && states.isCreatureForStaticEvaluation(other)
                        && CardNames.share(names, predicates.names(other, context)));
        boolean sharesWithGraveyardCreature = gameData.playerGraveyards
                .getOrDefault(controllerId, List.of()).stream()
                .anyMatch(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData, controllerId)
                        && CardNames.share(names, CardNames.of(card)));
        return sharesWithControlledCreature || sharesWithGraveyardCreature;
    }

    /**
     * The creature the source Equipment is attached to, on the recursion-safe path: attachment
     * state lives on the snapshot the static pass carries, so no layered query is needed to find
     * the host.
     */
    private Permanent equippedCreatureStatic(FilterContext context) {
        Permanent equipment = context == null ? null : context.sourcePermanentSnapshot();
        GameData gameData = context == null ? null : context.gameData();
        if (equipment == null || gameData == null || !equipment.isAttached()) return null;
        return gameQueryService.findPermanentById(gameData, equipment.getAttachedTo());
    }

    private Permanent enchantedCreatureStatic(FilterContext context) {
        Permanent aura = context == null ? null : context.sourcePermanentSnapshot();
        GameData gameData = context == null ? null : context.gameData();
        if (aura == null || gameData == null || !aura.isAttached()) return null;
        return gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
    }

    private Set<CardColor> recursionSafeColors(GameData gameData, Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.getColors();
        }
        return gameData != null ? gameData.colorsOf(permanent) : Set.copyOf(permanent.getEffectiveColors());
    }

    /**
     * Recursion-safe "blocking or blocked by the source" (Alms Beast's static lifelink grant).
     * Block assignments live on the permanents themselves, so the answer needs no layered
     * characteristic query; the source comes from the snapshot the static pass carries rather
     * than a battlefield lookup.
     */
    private boolean inCombatWithSourceStatic(Permanent permanent, FilterContext context) {
        Permanent source = context == null ? null : context.sourcePermanentSnapshot();
        if (source == null) return false;
        return PermanentCombatPredicateEvaluator.areBlockingOrBlocked(permanent, source);
    }

    /**
     * Recursion-safe "greatest mana value among all creatures" (Favor of the Mighty).
     * {@link GameQueryService#hasGreatestManaValueAmongAllCreatures} calls the fully layered
     * {@code isCreature}, which re-enters static-bonus assembly. Mana value is a copiable
     * characteristic unaffected by layer 7, so the printed value is authoritative.
     */
    private boolean hasGreatestManaValueAmongAllCreaturesStatic(Permanent target, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null || !matchesStaticLeaf(target, STATIC_CREATURE_LEAF)) {
            return false;
        }
        int greatest = -1;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent candidate : battlefield) {
                if (matchesStaticLeaf(candidate, STATIC_CREATURE_LEAF)) {
                    greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, candidate));
                }
            }
        }
        return gameQueryService.getPermanentManaValue(gameData, target) == greatest;
    }

    private boolean hasGreatestManaValueAmongAllArtifactsStatic(Permanent target, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null || !matchesStaticLeaf(target, new PermanentIsArtifactPredicate())) {
            return false;
        }
        int greatest = -1;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent candidate : battlefield) {
                if (matchesStaticLeaf(candidate, new PermanentIsArtifactPredicate())) {
                    greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, candidate));
                }
            }
        }
        return gameQueryService.getPermanentManaValue(gameData, target) == greatest;
    }

    private boolean hasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersStatic(
            Permanent target, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null
                || (!matchesStaticLeaf(target, STATIC_CREATURE_LEAF)
                && !matchesStaticLeaf(target, new PermanentIsPlaneswalkerPredicate()))) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        if (controllerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return false;
        }
        int greatest = -1;
        for (Permanent candidate : battlefield) {
            if (matchesStaticLeaf(candidate, STATIC_CREATURE_LEAF)
                    || matchesStaticLeaf(candidate, new PermanentIsPlaneswalkerPredicate())) {
                greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, candidate));
            }
        }
        return gameQueryService.getPermanentManaValue(gameData, target) == greatest;
    }

    /** The subtype the ability's source chose as it entered, or {@code null} if it made no choice. */
    private CardSubtype sourceChosenSubtype(FilterContext context) {
        Permanent source = characteristics.sourcePermanent(context);
        return source == null ? null : PredicateEvaluationService.sourceChoices(source, context).subtype();
    }

    private CardColor sourceChosenColor(FilterContext context) {
        Permanent source = characteristics.sourcePermanent(context);
        return source == null ? null : PredicateEvaluationService.sourceChoices(source, context).color();
    }

    private boolean hasExhaustActivatedAbilityForStaticEvaluation(Permanent permanent, FilterContext context) {
        CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
        if (state != null) {
            if (state.getGrantedActivatedAbilities().stream().anyMatch(ActivatedAbility::isExhaustAbility)) {
                return true;
            }
            if (state.isLosesAllAbilities() || state.isPrintedAbilitiesRemoved()) {
                return false;
            }
            return permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                    .filter(ability -> !state.isLosesAllNonManaAbilities()
                            || AbilityActivationService.isManaAbility(ability))
                    .anyMatch(ActivatedAbility::isExhaustAbility);
        }
        if (GameQueryService.isStaticEvaluationActive()) {
            return permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                    .anyMatch(ActivatedAbility::isExhaustAbility);
        }
        return characteristics.hasExhaustActivatedAbility(context == null ? null : context.gameData(), permanent);
    }

    private boolean hasManaAbilityForStaticEvaluation(Permanent permanent, FilterContext context) {
        CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
        if (state != null) {
            if (state.getGrantedActivatedAbilities().stream()
                    .anyMatch(AbilityActivationService::isManaAbility)) {
                return true;
            }
            if (state.isLosesAllAbilities()) {
                return false;
            }
            if (state.isLosesAllNonManaAbilities()) {
                return PermanentCharacteristicPredicateEvaluator.hasPrintedManaAbility(permanent.getCard())
                        || PermanentCharacteristicPredicateEvaluator.hasBasicLandIntrinsicManaAbility(state);
            }
            if (state.isPrintedAbilitiesRemoved()) {
                return PermanentCharacteristicPredicateEvaluator.hasBasicLandIntrinsicManaAbility(state);
            }
            return PermanentCharacteristicPredicateEvaluator.hasPrintedManaAbility(permanent.getCard())
                    || PermanentCharacteristicPredicateEvaluator.hasBasicLandIntrinsicManaAbility(state);
        }
        if (GameQueryService.isStaticEvaluationActive()) {
            return PermanentCharacteristicPredicateEvaluator.hasPrintedManaAbility(permanent.getCard());
        }
        return characteristics.hasManaAbility(context == null ? null : context.gameData(), permanent);
    }

    /**
     * The awakening counter, which makes a permanent a creature without any layer-4 effect saying so. Kept
     * alongside the state read because it is recorded on the permanent rather than as a floating effect.
     */
    private static boolean isOneShotAnimated(Permanent permanent) {
        return permanent.getCounterCount(CounterType.AWAKENING) > 0;
    }

    /**
     * Answers supertype predicates through the central effective-characteristic query so
     * persistent changes, the in-flight layered state, and global removals agree.
     */
    private boolean hasSupertype(Permanent permanent, GameData gameData, CardSupertype supertype) {
        return gameQueryService.hasEffectiveSupertype(gameData, permanent, supertype);
    }
}
