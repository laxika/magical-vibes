package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.AllBendingTypesCompletedThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnotherCreatureDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnotherPermanentEnteredLastTurn;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerDealtCombatDamageAtLeastThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerDealtCombatDamageBySubtypeThisTurn;
import com.github.laxika.magicalvibes.model.condition.ArtifactOrCreaturePutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.AtLeastPlayersLostGame;
import com.github.laxika.magicalvibes.model.condition.AttackedWithCommanderThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardPutIntoExileThisTurn;
import com.github.laxika.magicalvibes.model.condition.CommittedCrimeThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCastSpellFromGraveyardOrActivatedGraveyardAbilityThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerControlledPermanentExploredThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerControlledSourcesDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCreatureSpellCounteredByOpponentThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCycledAtLeastCardsThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCycledCardNamedAtLeastThisGame;
import com.github.laxika.magicalvibes.model.condition.ControllerDealtDamageByAtLeastCreaturesThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDidntPlayCardFromExileThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDrewAtLeastCardsLastTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerHadNoCardsInHandAtTurnStart;
import com.github.laxika.magicalvibes.model.condition.ControllerHasNotCastSpellThisGame;
import com.github.laxika.magicalvibes.model.condition.ControllerLostGameThisMatch;
import com.github.laxika.magicalvibes.model.condition.ControllerLostLifeLastTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerPlayedOrCastFromOutsideHandThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerScriedThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSurveiledThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerWasAttackedByPlayerLastTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerWasMonarchAtTurnStart;
import com.github.laxika.magicalvibes.model.condition.ControllerWasNotDealtCombatDamageSinceLastTurn;
import com.github.laxika.magicalvibes.model.condition.DealtDamageByRedSpellThisTurn;
import com.github.laxika.magicalvibes.model.condition.DidntActivateLoyaltyAbilityThisTurn;
import com.github.laxika.magicalvibes.model.condition.EnchantmentPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.FaceDownCreatureEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.FaceDownPermanentEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.Freerunning;
import com.github.laxika.magicalvibes.model.condition.HistoryCondition;
import com.github.laxika.magicalvibes.model.condition.LandPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.ModifiedCreatureDiedUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.Morbid;
import com.github.laxika.magicalvibes.model.condition.NoSpellsCastLastTurn;
import com.github.laxika.magicalvibes.model.condition.NoncreaturePermanentDestroyedByOpponentThisTurn;
import com.github.laxika.magicalvibes.model.condition.OilCounterEventThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtCombatDamageByLegendaryCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtNoncombatDamageLastTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentLostLifeLastTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentPermanentDealtExcessDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentSearchedLibraryThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentLeftBattlefieldUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentPutIntoYourHandFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentTurnedFaceUpThisTurn;
import com.github.laxika.magicalvibes.model.condition.PlaneswalkedToPlaneThisTurn;
import com.github.laxika.magicalvibes.model.condition.PlusOnePlusOneCounterPutOnControlledPermanentThisTurn;
import com.github.laxika.magicalvibes.model.condition.PlusOnePlusOneCounterPutOnCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.PreviousActivePlayerCastTwoOrMoreSpellsLastTurn;
import com.github.laxika.magicalvibes.model.condition.PutCounterOnCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.Raid;
import com.github.laxika.magicalvibes.model.condition.RedSourcesControlledDealtNoncombatDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.TwoOrMoreSpellsCastLastTurn;
import com.github.laxika.magicalvibes.model.condition.VoidCondition;
import com.github.laxika.magicalvibes.model.condition.WayBehind;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.model.rules.StackHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;

