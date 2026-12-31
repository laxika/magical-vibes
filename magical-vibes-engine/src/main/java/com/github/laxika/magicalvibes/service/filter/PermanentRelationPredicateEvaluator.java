package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.filter.ControllerActivatedArtifactAbilityThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAdjacentToSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByActivePlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerDirectionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPermanentControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentCountAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerGraveyardCountAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceOrPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetOfTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentProtectedByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentProtectedByOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithActivationManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithEquippedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithProducedManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEnchantedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEquippedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesMostCommonColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithControlledTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithPermanentThatDealtDamageToSourceControllerLastTurnPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.CreatureCountSupport;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentRelationPredicate}, about whose it is, which object it is or what it shares. */
@RequiredArgsConstructor
final class PermanentRelationPredicateEvaluator {

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;

    boolean matches(Permanent permanent, PermanentRelationPredicate predicate, FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case ControllerActivatedArtifactAbilityThisTurnPredicate ignored ->
                    gameData != null && sourceControllerId != null
                            && ActivationHistory.activatedBy(gameData.turnHistory(), sourceControllerId,
                            ActivationHistory.ofArtifact());
            case PermanentSharesColorWithEquippedCreaturePredicate ignored -> {
                Permanent equipped = equippedCreatureOfSource(gameData, sourceCardId, filterContext);
                if (equipped == null) {
                    yield false;
                }
                Set<CardColor> equippedColors = gameQueryService.getEffectiveColors(gameData, equipped);
                yield !equippedColors.isEmpty() && gameQueryService.getEffectiveColors(gameData, permanent)
                        .stream().anyMatch(equippedColors::contains);
            }
            case PermanentSharesCreatureTypeWithEquippedCreaturePredicate ignored -> {
                Permanent equipped = equippedCreatureOfSource(gameData, sourceCardId, filterContext);
                yield equipped != null && gameQueryService.shareCreatureType(gameData, permanent, equipped);
            }
            case PermanentSharesCreatureTypeWithEnchantedCreaturePredicate ignored -> {
                Permanent enchanted = enchantedCreatureOfSource(gameData, sourceCardId, filterContext);
                yield enchanted != null && gameQueryService.shareCreatureType(gameData, permanent, enchanted);
            }
            case PermanentSharesCreatureTypeWithSourcePermanentPredicate ignored -> {
                Permanent source = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    // One that left is read as it last existed on the battlefield (CR 608.2h).
                    Permanent live = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                    source = live != null ? live : source;
                }
                if (source == null && gameData != null && sourceCardId != null) {
                    source = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield source != null && gameQueryService.shareCreatureType(gameData, permanent, source);
            }
            case PermanentSharesCardTypeWithSourcePermanentPredicate ignored ->
                    sharesCardTypeWith(permanent, filterContext,
                            filterContext == null ? null : filterContext.sourcePermanentSnapshot());
            case PermanentSharesCardTypeWithTriggeringPermanentPredicate shares ->
                    sharesCardTypeWithTriggeringPermanent(permanent, filterContext, shares.permanentTypesOnly());
            case PermanentControlledByTriggeringPermanentControllerPredicate ignored -> {
                Permanent triggering = predicates.liveTriggeringPermanent(filterContext);
                UUID triggeringControllerId = triggering != null ? gameData.findControllerOf(triggering)
                        : filterContext == null ? null : filterContext.triggeringPermanentControllerId();
                yield triggeringControllerId != null
                        && triggeringControllerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentSharesCreatureTypeWithTriggeringPermanentPredicate ignored -> {
                Permanent triggering = predicates.liveTriggeringPermanent(filterContext);
                if (triggering == null && filterContext != null) {
                    triggering = filterContext.triggeringPermanentSnapshot();
                }
                if (triggering != null) {
                    yield gameQueryService.shareCreatureType(gameData, permanent, triggering);
                }
                Card lastKnown = filterContext == null ? null : filterContext.triggeringPermanentLastKnownCard();
                yield lastKnown != null && sharesCreatureTypeWithLastKnownCard(gameData, permanent, lastKnown);
            }
            case PermanentControlledByTriggeringPlayerPredicate ignored -> {
                UUID triggeringPlayerId = filterContext == null ? null : filterContext.triggeringPlayerId();
                yield gameData != null && triggeringPlayerId != null
                        && triggeringPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentSharesCardTypeWithTargetCardPredicate ignored ->
                    sharesCardTypeWithTargetCard(permanent, filterContext);
            case PermanentSharesMostCommonColorPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                var counts = new java.util.EnumMap<CardColor, Integer>(CardColor.class);
                gameData.forEachPermanent((playerId, candidate) -> {
                    Set<CardColor> colors = gameQueryService.getEffectiveColors(gameData, candidate);
                    for (CardColor color : colors) {
                        counts.merge(color, 1, Integer::sum);
                    }
                });
                Set<CardColor> targetColors = gameQueryService.getEffectiveColors(gameData, permanent);
                yield targetColors.stream()
                        .anyMatch(color -> counts.values().stream()
                                .allMatch(count -> count <= counts.getOrDefault(color, 0)));
            }
            case PermanentProtectedByOpponentOfSourceControllerPredicate ignored ->
                    gameData != null && sourceControllerId != null
                            && gameQueryService.isBattle(gameData, permanent)
                            && permanent.getProtectorPlayerId() != null
                            && !sourceControllerId.equals(permanent.getProtectorPlayerId());
            case PermanentProtectedByDefendingPlayerPredicate ignored ->
                    gameData != null && filterContext != null
                            && gameQueryService.isBattle(gameData, permanent)
                            && permanent.getProtectorPlayerId() != null
                            && filterContext.defendingPlayerId() != null
                            && filterContext.defendingPlayerId().equals(permanent.getProtectorPlayerId());
            case PermanentAdjacentToSourcePredicate ignored ->
                    isAdjacentToSource(permanent, filterContext);
            case PermanentIsSourcePermanentPredicate ignored -> {
                if (filterContext == null) {
                    yield false;
                }
                if (filterContext.sourcePermanentId() != null) {
                    yield filterContext.sourcePermanentId().equals(permanent.getId());
                }
                Permanent sourcePermanent = filterContext.sourcePermanentSnapshot();
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && sourcePermanent.getId().equals(permanent.getId());
            }
            case PermanentIsSourceOrPairedPredicate ignored -> {
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (filterContext != null && filterContext.sourcePermanentId() != null && gameData != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && (sourcePermanent.getId().equals(permanent.getId())
                        || sourcePermanent.getId().equals(permanent.getPairedWithId()));
            }
            case PermanentIsTriggeringPermanentPredicate ignored -> {
                UUID triggeringPermanentId = filterContext == null
                        ? null : filterContext.triggeringPermanentId();
                yield triggeringPermanentId != null && triggeringPermanentId.equals(permanent.getId());
            }
            case PermanentIsTargetOfTriggeringSpellPredicate ignored -> filterContext != null
                    && filterContext.triggeringSpellTargetIds().contains(permanent.getId());
            case PermanentIsChosenPermanentPredicate chosen -> {
                // The source on the battlefield, else as it last existed there (a leaves-the-battlefield ability's
                // "that creature", the one put onto the battlefield with the departed Aura; CR 607.2c, 608.2h).
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    Permanent live = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                    if (live != null) {
                        sourcePermanent = live;
                    }
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null
                        && permanent.getId().equals(sourcePermanent.getLinkedChoice(chosen.link(),
                        filterContext == null ? null : filterContext.gainLink()));
            }
            case PermanentIsSourceCardPredicate ignored -> sourceObjectId(filterContext) != null
                    ? permanent.getId().equals(sourceObjectId(filterContext))
                    : sourceCardId != null && (permanent.getOriginalCard().getId().equals(sourceCardId)
                    // A permanent that is a copy of the source's card is identified by its current card.
                    || permanent.getCard().getId().equals(sourceCardId));
            case PermanentIsTargetCardPredicate ignored -> filterContext.targetCardId() != null
                    && permanent.getOriginalCard().getId().equals(filterContext.targetCardId());
            // Bound to the named permanents' creature types, card types or colors by the handler that has the resolving entry
            // (SubjectResolutionService.bindPermanentSubjects).
            case com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithPermanentsPredicate ignored ->
                    false;
            case com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithPermanentsPredicate ignored ->
                    false;
            case PermanentSharesColorWithPermanentsPredicate ignored -> false;
            case PermanentIsSpecificPermanentPredicate specific ->
                    specific.permanentId() != null && specific.permanentId().equals(permanent.getId());
            case PermanentControlledBySourceControllerPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                if (controllerBattlefield != null && controllerBattlefield.contains(permanent)) {
                    yield true;
                }
                if (filterContext.enteringControllerId() != null
                        && sourceControllerId.equals(filterContext.enteringControllerId())) {
                    yield true;
                }
                UUID triggeringPermanentControllerId = filterContext != null
                        && permanent.getId().equals(filterContext.triggeringPermanentId())
                        ? filterContext.triggeringPermanentControllerId()
                        : null;
                yield sourceControllerId.equals(triggeringPermanentControllerId != null
                        ? triggeringPermanentControllerId
                        : PredicateEvaluationService.lastKnownController(gameData, permanent));
            }
            case PermanentControlledByMonarchPredicate ignored ->
                    gameData != null && gameData.monarchPlayerId != null
                            && gameData.monarchPlayerId.equals(gameData.findControllerOf(permanent));
            case PermanentControlledByPlayerPredicate p ->
                    gameData != null && p.playerId() != null
                            && p.playerId().equals(gameData.findControllerOf(permanent));
            case PermanentControlledByPlayerDirectionPredicate p -> {
                if (gameData == null || sourceControllerId == null || p.direction() == null
                        || gameData.orderedPlayerIds.size() < 2) {
                    yield false;
                }
                int sourceControllerIndex = gameData.orderedPlayerIds.indexOf(sourceControllerId);
                int permanentControllerIndex = gameData.orderedPlayerIds.indexOf(
                        gameData.findControllerOf(permanent));
                yield sourceControllerIndex >= 0 && permanentControllerIndex >= 0
                        && permanentControllerIndex == Math.floorMod(
                        sourceControllerIndex + p.direction().turnOrderOffset(),
                        gameData.orderedPlayerIds.size());
            }
            case PermanentControlledBySourceChosenPlayerPredicate ignored -> {
                UUID chosenPlayerId = sourceChosenPlayerId(filterContext);
                yield gameData != null && chosenPlayerId != null
                        && chosenPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentControlledByActivePlayerPredicate ignored -> {
                if (gameData == null || gameData.activePlayerId == null) {
                    yield false;
                }
                List<Permanent> activeBattlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
                yield activeBattlefield != null && activeBattlefield.contains(permanent);
            }
            case PermanentControlledByDefendingPlayerPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = gameData.findControllerOf(permanent);
                UUID defendingPlayerId = filterContext == null ? null : filterContext.defendingPlayerId();
                yield controllerId != null && (defendingPlayerId != null
                        ? defendingPlayerId.equals(controllerId)
                        : gameData.currentStep == TurnStep.BEGINNING_OF_COMBAT
                        ? !controllerId.equals(gameData.activePlayerId)
                        : (gameQueryService.isDefendingPlayer(gameData, controllerId)
                        || (gameData.currentStep != null && gameData.currentStep.isCombatPhase()
                        && gameData.orderedPlayerIds.size() == 2 && !controllerId.equals(gameData.activePlayerId))));
            }
            case PermanentOwnedBySourceControllerPredicate ignored -> {
                yield predicates.ownedBySourceController(permanent, filterContext);
            }
            case PermanentControllerControlsPermanentPredicate controllerControlsPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                List<Permanent> targetBattlefield = targetController == null ? null
                        : gameData.playerBattlefields.get(targetController);
                yield targetBattlefield != null && targetBattlefield.stream()
                        .filter(p -> !controllerControlsPredicate.excludeSelf() || !p.getId().equals(permanent.getId()))
                        .anyMatch(p -> predicates.matchesPermanentPredicate(
                                p, controllerControlsPredicate.filter(), filterContext));
            }
            case PermanentControllerControlsPermanentCountAtMostPredicate countPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                List<Permanent> targetBattlefield = targetController == null ? null
                        : gameData.playerBattlefields.get(targetController);
                if (targetBattlefield == null) {
                    yield false;
                }
                long matchingCount = 0;
                for (Permanent controlledPermanent : targetBattlefield) {
                    if (predicates.matchesPermanentPredicate(
                            controlledPermanent, countPredicate.countFilter(), filterContext)) {
                        matchingCount += CreatureCountSupport.countsCreatures(countPredicate.countFilter())
                                ? CreatureCountSupport.creatureCount(gameData, controlledPermanent, gameQueryService) : 1;
                        if (matchingCount > countPredicate.maxCount()) {
                            break;
                        }
                    }
                }
                yield matchingCount <= countPredicate.maxCount();
            }
            case PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate damagePredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                if (targetController == null) {
                    yield false;
                }
                long sources = DamageHistory.sources(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.toPlayer(targetController))
                        .and(DamageHistory.bySubtype(damagePredicate.subtype()))).size();
                yield sources >= damagePredicate.minimumSources();
            }
            case PermanentControllerPoisonCountersAtLeastPredicate poisonPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                yield targetController != null
                        && gameData.playerPoisonCounters.getOrDefault(targetController, 0)
                        >= poisonPredicate.minimumPoisonCounters();
            }
            case PermanentControllerGraveyardCountAtLeastPredicate graveyardPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                List<Card> graveyard = targetController == null
                        ? null : gameData.playerGraveyards.get(targetController);
                long cardCount = graveyard == null
                        ? 0
                        : graveyard.stream().filter(card -> !card.isToken()).count();
                yield cardCount >= graveyardPredicate.minimumGraveyardCards();
            }
            case PermanentSharesNameWithImprintedCardPredicate ignored ->
                    sharesNameWithImprintedCard(gameData, permanent, sourceCardId, filterContext);
            case PermanentHasSameNameAsSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                yield CardNames.share(predicates.names(permanent, filterContext),
                        predicates.names(sourcePermanent, filterContext));
            }
            case PermanentSharesNameWithAnotherPermanentPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                List<String> names = predicates.names(permanent, filterContext);
                boolean[] foundOther = {false};
                gameData.forEachBattlefield((playerId, battlefield) -> {
                    if (foundOther[0]) return;
                    for (Permanent other : battlefield) {
                        if (!other.getId().equals(permanent.getId())
                                && CardNames.share(names, predicates.names(other, filterContext))) {
                            foundOther[0] = true;
                            return;
                        }
                    }
                });
                yield foundOther[0];
            }
            case PermanentSharesNameWithAnotherControlledPermanentPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = gameData.findControllerOf(permanent);
                List<Permanent> controllerBattlefield = controllerId == null
                        ? null
                        : gameData.playerBattlefields.get(controllerId);
                if (controllerBattlefield == null) {
                    yield false;
                }
                List<String> names = predicates.names(permanent, filterContext);
                yield controllerBattlefield.stream()
                        .anyMatch(other -> !other.getId().equals(permanent.getId())
                                && CardNames.share(names, predicates.names(other, filterContext)));
            }
            case PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = sourceControllerId != null
                        ? sourceControllerId : gameData.findControllerOf(permanent);
                if (controllerId == null) {
                    yield false;
                }
                List<String> names = predicates.names(permanent, filterContext);
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(controllerId);
                boolean sharesWithControlledCreature = controllerBattlefield != null
                        && controllerBattlefield.stream().anyMatch(other ->
                        !other.getId().equals(permanent.getId())
                                && gameQueryService.isCreature(gameData, other)
                                && CardNames.share(names, predicates.names(other, filterContext)));
                boolean sharesWithGraveyardCreature = gameData.playerGraveyards
                        .getOrDefault(controllerId, List.of()).stream()
                        .anyMatch(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData, controllerId)
                                && CardNames.share(names, CardNames.of(card)));
                yield sharesWithControlledCreature || sharesWithGraveyardCreature;
            }
            case PermanentSharesNameWithControlledTokenPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<String> names = predicates.names(permanent, filterContext);
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                yield controllerBattlefield != null && controllerBattlefield.stream()
                        .anyMatch(other -> other.getCard().isToken()
                                && CardNames.share(names, predicates.names(other, filterContext)));
            }
            // Bound to its players by the handler that has the resolving entry (SubjectResolutionService.bindChosenValues).
            case PermanentControlledByPlayersPredicate ignored -> false;
            // Fixed to the colors they read as the ability resolves (DamageSourceFilters).
            case PermanentSharesColorWithImprintedCardPredicate ignored -> false;
            case PermanentSharesColorWithActivationManaPredicate ignored -> false;
            case PermanentSharesColorWithProducedManaPredicate ignored -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                Set<CardColor> producedColors = resolving == null ? Set.of()
                        : resolving.getProducedManaColors().stream()
                                .filter(manaColor -> manaColor != ManaColor.COLORLESS)
                                .map(manaColor -> CardColor.valueOf(manaColor.name()))
                                .collect(Collectors.toSet());
                yield !producedColors.isEmpty() && predicates.matchesPermanentPredicate(permanent,
                        new PermanentColorInPredicate(producedColors), filterContext);
            }
            case PermanentSharesNameWithPermanentThatDealtDamageToSourceControllerLastTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                List<String> names = predicates.names(permanent, filterContext);
                yield CardNames.share(names, DamageHistory.sourceNames(gameData.pastTurns.lastTurn(),
                        DamageHistory.toPlayer(sourceControllerId).and(DamageHistory.byPermanent())));
            }
        };
    }

    /** Whether {@code permanent} shares a card type with {@code other}, a snapshot judged by its own types. */
    private boolean sharesCardTypeWith(Permanent permanent, FilterContext filterContext, Permanent other) {
        return sharesCardTypeWith(permanent, filterContext, other, false);
    }

    /**
     * Whether {@code permanent} shares a card type with {@code other}, a snapshot judged by its own types; with
     * {@code permanentTypesOnly} only a shared permanent type counts (CR 110.4).
     */
    private boolean sharesCardTypeWith(Permanent permanent, FilterContext filterContext, Permanent other,
                                       boolean permanentTypesOnly) {
        if (other == null) {
            return false;
        }
        GameData gameData = filterContext.gameData();
        Set<CardType> permanentTypes = gameData == null
                ? cardTypesWithoutGameData(permanent)
                : gameQueryService.getEffectiveCardTypes(gameData, permanent);
        return sharesType(cardTypesWithoutGameData(other), permanentTypes, permanentTypesOnly);
    }

    /**
     * Whether {@code permanent} shares a card type (with {@code permanentTypesOnly}, a permanent type, CR 110.4) with
     * the triggering permanent: the one on the battlefield with its current types, otherwise as it last existed there
     * (CR 608.2h), its departure snapshot or the context's.
     */
    private boolean sharesCardTypeWithTriggeringPermanent(Permanent permanent, FilterContext filterContext,
                                                          boolean permanentTypesOnly) {
        Permanent triggering = predicates.liveTriggeringPermanent(filterContext);
        if (triggering == null) {
            Permanent lastKnown = departedTriggeringPermanent(filterContext);
            if (lastKnown == null && filterContext != null) {
                lastKnown = filterContext.triggeringPermanentSnapshot();
            }
            return sharesCardTypeWith(permanent, filterContext, lastKnown, permanentTypesOnly);
        }
        Set<CardType> triggeringTypes = gameQueryService.getEffectiveCardTypes(filterContext.gameData(), triggering);
        return sharesType(triggeringTypes, gameQueryService.getEffectiveCardTypes(filterContext.gameData(), permanent),
                permanentTypesOnly);
    }

    private static boolean sharesType(Set<CardType> types, Set<CardType> otherTypes, boolean permanentTypesOnly) {
        return types.stream()
                .filter(type -> !permanentTypesOnly || type.isPermanentType())
                .anyMatch(otherTypes::contains);
    }

    /** The triggering permanent as it last existed on the battlefield, once it left this turn (CR 608.2h). */
    private Permanent departedTriggeringPermanent(FilterContext filterContext) {
        if (filterContext == null || filterContext.gameData() == null || filterContext.triggeringPermanentId() == null) {
            return null;
        }
        UUID triggeringPermanentId = filterContext.triggeringPermanentId();
        return filterContext.gameData().turnRecords.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> snapshot.getId().equals(triggeringPermanentId))
                .findFirst().orElse(null);
    }

    /**
     * Whether {@code permanent} shares a creature type with a permanent read as its last-known card (CR 608.2h): the
     * permanent's creature types as the layers give them now, the card's as they were when it left, which already
     * include the layers' changes (every creature type for a changeling whose types nothing replaced), so no effect
     * is applied to them again.
     */
    private boolean sharesCreatureTypeWithLastKnownCard(GameData gameData, Permanent permanent, Card lastKnown) {
        Set<CardSubtype> permanentTypes = gameQueryService.effectiveCreatureSubtypes(gameData, permanent);
        Set<CardSubtype> lastKnownTypes = lastKnown.getSubtypes().stream()
                .filter(CardSubtype::isCreatureType)
                .collect(java.util.stream.Collectors.toSet());
        return permanentTypes.stream().anyMatch(lastKnownTypes::contains);
    }

    private boolean sharesCardTypeWithTargetCard(Permanent permanent, FilterContext filterContext) {
        if (filterContext == null || filterContext.gameData() == null
                || filterContext.targetCardId() == null) {
            return false;
        }
        Card targetCard = gameQueryService.findCardInGraveyardById(
                filterContext.gameData(), filterContext.targetCardId());
        if (targetCard == null) {
            return false;
        }
        Set<CardType> permanentTypes = gameQueryService.getEffectiveCardTypes(
                filterContext.gameData(), permanent);
        return !Collections.disjoint(permanentTypes, gameQueryService.getCardTypes(
                targetCard, filterContext.gameData(), targetCard.getOwnerId()));
    }

    private Set<CardType> cardTypesWithoutGameData(Permanent permanent) {
        Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
        if (permanent.isFaceDown()) {
            cardTypes.addAll(permanent.getFaceDownCardTypes());
        } else {
            if (permanent.getCard().getType() != null) {
                cardTypes.add(permanent.getCard().getType());
            }
            cardTypes.addAll(permanent.getCard().getAdditionalTypes());
        }
        return cardTypes;
    }

    /**
     * The permanent the source is or was, {@code null} for a source known only by its card. A card that left the
     * battlefield and came back is another object (CR 400.7), so the permanent decides before the card does.
     */
    static UUID sourceObjectId(FilterContext context) {
        if (context.sourcePermanentId() != null) {
            return context.sourcePermanentId();
        }
        return context.sourcePermanentSnapshot() == null ? null : context.sourcePermanentSnapshot().getId();
    }

    boolean isAdjacentToSource(Permanent target, FilterContext context) {
        if (context == null || context.gameData() == null) {
            return false;
        }
        GameData gameData = context.gameData();
        Permanent source = context.sourcePermanentSnapshot();
        if (context.sourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        }
        if (source == null && context.sourceCardId() != null) {
            source = predicates.findPermanentByOriginalCardId(gameData, context.sourceCardId());
        }
        if (source == null) {
            return false;
        }

        UUID sourceControllerId = gameData.findControllerOf(source);
        UUID targetControllerId = gameData.findControllerOf(target);
        if (sourceControllerId == null || !sourceControllerId.equals(targetControllerId)) {
            return false;
        }
        List<Permanent> controlledPermanents = gameData.playerBattlefields.get(sourceControllerId);
        if (controlledPermanents == null) {
            return false;
        }
        List<Permanent> battlefield = controlledPermanents.stream()
                .filter(permanent -> {
                    CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
                    return state != null ? state.hasCardType(CardType.CREATURE)
                            : gameQueryService.isCreature(gameData, permanent);
                })
                .toList();
        int sourceIndex = indexOfPermanent(battlefield, source.getId());
        int targetIndex = indexOfPermanent(battlefield, target.getId());
        return sourceIndex >= 0 && targetIndex >= 0
                && Math.abs(sourceIndex - targetIndex) == 1;
    }

    private int indexOfPermanent(List<Permanent> battlefield, UUID permanentId) {
        for (int index = 0; index < battlefield.size(); index++) {
            if (permanentId.equals(battlefield.get(index).getId())) {
                return index;
            }
        }
        return -1;
    }

    /**
     * The creature the source Equipment is attached to, on the fully layered path, or {@code null}
     * while the Equipment is unattached or unfindable. The source is located by card id when the
     * board is at hand and falls back to the snapshot the caller carries.
     */
    private Permanent equippedCreatureOfSource(GameData gameData, UUID sourceCardId, FilterContext filterContext) {
        if (gameData == null) return null;
        Permanent equipment = sourceCardId == null ? null
                : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        if ((equipment == null || !equipment.isAttached()) && filterContext != null) {
            // An ability that already triggered keeps referring to the creature the Equipment was
            // attached to when it triggered, even if the Equipment has since become unattached.
            Permanent snapshot = filterContext.sourcePermanentSnapshot();
            if (equipment == null || (snapshot != null && snapshot.isAttached())) {
                equipment = snapshot;
            }
        }
        if (equipment == null || !equipment.isAttached()) return null;
        Permanent equipped = gameQueryService.findPermanentById(gameData, equipment.getAttachedTo());
        if (equipped == null && filterContext != null && filterContext.attachedPermanentSnapshot() != null
                && filterContext.attachedPermanentSnapshot().getId().equals(equipment.getAttachedTo())) {
            // The creature left the battlefield after the ability triggered: use its last-known information.
            return filterContext.attachedPermanentSnapshot();
        }
        return equipped;
    }

    private Permanent enchantedCreatureOfSource(GameData gameData, UUID sourceCardId,
                                                FilterContext filterContext) {
        if (gameData == null) return null;
        Permanent aura = sourceCardId == null ? null : predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        if (aura == null && filterContext != null) {
            aura = filterContext.sourcePermanentSnapshot();
        }
        if (aura == null || !aura.isAttached()) return null;
        return gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
    }

    UUID sourceChosenPlayerId(FilterContext context) {
        if (context == null) {
            return null;
        }
        Permanent source = context.sourcePermanentSnapshot();
        if (source == null && context.gameData() != null && context.sourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        }
        if (source == null && context.gameData() != null && context.sourceCardId() != null) {
            source = predicates.findPermanentByOriginalCardId(context.gameData(), context.sourceCardId());
        }
        return source == null ? null : PredicateEvaluationService.sourceChoices(source, context).player();
    }

    /**
     * Whether {@code permanent} has the same name as the card imprinted on the source while that
     * card is still in exile ("a land with the same name as the exiled card": Extraplanar Lens).
     */
    boolean sharesNameWithImprintedCard(GameData gameData, Permanent permanent, UUID sourceCardId,
                                        FilterContext filterContext) {
        if (gameData == null || sourceCardId == null) {
            return false;
        }
        Permanent source = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
        Card imprinted = source == null ? null : gameData.getImprintedCard(source.getCard());
        return imprinted != null && gameData.findExiledCard(imprinted.getId()) != null
                && CardNames.share(predicates.names(permanent, filterContext), CardNames.of(imprinted));
    }
}
