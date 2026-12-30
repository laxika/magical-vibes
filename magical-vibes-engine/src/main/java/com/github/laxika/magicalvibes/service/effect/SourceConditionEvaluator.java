package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.condition.ActivationCount;
import com.github.laxika.magicalvibes.model.condition.BlockedByMinCreatures;
import com.github.laxika.magicalvibes.model.condition.CameUnderControlSinceLastUpkeep;
import com.github.laxika.magicalvibes.model.condition.CameUnderControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardDirectlyAboveSelfInGraveyard;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardsAboveSelfInGraveyard;
import com.github.laxika.magicalvibes.model.condition.DevouredCreature;
import com.github.laxika.magicalvibes.model.condition.DidntAttack;
import com.github.laxika.magicalvibes.model.condition.Enchanted;
import com.github.laxika.magicalvibes.model.condition.EnchantedCreatureDidntAttack;
import com.github.laxika.magicalvibes.model.condition.EnchantedPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.Equipped;
import com.github.laxika.magicalvibes.model.condition.EquippedCreatureDidntDealCombatDamageToCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.EquippedCreatureHasAtLeastEquipment;
import com.github.laxika.magicalvibes.model.condition.ExiledCardTypeThreshold;
import com.github.laxika.magicalvibes.model.condition.ImprintedCardMatches;
import com.github.laxika.magicalvibes.model.condition.ImprintedCardNameMatchesEnteringPermanent;
import com.github.laxika.magicalvibes.model.condition.PutCounterOnSourceThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfDealtDamageToCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfDealtDamageToOpponentThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfHasKeyword;
import com.github.laxika.magicalvibes.model.condition.SourceAddedManaThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedBattleThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedDuringControllersLastTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedOrBlockedThisCombat;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedOrBlockedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisCombat;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackingPlayer;
import com.github.laxika.magicalvibes.model.condition.SourceAttacksActivatingPlayer;
import com.github.laxika.magicalvibes.model.condition.SourceBlockedOrWasBlockedByColorThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceBlocksWithAtLeastAndOnlyMatchingBlockers;
import com.github.laxika.magicalvibes.model.condition.SourceCanSoulbond;
import com.github.laxika.magicalvibes.model.condition.SourceCardInCommandZone;
import com.github.laxika.magicalvibes.model.condition.SourceCardInExile;
import com.github.laxika.magicalvibes.model.condition.SourceCardInExileWithCounter;
import com.github.laxika.magicalvibes.model.condition.SourceCardInGraveyard;
import com.github.laxika.magicalvibes.model.condition.SourceCardOnBattlefield;
import com.github.laxika.magicalvibes.model.condition.SourceCardSuspended;
import com.github.laxika.magicalvibes.model.condition.SourceCardToughnessAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceClassLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceCondition;
import com.github.laxika.magicalvibes.model.condition.SourceCounterCountParity;
import com.github.laxika.magicalvibes.model.condition.SourceDamagedCreatureDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceDealtDamageToTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceExertedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceExiledDifferentManaValuesThreshold;
import com.github.laxika.magicalvibes.model.condition.SourceExploitedTriggeringPermanent;
import com.github.laxika.magicalvibes.model.condition.SourceHasChosenMode;
import com.github.laxika.magicalvibes.model.condition.SourceHasColor;
import com.github.laxika.magicalvibes.model.condition.SourceHasDealtDamage;
import com.github.laxika.magicalvibes.model.condition.SourceHasSubtype;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttached;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttackingOrBlocking;
import com.github.laxika.magicalvibes.model.condition.SourceIsBlocked;
import com.github.laxika.magicalvibes.model.condition.SourceIsCreature;
import com.github.laxika.magicalvibes.model.condition.SourceIsEnchantment;
import com.github.laxika.magicalvibes.model.condition.SourceIsHarnessed;
import com.github.laxika.magicalvibes.model.condition.SourceIsMonstrous;
import com.github.laxika.magicalvibes.model.condition.SourceIsMotivated;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.condition.SourceIsPaired;
import com.github.laxika.magicalvibes.model.condition.SourceIsPrepared;
import com.github.laxika.magicalvibes.model.condition.SourceIsRenowned;
import com.github.laxika.magicalvibes.model.condition.SourceIsRingBearer;
import com.github.laxika.magicalvibes.model.condition.SourceIsSaddled;
import com.github.laxika.magicalvibes.model.condition.SourceIsSolved;
import com.github.laxika.magicalvibes.model.condition.SourceIsSuspected;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.condition.SourceIsToken;
import com.github.laxika.magicalvibes.model.condition.SourceKeepsPermanentPhasedOut;
import com.github.laxika.magicalvibes.model.condition.SourceLibraryPlayPermissionUsedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceMatchesPermanentPredicate;
import com.github.laxika.magicalvibes.model.condition.SourcePairedWithSoulboundCreature;
import com.github.laxika.magicalvibes.model.condition.SourcePowerParity;
import com.github.laxika.magicalvibes.model.condition.SourceRegeneratedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceRemainsTapped;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.condition.SourceStartedTurnUntapped;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.condition.SourceWasBlockedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceWasCastWithEscape;
import com.github.laxika.magicalvibes.model.condition.SourceWasCrewedBySubtypeThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceWasSecondSpellCastThisTurn;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link SourceCondition}, a condition about the source of an ability. */
@RequiredArgsConstructor
final class SourceConditionEvaluator {