/** Judges each {@link HistoryCondition}, a condition about what happened before. */
@RequiredArgsConstructor
final class HistoryConditionEvaluator {

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    boolean isMet(GameData gameData, HistoryCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case AnotherPermanentEnteredLastTurn c ->
                    anotherPermanentEnteredLastTurn(gameData, ctx, c);
            case PlaneswalkedToPlaneThisTurn c ->
                    gameData.planechase != null
                            && gameData.turnNumber == gameData.planechase.planeswalkedToTurn
                            && gameData.planechase.planeswalkedToNamesThisTurn.contains(c.planeName());
            case AnotherCreatureDiedThisTurn ignored ->
                    DepartureHistory.creatureDeaths(gameData.turnHistory())
                            .anyMatch(death -> !death.permanent().getId().equals(ctx.targetId()));
            case Morbid ignored ->
                    gameQueryService.isMorbidMet(gameData);
            case ArtifactOrCreaturePutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    DepartureHistory.deaths(gameData.turnHistory()).map(DepartureHistory::lastKnownCard)
                            .anyMatch(card -> card.hasType(CardType.ARTIFACT) || card.hasType(CardType.CREATURE));
            case EnchantmentPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    ctx.controllerId() != null
                            && DepartureHistory.deaths(gameData.turnHistory())
                            .filter(death -> ctx.controllerId().equals(death.ownerId()))
                            .anyMatch(death -> DepartureHistory.lastKnownCard(death).hasType(CardType.ENCHANTMENT));
            case LandPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    DepartureHistory.deathsUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(death -> DepartureHistory.lastKnownCard(death).hasType(CardType.LAND));
            case ModifiedCreatureDiedUnderYourControlThisTurn ignored ->
                    DepartureHistory.creatureDeathsUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(DepartureHistory::wasModified);
            case AllBendingTypesCompletedThisTurn ignored ->
                    KeywordActionHistory.bentEveryWay(gameData.turnHistory(), ctx.controllerId());
            case Freerunning ignored ->
                    isFreerunningMet(gameData, ctx.controllerId());
            case Raid ignored ->
                    AttackHistory.attacked(gameData.turnHistory(), ctx.controllerId());
            case ControllerControlledPermanentExploredThisTurn ignored ->
                    KeywordActionHistory.controlledPermanentThatExplored(gameData.turnHistory(), ctx.controllerId());
            case AttackedWithCommanderThisTurn ignored ->
                    AttackHistory.attackedWith(gameData.turnHistory(), ctx.controllerId(),
                            declared -> !gameData.commanderCardsOf(declared).isEmpty());
            case FaceDownCreatureEnteredThisTurn ignored ->
                    EntryHistory.faceDownCreatureEnteredUnder(gameData.turnHistory(), ctx.controllerId());
            case FaceDownPermanentEnteredThisTurn ignored ->
                    EntryHistory.faceDownEnteredUnder(gameData.turnHistory(), ctx.controllerId());
            case PermanentTurnedFaceUpThisTurn ignored ->
                    PermanentStatusHistory.permanentTurnedFaceUpUnder(gameData.turnHistory(), ctx.controllerId());
            case CommittedCrimeThisTurn ignored ->
                    ctx.controllerId() != null && gameData.hasCommittedCrimeThisTurn(ctx.controllerId());
            case AtLeastPlayersLostGame c ->
                    gameData.playersWhoLostGameThisMatch.stream()
                            .filter(gameData.playerIds::contains)
                            .count() >= c.minimum();
            case ControllerLostGameThisMatch ignored ->
                    ctx.controllerId() != null
                            && gameData.playersWhoLostGameThisMatch.contains(ctx.controllerId());
            case WayBehind ignored -> wayBehind(gameData, ctx.controllerId());
            case CardPutIntoExileThisTurn ignored ->
                    ZoneMoveHistory.anyArrival(gameData.turnHistory(), null, Zone.EXILE, move -> true);
            case ControllerHadNoCardsInHandAtTurnStart ignored ->
                    ctx.controllerId() != null
                            && gameData.turnRecords.handSizeAtTurnStart.getOrDefault(ctx.controllerId(), -1) == 0;
            case NoSpellsCastLastTurn ignored ->
                    noSpellsCastLastTurn(gameData);
            case TwoOrMoreSpellsCastLastTurn ignored ->
                    CastHistory.anyPlayerCastAtLeast(gameData.pastTurns.lastTurn(), 2);
            case PreviousActivePlayerCastTwoOrMoreSpellsLastTurn ignored ->
                    CastHistory.countCastBy(gameData.pastTurns.lastTurn(), gameData.previousTurnActivePlayerId) >= 2;
            case OpponentSearchedLibraryThisTurn ignored ->
                    ctx.controllerId() != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(playerId -> !playerId.equals(ctx.controllerId()))
                            .anyMatch(playerId -> LibraryHistory.searched(gameData.turnHistory(), playerId));
            case PermanentPutIntoYourHandFromBattlefieldThisTurn ignored ->
                    ctx.controllerId() != null
                            && DepartureHistory.departures(gameData.turnHistory())
                            .anyMatch(departure -> departure.to() == Zone.HAND
                                    && ctx.controllerId().equals(departure.ownerId()));
            case PermanentLeftBattlefieldUnderYourControlThisTurn ignored ->
                    DepartureHistory.departuresUnder(gameData.turnHistory(), ctx.controllerId())
                            .findAny().isPresent();
            case VoidCondition ignored ->
                    DepartureHistory.nonlandPermanentLeft(gameData.turnHistory()) || gameData.spellWarpedThisTurn();
            case DidntActivateLoyaltyAbilityThisTurn ignored ->
                    ctx.controllerId() != null
                            && !ActivationHistory.activatedBy(gameData.turnHistory(), ctx.controllerId(),
                            ActivationHistory.ability(ActivationHistory::isLoyaltyAbility));
            case DealtDamageByRedSpellThisTurn ignored ->
                    DamageHistory.lastRedSpellControllerThatDealtDamageTo(gameData.turnHistory(),
                            ctx.controllerId()) != null;
            case OpponentPermanentDealtExcessDamageThisTurn ignored ->
                    ctx.controllerId() != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.excess()
                            .and(damage -> damage.recipient().creature() || damage.recipient().planeswalker())
                            .and(damage -> damage.recipient().controllerId() != null
                                    && !ctx.controllerId().equals(damage.recipient().controllerId())));
            case OpponentDealtCombatDamageByLegendaryCreatureThisTurn ignored ->
                    opponentWasDealtCombatDamageByLegendaryCreatureThisTurn(gameData, ctx.controllerId());
            case ControllerControlledSourcesDealtDamageThisTurn c ->
                    ctx.controllerId() != null
                            && DamageHistory.sources(gameData.turnHistory(),
                                    DamageHistory.byController(ctx.controllerId())).size()
                                    >= Math.max(1, c.minimumSources());
            case RedSourcesControlledDealtNoncombatDamageThisTurn c ->
                    ctx.controllerId() != null
                            && DamageHistory.sum(gameData.turnHistory(), DamageHistory.noncombat()
                                    .and(DamageHistory.byController(ctx.controllerId()))
                                    .and(DamageHistory.byColor(CardColor.RED))) >= c.minimumAmount();
            case ControllerWasAttackedByPlayerLastTurn ignored ->
                    ctx.controllerId() != null && gameData.orderedPlayerIds.stream()
                            .anyMatch(playerId -> ConditionEvaluationService.attackedDuringLastTurn(
                                    gameData, playerId, ctx.controllerId()));
            case ControllerWasNotDealtCombatDamageSinceLastTurn ignored ->
                    ctx.controllerId() != null
                            && Stream.concat(Stream.of(gameData.turnHistory()),
                                            gameData.pastTurns.sinceLastTurnOfBegan(ctx.controllerId()).stream())
                                    .noneMatch(turn -> DamageHistory.any(turn, DamageHistory.combat()
                                            .and(DamageHistory.toPlayer(ctx.controllerId()))));
            case ControllerDealtDamageByAtLeastCreaturesThisTurn c ->
                    countCreatureDamageSourcesToPlayer(gameData, ctx.controllerId())
                            >= Math.max(1, c.minimumCreatures());
            case ControllerDrewAtLeastCardsLastTurn c ->
                    ctx.controllerId() != null
                            && LibraryHistory.cardsDrawn(gameData.pastTurns.lastTurn(), ctx.controllerId()) >= c.minimum();
            case ControllerSurveiledThisTurn ignored ->
                    ctx.controllerId() != null
                            && LibraryHistory.surveilled(gameData.turnHistory(), ctx.controllerId());
            case ControllerScriedThisTurn ignored ->
                    ctx.controllerId() != null
                            && LibraryHistory.scried(gameData.turnHistory(), ctx.controllerId());
            case AnyPlayerDealtCombatDamageAtLeastThisTurn c ->
                    didAnyPlayerReceiveCombatDamageAtLeast(gameData, c.minimumAmount());
            case AnyPlayerDealtCombatDamageBySubtypeThisTurn c ->
                    didAnyPlayerReceiveCombatDamageBySubtype(gameData, c.subtype());
            case OpponentDealtNoncombatDamageLastTurn ignored ->
                    ctx.controllerId() != null && DamageHistory.any(gameData.pastTurns.lastTurn(),
                            DamageHistory.noncombat().and(DamageHistory.toPlayerOtherThan(ctx.controllerId())));
            case OpponentLostLifeLastTurn ignored ->
                    didAnyOpponentLoseLifeLastTurn(gameData, ctx.controllerId());
            case ControllerLostLifeLastTurn ignored ->
                    ctx.controllerId() != null
                            && LifeHistory.lifeLost(gameData.pastTurns.lastTurn(), ctx.controllerId()) > 0;
            // Exact equality: "if this is the Nth time this ability has resolved this turn"
            // fires on the exact n-th resolution and never on a later one.
            case PutCounterOnCreatureThisTurn ignored ->
                    CounterHistory.putCountersOnCreature(gameData.turnHistory(), ctx.controllerId());
            case PlusOnePlusOneCounterPutOnCreatureThisTurn ignored ->
                    CounterHistory.putPlusOneCountersOnCreature(gameData.turnHistory(), ctx.controllerId());
            case PlusOnePlusOneCounterPutOnControlledPermanentThisTurn ignored ->
                    CounterHistory.plusOneCountersPutOnPermanentOf(gameData.turnHistory(), ctx.controllerId());
            case OilCounterEventThisTurn ignored ->
                    CounterHistory.oilCountersRemovedFromPermanentOf(gameData.turnHistory(), ctx.controllerId())
                            || DepartureHistory.deaths(gameData.turnHistory())
                            .anyMatch(death -> death.permanent().getCounterCount(CounterType.OIL) > 0);
            case ControllerCastSpellFromGraveyardOrActivatedGraveyardAbilityThisTurn ignored ->
                    ctx.controllerId() != null
                            && (gameData.getSpellsCastThisTurnCount(ctx.controllerId(), Zone.GRAVEYARD) > 0
                            || ActivationHistory.activatedBy(gameData.turnHistory(), ctx.controllerId(),
                            ActivationHistory.ofGraveyardCard()));
            case ControllerCycledCardNamedAtLeastThisGame c ->
                    ctx.controllerId() != null
                            && gameData.getCardsCycledThisGameByNameCount(ctx.controllerId(), c.cardName()) >= c.minimum();
            case ControllerCycledAtLeastCardsThisTurn c ->
                    ctx.controllerId() != null
                            && LibraryHistory.countCycled(gameData.turnHistory(), ctx.controllerId()) >= c.minimum();
            case ControllerHasNotCastSpellThisGame ignored ->
                    ctx.controllerId() != null && gameData.getSpellsCastThisGameCount(ctx.controllerId()) == 0;
            case ControllerCreatureSpellCounteredByOpponentThisTurn ignored ->
                    StackHistory.creatureSpellCounteredByOpponent(gameData.turnHistory(), ctx.controllerId());
            case ControllerDidntPlayCardFromExileThisTurn ignored ->
                    ctx.controllerId() != null
                            && !CastHistory.playedCardFromExile(gameData.turnHistory(), ctx.controllerId());
            case NoncreaturePermanentDestroyedByOpponentThisTurn ignored ->
                    DepartureHistory.departuresUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(departure -> departure.cause() == ZoneChangeCause.DESTROY
                                    && !DepartureHistory.wasCreature(departure)
                                    && departure.causeControllerId() != null
                                    && !departure.causeControllerId().equals(ctx.controllerId()));
            case ControllerWasMonarchAtTurnStart ignored ->
                    gameData.wasMonarchAtTurnStart(ctx.controllerId());
            case ControllerPlayedOrCastFromOutsideHandThisTurn ignored ->
                    CastHistory.playedOrCastFromOutsideHand(gameData.turnHistory(), ctx.controllerId());
        };
    }

    private boolean wayBehind(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        if (gameData.turnRecords.playersWhoWereWayBehind.contains(controllerId)) return true;

        int yourLife = gameData.getLife(controllerId);
        int yourHandSize = countCardsInHand(gameData, controllerId);
        int yourCreatureCount = countCreaturesControlled(gameData, controllerId);
        for (UUID opponentId : gameData.orderedPlayerIds) {
            if (opponentId.equals(controllerId)) continue;
            if (gameData.getLife(opponentId) - yourLife >= 10
                    || countCardsInHand(gameData, opponentId) - yourHandSize >= 3
                    || countCreaturesControlled(gameData, opponentId) - yourCreatureCount >= 3) {
                return true;
            }
        }
        return false;
    }

    private int countCreaturesControlled(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return 0;
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (conditions.isCreatureForCondition(gameData, permanent)) {
                count += CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService);
            }
        }
        return count;
    }

    private boolean noSpellsCastLastTurn(GameData gameData) {
        return CastHistory.countCast(gameData.pastTurns.lastTurn()) == 0;
    }

    private boolean opponentWasDealtCombatDamageByLegendaryCreatureThisTurn(GameData gameData,
                                                                              UUID controllerId) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            boolean legendarySourceDealtDamage = DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                    .and(DamageHistory.toPlayer(playerId)).and(DamageHistory.byCreature())
                    .and(damage -> gameData.supertypesOf(damage.source().card()).contains(CardSupertype.LEGENDARY)));
            if (legendarySourceDealtDamage) return true;
        }
        return false;
    }

    private long countCreatureDamageSourcesToPlayer(GameData gameData, UUID playerId) {
        if (playerId == null) return 0;
        return DamageHistory.sources(gameData.turnHistory(), DamageHistory.toPlayer(playerId)
                .and(DamageHistory.byPermanent()).and(DamageHistory.byCreature())).size();
    }

    private boolean didAnyPlayerReceiveCombatDamageAtLeast(GameData gameData, int minimumAmount) {
        int threshold = Math.max(1, minimumAmount);
        return gameData.orderedPlayerIds.stream()
                .anyMatch(playerId -> DamageHistory.sum(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.toPlayer(playerId))) >= threshold);
    }

    private boolean didAnyPlayerReceiveCombatDamageBySubtype(GameData gameData, CardSubtype subtype) {
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.combat().and(DamageHistory.toAnyPlayer())
                .and(DamageHistory.bySubtype(subtype)));
    }

    private boolean anotherPermanentEnteredLastTurn(
            GameData gameData, ConditionContext ctx, AnotherPermanentEnteredLastTurn condition) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        UUID sourceCardId = ctx.sourceCard().getId();
        return EntryHistory.cardsEnteredUnder(gameData.pastTurns.lastTurn(), ctx.controllerId())
                .stream()
                .filter(card -> !card.getId().equals(sourceCardId))
                .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                        card, condition.predicate(), null, gameData));
    }

    private boolean didAnyOpponentLoseLifeLastTurn(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            if (LifeHistory.lifeLost(gameData.pastTurns.lastTurn(), playerId) > 0) {
                return true;
            }
        }
        return false;
    }

    private int countCardsInHand(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        return LayerSystemService.handOf(gameData, controllerId).size();
    }

    private boolean isFreerunningMet(GameData gameData, UUID controllerId) {
        if (controllerId == null) {
            return false;
        }
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.combat().and(DamageHistory.toAnyPlayer())
                .and(DamageHistory.byController(controllerId))
                .and(DamageHistory.bySubtype(CardSubtype.ASSASSIN)
                        .or(damage -> damage.source().commander())));
    }
}