    private static final ThreadLocal<Set<UUID>> SELF_KEYWORD_EVALUATION =
            ThreadLocal.withInitial(HashSet::new);

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    boolean isMet(GameData gameData, SourceCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case SourceAttacksActivatingPlayer ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null
                        && source.isAttacking()
                        && ctx.controllerId() != null
                        && gameData.playerIds.contains(ctx.controllerId())
                        && ctx.controllerId().equals(source.getAttackTarget());
            }
            case CameUnderControlThisTurn ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                UUID currentController = source == null ? null
                        : gameQueryService.findPermanentController(gameData, source.getId());
                // A source that has left the battlefield is judged by its last-known information.
                yield source != null && source.isSummoningSick()
                        && (ctx.controllerId() == null || currentController == null
                        || ctx.controllerId().equals(currentController));
            }
            case CameUnderControlSinceLastUpkeep ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                UUID currentController = source == null ? null
                        : gameQueryService.findPermanentController(gameData, source.getId());
                // A source that has left the battlefield is judged by its last-known information.
                yield source != null && source.getControllerUpkeepsSinceControlled() <= 1
                        && (ctx.controllerId() == null || currentController == null
                        || ctx.controllerId().equals(currentController));
            }
            case CardDiscardedThisTurn ignored ->
                    ctx.controllerId() != null
                            && ctx.sourceCard() != null
                            && LibraryHistory.discardedAndInGraveyard(gameData.turnHistory(), ctx.controllerId(),
                            ctx.sourceCard().getId());
            case SourceEnteredThisTurn ignored ->
                    sourceEnteredThisTurn(gameData, ctx);
            case SourceEnteredBattlefieldThisTurn ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && sourceEnteredBattlefieldThisTurn(gameData, ctx, source);
            }
            case Equipped ignored ->
                    isSourceEquipped(gameData, ctx);
            case EquippedCreatureDidntDealCombatDamageToCreatureThisTurn ignored ->
                    equippedCreatureDidntDealCombatDamageToCreatureThisTurn(gameData, ctx);
            case EquippedCreatureHasAtLeastEquipment c ->
                    equippedCreatureHasAtLeastEquipment(gameData, ctx, c.minimum());
            case Enchanted ignored ->
                    isSourceEnchanted(gameData, ctx);
            case SourceRegeneratedThisTurn ignored ->
                    conditions.sourcePermanent(gameData, ctx) != null && PermanentStatusHistory.timesRegenerated(
                            gameData.turnHistory(), conditions.sourcePermanent(gameData, ctx).getId()) > 0;
            case CardsAboveSelfInGraveyard c ->
                    countCardsAboveSelfInGraveyard(gameData, ctx, c) >= c.threshold();
            case CardDirectlyAboveSelfInGraveyard c ->
                    matchesCardDirectlyAboveSelfInGraveyard(gameData, ctx, c);
            case ExiledCardTypeThreshold c ->
                    countExiledCardTypesWithSource(gameData, ctx) >= c.threshold();
            case SourceExploitedTriggeringPermanent ignored ->
                    ctx.sourcePermanentId() != null && ctx.triggeringPermanentId() != null
                            && gameData.exploitedPermanentIdsBySource
                            .getOrDefault(ctx.sourcePermanentId(), java.util.Set.of())
                            .contains(ctx.triggeringPermanentId());
            case SourceWasCastWithEscape ignored ->
                    ctx.sourcePermanent() != null && ctx.sourcePermanent().isEscaped();
            case DidntAttack ignored ->
                    sourceDidntAttackThisTurn(gameData, ctx);
            case EnchantedCreatureDidntAttack ignored ->
                    enchantedCreatureDidntAttackThisTurn(gameData, ctx);
            case EnchantedPermanentMatches c ->
                    enchantedPermanentMatches(gameData, ctx, c.filter());
            case SelfDealtDamageThisTurn c ->
                    ctx.sourcePermanentId() != null
                            && DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId()))
                            >= c.minimumAmount();
            case SelfDealtDamageToCreatureThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && DamageHistory.any(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId())
                                    .and(DamageHistory.toCreature())
                                    .and(damage -> !damage.toPermanent(ctx.sourcePermanentId())));
            case SourceHasDealtDamage c ->
                    ctx.sourcePermanentId() != null
                            && (c.combatOnly()
                                    ? gameData.permanentsThatHaveDealtCombatDamage
                                    : gameData.permanentsThatHaveDealtDamage)
                                    .contains(ctx.sourcePermanentId());
            case SelfDealtDamageToOpponentThisTurn ignored ->
                    sourceDealtDamageToOpponentThisTurn(gameData, ctx);
            case SourceDealtDamageToTargetPlayerThisTurn c -> {
                UUID thatPlayerId = conditions.thatPlayer(gameData, ctx);
                yield thatPlayerId != null && ctx.sourcePermanentId() != null
                        && DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId())
                                .and(DamageHistory.toPlayer(thatPlayerId))) >= c.minimum();
            }
            case SourceKeepsPermanentPhasedOut ignored ->
                    ctx.sourcePermanentId() != null
                            && !gameData.permanentsPhasedOutBySource
                            .getOrDefault(ctx.sourcePermanentId(), Set.of()).isEmpty();
            case SourceDamagedCreatureDiedThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && !DamageHistory.damagedCreatureDeaths(gameData.turnHistory(),
                                    DamageHistory.by(ctx.sourcePermanentId())).isEmpty();
            case ActivationCount c ->
                    activationCountThisTurn(gameData, ctx, c.abilityIndex()) >= c.threshold();
            case PutCounterOnSourceThisTurn c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && (c.byAnyPlayer()
                        ? CounterHistory.countersPutOn(gameData.turnHistory(), source.getId())
                        : CounterHistory.putCountersOn(gameData.turnHistory(), ctx.controllerId(), source.getId()));
            }
            case SourceWasSecondSpellCastThisTurn ignored ->
                    ctx.controllerId() != null
                            && ctx.sourceCard() != null
                            && gameData.getSpellsCastThisTurn(ctx.controllerId()).size() > 1
                            && ctx.sourceCard().getId().equals(
                            gameData.getSpellsCastThisTurn(ctx.controllerId()).get(1).getId());
            case SourceMatchesPermanentPredicate c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && conditions.matchesPermanent(gameData, source, c.predicate(), ctx);
            }
            case SourceHasSubtype c ->
                    sourceHasSubtype(gameData, ctx, c.subtype());
            case SourceWasCrewedBySubtypeThisTurn c ->
                    sourceWasCrewedBySubtypeThisTurn(gameData, ctx, c.subtype());
            case SourceHasColor c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && gameQueryService.getEffectiveColors(gameData, source).contains(c.color());
            }
            case SourceHasChosenMode c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null
                        && ConditionEvaluationService.sourceChoices(source, ctx).modes().contains(c.mode());
            }
            case SelfHasKeyword c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && selfHasKeyword(gameData, source, c.keyword());
            }
            case SourceCardInCommandZone ignored ->
                    isSourceCardInCommandZone(gameData, ctx);
            case SourceCardOnBattlefield ignored ->
                    isSourceCardOnBattlefield(gameData, ctx);
            case SourceCardInGraveyard c ->
                    isSourceCardInGraveyard(gameData, ctx, c.controllersOnly())
                            && (ctx.sourceGraveyardEntryVersion() < 0
                            || gameData.graveyardEntryVersion(sourceObjectCard(ctx).getId())
                            == ctx.sourceGraveyardEntryVersion());
            case SourceCardInExile ignored ->
                    isSourceCardInExile(gameData, ctx);
            case SourceCardInExileWithCounter c -> ctx.sourceCard() != null
                    && gameData.exiledCardHasCounter(ctx.sourceCard().getId(), c.kind())
                    && gameData.findExiledCard(ctx.sourceCard().getId()) != null;
            case SourceCardToughnessAtLeast c ->
                    sourceCardToughnessAtLeast(gameData, ctx, c.threshold());
            case SourceCardSuspended ignored ->
                    isSourceCardSuspended(gameData, ctx);
            case SourceAttackedOrBlockedThisCombat ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && (CombatHistory.attacked(gameData.turnHistory(), source.getId())
                        || CombatHistory.blocked(gameData.turnHistory(), source.getId()));
            }
            case SourceAttackedOrBlockedThisTurn ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && (AttackHistory.creatureAttacked(gameData.turnHistory(), source.getId())
                        || BlockHistory.blocked(gameData.turnHistory(), source.getId()));
            }
            case SourceAttackedThisTurn ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && AttackHistory.creatureAttacked(gameData.turnHistory(), source.getId());
            }
            case SourceAttackedDuringControllersLastTurn ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && AttackHistory.creatureAttacked(gameData.pastTurns.lastTurnOf(
                        gameQueryService.findPermanentController(gameData, source.getId())), source.getId());
            }
            case SourceIsPaired ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.getPairedWithId() != null;
            }
            case SourcePairedWithSoulboundCreature ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                Permanent partner = source == null || source.getPairedWithId() == null
                        ? null
                        : gameQueryService.findPermanentById(gameData, source.getPairedWithId());
                yield partner != null && gameQueryService.hasKeyword(gameData, partner, Keyword.SOULBOND);
            }
            case SourceIsRingBearer ignored ->
                    ctx.controllerId() != null
                            && ctx.sourcePermanentId() != null
                            && ctx.sourcePermanentId().equals(gameData.ringBearerId(ctx.controllerId()));
            case SourceCanSoulbond ignored ->
                    canSoulbond(gameData, ctx);
            case SourceIsRenowned ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isRenowned();
            }
            case SourceIsSuspected ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isSuspected();
            }
            case SourceIsPrepared ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isPrepared();
            }
            case SourceIsMonstrous ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isMonstrous();
            }
            case SourceIsMotivated ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && ctx.controllerId() != null && ctx.controllerId().equals(source.getMotivatedByPlayerId());
            }
            case SourceIsHarnessed ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isHarnessed();
            }
            case SourceIsSaddled ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && CrewHistory.isSaddled(gameData.turnHistory(), source.getId());
            }
            case SourceIsSolved ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isSolved();
            }
            case SourceClassLevelAtLeast c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.getClassLevel() >= c.level();
            }
            case SourceExiledDifferentManaValuesThreshold c ->
                    ctx.sourcePermanentId() != null
                            && gameData.exiledCards.stream()
                                    .filter(e -> e.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()))
                                    .filter(e -> !e.card().isToken())
                                    .map(e -> gameData.manaValueOf(e.card()))
                                    .distinct()
                                    .count() >= c.threshold();
            case SourceCounterCountParity c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                int counterCount = source == null
                        ? -1
                        : source.getCounters().values().stream().mapToInt(Integer::intValue).sum();
                yield source != null && c.parity().matches(counterCount);
            }
            case SourcePowerParity c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                int power = source == null ? 0
                        : GameQueryService.isStaticEvaluationActive()
                        ? gameQueryService.powerForStaticFilter(source)
                        : gameQueryService.getEffectivePower(gameData, source);
                yield source != null && c.parity().matches(power);
            }
            case SourceAddedManaThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && gameData.turnRecords.permanentsThatAddedManaWithAbility.contains(ctx.sourcePermanentId());
            case SourceExertedThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && KeywordActionHistory.exerted(gameData.turnHistory(), ctx.sourcePermanentId());
            case SourceAttackedBattleThisTurn ignored ->
                    AttackHistory.attackedBattle(gameData.turnHistory(), ctx.sourcePermanentId());
            case SourceAttackingPlayer ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isAttacking() && source.getAttackTarget() != null
                        && gameData.playerIds.contains(source.getAttackTarget());
            }
            case DevouredCreature ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && !source.getDevouredCreatures().isEmpty();
            }
            case SourceUntapped ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && !source.isTapped();
            }
            case SourceStartedTurnUntapped ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isUntappedAtTurnStart();
            }
            case SourceBlockedOrWasBlockedByColorThisTurn c ->
                    BlockHistory.blockedOrWasBlockedBy(gameData.turnHistory(), ctx.sourcePermanentId(),
                            opponent -> opponent.colors().contains(c.color()));
            case SourceWasBlockedThisTurn ignored ->
                    BlockHistory.wasBlocked(gameData.turnHistory(), ctx.sourcePermanentId());
            case SourceAttackedThisCombat ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && CombatHistory.attacked(gameData.turnHistory(), source.getId());
            }
            case SourceIsAttacking ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isAttacking();
            }
            case SourceIsBlocked ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isAttacking()
                        && (source.isBlockedWithoutBlockers() || countBlockersOfSource(gameData, ctx) > 0);
            }
            case SourceIsAttackingOrBlocking ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && (source.isAttacking() || source.isBlocking());
            }
            case SourceIsCreature ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && conditions.isCreatureForCondition(gameData, source);
            }
            case SourceIsEnchantment ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && gameQueryService.isEnchantment(gameData, source);
            }
            case SourceIsOnBattlefield ignored -> ctx.sourcePermanentId() != null
                    && gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId()) != null;
            case SourceIsTapped ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isTapped();
            }
            case SourceRemainsTapped c -> {
                Permanent source = ctx.sourcePermanentId() == null ? null
                        : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
                yield source != null && source.isTapped() && source.getUntapSequence() == c.untapSequence();
            }
            case SourceLibraryPlayPermissionUsedThisTurn ignored -> ctx.sourcePermanentId() != null
                    && gameData.turnRecords.libraryPlayPermissionsUsed.contains(ctx.sourcePermanentId());
            case SourceIsAttached ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isAttached();
            }
            case SourceRoomDoorUnlocked c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isRoomDoorUnlocked(c.doorIndex());
            }
            case SourceIsToken ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && gameQueryService.isToken(gameData, source);
            }
            case BlockedByMinCreatures c ->
                    countBlockersOfSource(gameData, ctx) >= c.minBlockers();
            case SourceBlocksWithAtLeastAndOnlyMatchingBlockers c ->
                    sourceBlocksWithAtLeastAndOnlyMatchingBlockers(gameData, ctx, c);
            case ImprintedCardMatches c -> imprintedCardMatches(gameData, ctx, c);
            case ImprintedCardNameMatchesEnteringPermanent ignored ->
                    imprintedCardNameMatches(gameData, ctx);
        };
    }

    /** True when the stack entry's source card object is still in its controller's command zone. */
    private boolean isSourceCardInCommandZone(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() != null) return false;
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        List<Card> commandZone = gameData.playerCommandZones.get(ctx.controllerId());
        return commandZone != null && commandZone.contains(ctx.sourceCard());
    }

    /** True when the source card is represented by a permanent on a battlefield. */
    private boolean isSourceCardOnBattlefield(GameData gameData, ConditionContext ctx) {
        return ctx.sourcePermanentId() != null
                && gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId()) != null;
    }

    /**
     * "This card" outside the battlefield: the physical card of the source permanent, which is not the card a copy or a
     * back face shows ({@link StackEntry#getSourceObjectCard()}), else the source card.
     */
    private static Card sourceObjectCard(ConditionContext ctx) {
        if (ctx.resolvingEntry() != null && ctx.resolvingEntry().getCard() == ctx.sourceCard()) {
            return ctx.resolvingEntry().getSourceObjectCard();
        }
        return ctx.sourcePermanent() != null && ctx.sourcePermanent().getOriginalCard() != null
                ? ctx.sourcePermanent().getOriginalCard() : ctx.sourceCard();
    }

    /** True when the source card object is in a graveyard, with {@code controllersOnly} the source's controller's. */
    private boolean isSourceCardInGraveyard(GameData gameData, ConditionContext ctx, boolean controllersOnly) {
        Card source = sourceObjectCard(ctx);
        return source != null && gameData.playerGraveyards.entrySet().stream()
                .filter(graveyard -> !controllersOnly || graveyard.getKey().equals(ctx.controllerId()))
                .map(Map.Entry::getValue)
                .flatMap(List::stream)
                .anyMatch(card -> card.getId().equals(source.getId()));
    }

    /** True when the source card is currently in exile. */
    private boolean isSourceCardInExile(GameData gameData, ConditionContext ctx) {
        Card source = sourceObjectCard(ctx);
        return source != null && gameData.findExiledCard(source.getId()) != null;
    }

    /** True when the source card's printed toughness plus its perpetual modifiers meets the threshold. */
    private boolean sourceCardToughnessAtLeast(GameData gameData, ConditionContext ctx, int threshold) {
        if (ctx.sourceCard() == null || ctx.sourceCard().getToughness() == null) return false;
        CardPowerToughnessModifier modifier = gameData.perpetualCardPowerToughnessModifiers
                .get(ctx.sourceCard().getId());
        int toughness = ctx.sourceCard().getToughness() + (modifier == null ? 0 : modifier.toughness());
        return toughness >= threshold;
    }

    /** True when the source card is suspended (CR 702.62b). */
    private boolean isSourceCardSuspended(GameData gameData, ConditionContext ctx) {
        return ctx.sourceCard() != null && gameData.isSuspended(ctx.sourceCard().getId());
    }

    /**
     * Whether the source currently has the keyword after the layered ability pass (so a later grant of the
     * keyword restores it after an earlier removal). A conditional static ability that depends on its own
     * source's keywords re-enters the layered pass; the nested evaluation falls back to the permanent's own
     * keyword state instead of recursing.
     */
    private boolean selfHasKeyword(GameData gameData, Permanent source, Keyword keyword) {
        CharacteristicState layered = LayerSystemService.activeStateFor(source.getId());
        if (layered != null) {
            return layered.hasKeyword(keyword);
        }
        Set<UUID> evaluating = SELF_KEYWORD_EVALUATION.get();
        if (!evaluating.add(source.getId())) {
            return source.hasKeyword(keyword);
        }
        try {
            return gameQueryService.hasKeyword(gameData, source, keyword);
        } finally {
            evaluating.remove(source.getId());
            if (evaluating.isEmpty()) {
                SELF_KEYWORD_EVALUATION.remove();
            }
        }
    }

    private boolean isSourceEquipped(GameData gameData, ConditionContext ctx) {
        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) return false;
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            // CR 608.2h: a source that has left the battlefield is judged by its last-known information.
            Permanent snapshot = ctx.sourcePermanent();
            Integer lastKnownEquipment = snapshot == null ? null : snapshot.getLastKnownEquipmentCount();
            return lastKnownEquipment != null && lastKnownEquipment > 0;
        }
        return gameQueryService.isEquipped(gameData, source);
    }

    private boolean equippedCreatureDidntDealCombatDamageToCreatureThisTurn(GameData gameData,
                                                                             ConditionContext ctx) {
        Permanent equipment = ctx.sourcePermanent();
        if (equipment == null && ctx.sourcePermanentId() != null) {
            equipment = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        }
        if (equipment == null || !equipment.isAttached()) return false;
        UUID equippedCreatureId = equipment.getAttachedTo();
        return equippedCreatureId != null
                && gameQueryService.findPermanentById(gameData, equippedCreatureId) != null
                && !DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(equippedCreatureId)).and(DamageHistory.toCreature()));
    }

    private boolean equippedCreatureHasAtLeastEquipment(GameData gameData, ConditionContext ctx, int minimum) {
        Permanent equipment = ctx.sourcePermanent();
        if (equipment == null && ctx.sourcePermanentId() != null) {
            equipment = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        }
        if (equipment == null || !equipment.isAttached()) return false;

        UUID equippedCreatureId = equipment.getAttachedTo();
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.isAttached()
                        && equippedCreatureId.equals(permanent.getAttachedTo())
                        && gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.EQUIPMENT)) {
                    count++;
                    if (count >= minimum) return true;
                }
            }
        }
        return false;
    }

    private boolean isSourceEnchanted(GameData gameData, ConditionContext ctx) {
        return countAurasAttachedToSource(gameData, ctx) > 0;
    }

    private int countAurasAttachedToSource(GameData gameData, ConditionContext ctx) {
        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) return 0;
        if (gameQueryService.findPermanentById(gameData, sourcePermanentId) == null
                && ctx.sourcePermanent() != null && ctx.sourcePermanent().getLastKnownAuraCount() != null) {
            return ctx.sourcePermanent().getLastKnownAuraCount();
        }
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(playerId);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (sourcePermanentId.equals(perm.getAttachedTo())
                        && gameQueryService.hasEffectiveSubtype(gameData, perm, CardSubtype.AURA)) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Counts cards matching the condition's filter positioned above the source card in its
     * controller's (ordered) graveyard. The graveyard is a list where later indices are higher
     * on the pile; "above" therefore means a strictly greater index than the source card.
     */
    private int countCardsAboveSelfInGraveyard(GameData gameData, ConditionContext ctx, CardsAboveSelfInGraveyard c) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return 0;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null) return 0;
        int selfIndex = -1;
        for (int i = 0; i < graveyard.size(); i++) {
            if (graveyard.get(i).getId().equals(ctx.sourceCard().getId())) {
                selfIndex = i;
                break;
            }
        }
        if (selfIndex < 0) return 0;
        int count = 0;
        for (int i = selfIndex + 1; i < graveyard.size(); i++) {
            Card above = graveyard.get(i);
            if (above.isToken()) continue;
            if (c.filter() == null
                    || predicateEvaluationService.matchesCardPredicate(above, c.filter(), null, gameData, ctx.controllerId())) {
                count++;
            }
        }
        return count;
    }

    /**
     * Checks whether the card immediately above the source card in its controller's (ordered)
     * graveyard matches the condition's filter. Later indices are higher on the pile, so "directly
     * above" is exactly index {@code selfIndex + 1}.
     */
    private boolean matchesCardDirectlyAboveSelfInGraveyard(GameData gameData, ConditionContext ctx,
                                                            CardDirectlyAboveSelfInGraveyard c) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null) return false;
        int selfIndex = -1;
        for (int i = 0; i < graveyard.size(); i++) {
            if (graveyard.get(i).getId().equals(ctx.sourceCard().getId())) {
                selfIndex = i;
                break;
            }
        }
        if (selfIndex < 0 || selfIndex + 1 >= graveyard.size()) return false;
        Card above = graveyard.get(selfIndex + 1);
        return c.filter() == null
                || predicateEvaluationService.matchesCardPredicate(above, c.filter(), null, gameData, ctx.controllerId());
    }

    private boolean sourceDidntAttackThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null) return true;
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        if (source == null) return false;
        return !AttackHistory.creatureAttacked(gameData.turnHistory(), source.getId());
    }

    /**
     * True if the creature the source Aura is attached to didn't attack this turn. Used by
     * Aggression's end-step trigger, which checks the enchanted creature rather than the source.
     */
    private boolean enchantedCreatureDidntAttackThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.targetId() != null) {
            Permanent enchanted = gameQueryService.findPermanentById(gameData, ctx.targetId());
            // A creature that attacked never got its end-step trigger, so one that has since left
            // the battlefield did not attack (Insubordination keeps damaging its former controller).
            return enchanted == null
                    || !AttackHistory.creatureAttacked(gameData.turnHistory(), enchanted.getId());
        }
        Permanent aura = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (aura == null || !aura.isAttached()) return false;
        Permanent enchanted = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) return false;
        return !AttackHistory.creatureAttacked(gameData.turnHistory(), enchanted.getId());
    }

    /**
     * Whether the permanent the source is attached to matches {@code filter}. An ability about that permanent ("whenever
     * equipped creature attacks … if that creature is legendary") reads the one it triggered on, as it is or, once it has
     * left the battlefield, as it last existed (CR 608.2h), whatever the source is attached to by then.
     */
    private boolean enchantedPermanentMatches(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        StackEntry entry = ctx.resolvingEntry();
        Permanent thatPermanent = entry == null ? null : entry.getAttachedPermanentSnapshot();
        if (thatPermanent != null && thatPermanent.getId().equals(entry.getTriggeringPermanentId())) {
            Permanent live = gameQueryService.findPermanentById(gameData, thatPermanent.getId());
            if (live != null) {
                return conditions.matchesPermanent(gameData, live, filter, ctx);
            }
            Permanent lastKnown = new Permanent(thatPermanent);
            if (entry.getTriggeringPermanentLastKnownCard() != null) {
                lastKnown.setCard(entry.getTriggeringPermanentLastKnownCard());
            }
            return conditions.matchesPermanent(gameData, lastKnown, filter, ctx);
        }
        Permanent aura = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (ctx.triggeringPermanentId() != null && ctx.sourcePermanent() != null) {
            aura = ctx.sourcePermanent();
        }
        if (aura == null) {
            aura = ctx.sourcePermanent();
        }
        if (aura == null || !aura.isAttached()) return false;
        // The creature the source was attached to as the ability triggered, not the trigger event's permanent: a
        // death trigger's triggering permanent is the creature that died (Blade of the Bloodchief's "if equipped
        // creature is a Vampire").
        Permanent enchanted = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) return false;
        return conditions.matchesPermanent(gameData, enchanted, filter, ctx);
    }

    /**
     * True if the source permanent dealt damage to an opponent of its current controller this
     * turn (Whirling Dervish). Reads the per-source damage-to-players tracking and treats any
     * damaged player other than the source's current controller as an opponent.
     */
    private boolean sourceDealtDamageToOpponentThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null || ctx.controllerId() == null) return false;
        return gameData.orderedPlayerIds.stream().anyMatch(playerId -> !playerId.equals(ctx.controllerId())
                && DamageHistory.any(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId())
                        .and(DamageHistory.toPlayer(playerId))));
    }

    private int activationCountThisTurn(GameData gameData, ConditionContext ctx, int abilityIndex) {
        if (ctx.sourcePermanentId() == null) return 0;
        var perAbilityCounts = gameData.turnRecords.activatedAbilityUses.get(ctx.sourcePermanentId());
        if (perAbilityCounts == null) return 0;
        return perAbilityCounts.getOrDefault(abilityIndex, 0);
    }

    /**
     * "if this permanent entered the battlefield this turn" — the source's card is looked up in the
     * entered-this-turn record. The source may already have left the battlefield when the condition
     * is re-checked at resolution, so the card, not a live permanent, is what is matched.
     */
    private boolean sourceEnteredThisTurn(GameData gameData, ConditionContext ctx) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        if (source != null) return EntryHistory.permanentEntered(gameData.turnHistory(), source);
        return ctx.sourceCard() != null && EntryHistory.entered(gameData.turnHistory(), ctx.sourceCard().getId());
    }

    private boolean sourceEnteredBattlefieldThisTurn(GameData gameData, ConditionContext ctx, Permanent source) {
        if (gameQueryService.findPermanentById(gameData, source.getId()) == null) {
            // The source left the battlefield: its last known information says when that object entered,
            // not when a later object of the same card did.
            return source.getEnteredBattlefieldTurnNumber() == gameData.turnNumber;
        }
        return ctx.controllerId() == null
                ? EntryHistory.permanentEntered(gameData.turnHistory(), source)
                : EntryHistory.permanentEnteredUnder(gameData.turnHistory(), source, ctx.controllerId());
    }

    private boolean sourceHasSubtype(GameData gameData, ConditionContext ctx, CardSubtype subtype) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        if (source != null) {
            return gameQueryService.hasEffectiveSubtype(gameData, source, subtype);
        }
        return ctx.sourceCard() != null && ctx.sourceCard().getSubtypes().contains(subtype);
    }

    private boolean sourceWasCrewedBySubtypeThisTurn(GameData gameData, ConditionContext ctx,
                                                     CardSubtype subtype) {
        UUID sourceId = ctx.sourcePermanentId() != null
                ? ctx.sourcePermanentId()
                : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId();
        return CrewHistory.crewedBySubtype(gameData.turnHistory(), sourceId, subtype);
    }

    /**
     * Soulbond self-ETB intervening-if: source is unpaired and controller controls another unpaired creature.
     */
    private boolean canSoulbond(GameData gameData, ConditionContext ctx) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        if (source == null || source.getPairedWithId() != null) {
            return false;
        }
        if (!conditions.isCreatureForCondition(gameData, source)) {
            return false;
        }
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return false;
        }
        for (Permanent p : battlefield) {
            if (p.getId().equals(source.getId())) {
                continue;
            }
            if (p.getPairedWithId() == null && conditions.isCreatureForCondition(gameData, p)) {
                return true;
            }
        }
        return false;
    }

    private int countBlockersOfSource(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null) return 0;
        final int[] blockerCount = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isBlocking() && permanent.getBlockingTargetIds().contains(ctx.sourcePermanentId())) {
                blockerCount[0]++;
            }
        });
        return blockerCount[0];
    }

    private boolean sourceBlocksWithAtLeastAndOnlyMatchingBlockers(
            GameData gameData, ConditionContext ctx,
            SourceBlocksWithAtLeastAndOnlyMatchingBlockers condition) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        UUID attackerId = ctx.triggeringPermanentId();
        if (source == null || attackerId == null || !source.isBlocking()
                || !source.getBlockingTargetIds().contains(attackerId)) {
            return false;
        }

        final int[] blockerCount = {0};
        final boolean[] allBlockersMatch = {true};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (!permanent.isBlocking() || !permanent.getBlockingTargetIds().contains(attackerId)) {
                return;
            }
            blockerCount[0]++;
            if (!conditions.matchesPermanent(gameData, permanent, condition.blockerPredicate(), ctx)) {
                allBlockersMatch[0] = false;
            }
        });
        return blockerCount[0] >= condition.minimumBlockers() && allBlockersMatch[0];
    }

    private boolean imprintedCardMatches(GameData gameData, ConditionContext ctx, ImprintedCardMatches condition) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        Card sourceCard = source != null ? source.getCard() : ctx.sourceCard();
        if (sourceCard == null) return false;
        Card imprintedCard = ctx.triggeringCard() != null
                ? ctx.triggeringCard() : gameData.getImprintedCard(sourceCard);
        boolean discardedCard = "discarded card".equals(condition.subject());
        // An ability that resolves with a snapshot of the card its cost exiled uses that card's last
        // known information if it has since left exile (CR 608.2h); a static check needs it still exiled.
        boolean lastKnownCostCard = !ctx.staticEvaluation() && ctx.triggeringCard() != null;
        return imprintedCard != null
                && (discardedCard || lastKnownCostCard || gameData.findExiledCard(imprintedCard.getId()) != null)
                && predicateEvaluationService.matchesCardPredicate(
                imprintedCard, condition.filter(), sourceCard.getId(), gameData, ctx.controllerId());
    }

    private int countExiledCardTypesWithSource(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null) {
            return 0;
        }
        return gameQueryService.cardTypesAmong(gameData.exiledCards.stream()
                .filter(entry -> entry.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()))
                .map(entry -> entry.card())
                .toList(), gameData, null).size();
    }

    private boolean imprintedCardNameMatches(GameData gameData, ConditionContext ctx) {
        // The entering permanent: the context's triggering card, else its triggering permanent's (as the trigger
        // pipeline judges an enter trigger's options).
        Permanent triggering = ctx.triggeringPermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
        List<String> enteringNames = triggering != null ? gameQueryService.namesOf(gameData, triggering)
                : CardNames.of(ctx.triggeringCard());
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        if (source == null) return false;
        Card imprintedCard = gameData.getImprintedCard(source.getCard());
        // The imprint refers to "the exiled card": once it has left exile there is none to match.
        return imprintedCard != null && gameData.findExiledCard(imprintedCard.getId()) != null
                && CardNames.share(CardNames.of(imprintedCard), enteringNames);
    }
}
