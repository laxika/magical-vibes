package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.SagaChapterService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent.Kind;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.trigger.CounterTrigger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

/**
 * Shared permanent-counter helpers used by every migrated counter effect handler and by
 * the proliferate and counter-placement choice continuations.
 *
 * <p>Extracted verbatim from the original {@code PermanentCounterResolutionService} monolith;
 * behavior (counter placement, +1/+1 vs -1/-1 annihilation, saga lore chapters) is identical.
 */
@Slf4j
@Component
public class PermanentCounterSupport {

    private final GameQueryService gameQueryService;
    /** Vanishing's "when the last time counter is removed from this permanent, sacrifice it" (CR 702.63a). */
    private static final TriggeredAbility VANISHING_SACRIFICE = new TriggeredAbility(
            new CounterTrigger(CounterTrigger.CounterEvent.COUNTERS_REMOVED,
                    com.github.laxika.magicalvibes.model.trigger.ObjectRelation.THIS),
            new com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect());

    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private SagaChapterService sagaChapterService;
    private TriggeredAbilityStackService triggeredAbilityStackService;
    private SimultaneousCounterSupport simultaneousCounterSupport;

    @Autowired
    void setSimultaneousCounterSupport(@Lazy SimultaneousCounterSupport simultaneousCounterSupport) {
        this.simultaneousCounterSupport = simultaneousCounterSupport;
    }

    @Autowired
    void setSagaChapterService(@Lazy SagaChapterService sagaChapterService) {
        this.sagaChapterService = sagaChapterService;
    }

    @Autowired
    void setTriggeredAbilityStackService(@Lazy TriggeredAbilityStackService triggeredAbilityStackService) {
        this.triggeredAbilityStackService = triggeredAbilityStackService;
    }

    private final ConditionEvaluationService conditionEvaluationService;

    @Autowired
    public PermanentCounterSupport(GameQueryService gameQueryService,
                                   PredicateEvaluationService predicateEvaluationService,
                                   GameLogService gameLogService,
                                   PlayerInputService playerInputService,
                                   ConditionEvaluationService conditionEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.conditionEvaluationService = conditionEvaluationService;
    }

    public PermanentCounterSupport(GameQueryService gameQueryService,
                                   PredicateEvaluationService predicateEvaluationService,
                                   GameLogService gameLogService,
                                   PlayerInputService playerInputService) {
        this(gameQueryService, predicateEvaluationService, gameLogService, playerInputService,
                new ConditionEvaluationService(gameQueryService, predicateEvaluationService));
    }

    public void applyPlusOnePlusOneCounters(GameData gameData, StackEntry entry, Permanent target, int counters) {
        if (counters <= 0 || gameQueryService.cantHavePlusOnePlusOneCounters(gameData, target)) {
            return;
        }
        applyPlusOnePlusOneCounters(gameData, entry, target, counters, placingPlayerId(gameData, entry, target));
    }

    /** As above, for an effect whose controller (the player putting the counters, CR 122.1) is already known. */
    public void applyPlusOnePlusOneCounters(GameData gameData, StackEntry entry, Permanent target, int counters,
                                            UUID placingPlayerId) {
        if (counters <= 0 || gameQueryService.cantHavePlusOnePlusOneCounters(gameData, target)) {
            return;
        }
        counters = gameQueryService.replaceCounters(gameData, target, CounterType.PLUS_ONE_PLUS_ONE,
                counters, placingPlayerId);
        if (counters <= 0) {
            return;
        }
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) + counters);
        announceCountersPut(gameData, target, Map.of(CounterType.PLUS_ONE_PLUS_ONE, counters), placingPlayerId);

        String counterText = counters == 1 ? "a +1/+1 counter" : counters + " +1/+1 counters";
        gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " gets " + counterText + "."));
        log.info("Game {} - {} gets {} +1/+1 counter(s)", gameData.id, target.getCard().getName(), counters);
    }

    public void placeCountersOnPermanents(GameData gameData, StackEntry entry, List<UUID> permanentIds, CounterType counterType) {
        List<Card> affectedCards = new ArrayList<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null && !gameQueryService.cantHaveCounters(gameData, perm)) {
                UUID placingPlayerId = placingPlayerId(gameData, entry, perm);
                int placed = gameQueryService.replaceCounters(gameData, perm, counterType, 1,
                        placingPlayerId);
                if (placed <= 0) {
                    continue;
                }
                switch (counterType) {
                    case AIM -> perm.setCounterCount(CounterType.AIM, perm.getCounterCount(CounterType.AIM) + placed);
                    case CHARGE -> perm.setCounterCount(CounterType.CHARGE, perm.getCounterCount(CounterType.CHARGE) + placed);
                    case EGG -> perm.setCounterCount(CounterType.EGG, perm.getCounterCount(CounterType.EGG) + placed);
                    case HOUR -> perm.setCounterCount(CounterType.HOUR, perm.getCounterCount(CounterType.HOUR) + placed);
                    case HONE -> perm.setCounterCount(CounterType.HONE, perm.getCounterCount(CounterType.HONE) + placed);
                    case LEVEL -> perm.setCounterCount(CounterType.LEVEL, perm.getCounterCount(CounterType.LEVEL) + placed);
                    case RITUAL -> perm.setCounterCount(CounterType.RITUAL, perm.getCounterCount(CounterType.RITUAL) + placed);
                    case EVERYTHING -> perm.setCounterCount(CounterType.EVERYTHING,
                            perm.getCounterCount(CounterType.EVERYTHING) + placed);
                    case HASTE, DEATHTOUCH, DECAYED, FLYING, FIRST_STRIKE, DOUBLE_STRIKE, HEXPROOF,
                         INDESTRUCTIBLE, LIFELINK, REACH, TRAMPLE, MENACE, VIGILANCE, PRIMEVAL -> {
                        perm.setCounterCount(counterType, perm.getCounterCount(counterType) + placed);
                        perm.setCounterTimestamp(counterType, gameData.nextTimestamp());
                    }
                    default -> throw new IllegalArgumentException("Unsupported counter type for placement: " + counterType);
                }
                announceCountersPut(gameData, perm, Map.of(counterType, placed), placingPlayerId);
                affectedCards.add(perm.getCard());
            }
        }

        if (!affectedCards.isEmpty()) {
            String counterName = counterType.name().toLowerCase();
            GameLog.Builder builder = GameLog.builder()
                    .card(entry.getCard())
                    .text(" puts an " + counterName + " counter on ");
            for (int i = 0; i < affectedCards.size(); i++) {
                if (i > 0) {
                    builder.text(", ");
                }
                builder.card(affectedCards.get(i));
            }
            builder.text(".");
            gameLogService.append(gameData, builder.build());
            log.info("Game {} - {} places {} counters on {} permanents", gameData.id,
                    entry.getCard().getName(), counterName, affectedCards.size());
        }
    }

    public void resolveCounterOnOwnPermanent(GameData gameData, StackEntry entry,
                                            CounterType counterType, int count, PermanentPredicate predicate) {
        UUID controllerId = entry.getControllerId();
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return;

        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entry.getCard().getId())
                .withSourcePermanentId(entry.getSourcePermanentId())
                .withSourceControllerId(controllerId)
                .withTriggeringPermanentId(entry.getTriggeringPermanentId());

        List<UUID> eligibleIds = new ArrayList<>();
        for (Permanent p : battlefield) {
            if (predicateEvaluationService.matchesPermanentPredicate(p, predicate, filterContext)
                    && !gameQueryService.cantBeChosen(gameData, p)) {
                eligibleIds.add(p.getId());
            }
        }

        if (eligibleIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), ": no eligible permanent to put counters on."));
            log.info("Game {} - {} no eligible permanent for counter placement", gameData.id, entry.getCard().getName());
            return;
        }

        if (eligibleIds.size() == 1) {
            Permanent target = gameQueryService.findPermanentById(gameData, eligibleIds.getFirst());
            if (target != null && !gameQueryService.cantHaveCounters(gameData, target)) {
                placeCounterOnPermanent(gameData, entry, target, counterType, count);
            }
        } else {
            // Multiple eligible — controller must choose one
            String counterName = counterTypeName(counterType);
            playerInputService.beginMultiPermanentChoice(gameData, controllerId, eligibleIds,
                    1, new MultiPermanentChoiceContext.OwnPermanentCounterPlacement(counterType, count, true),
                    "Choose a permanent to put " + count + " " + counterName + " counter(s) on.");
        }
    }

    public int placeCounterOnPermanent(GameData gameData, StackEntry entry, Permanent target,
                                       CounterType counterType, int count) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, CounterCause.EFFECT, null);
    }

    public int placeCounterOnPermanent(GameData gameData, StackEntry entry, Permanent target,
                                       CounterType counterType, int count, CounterCause cause) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, cause, null);
    }

    public int placeCounterOnPermanentForPlayer(GameData gameData, StackEntry entry, Permanent target,
                                                CounterType counterType, int count, UUID placingPlayerId) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, CounterCause.EFFECT,
                placingPlayerId);
    }

    private int placeCounterOnPermanent(GameData gameData, StackEntry entry, Permanent target,
                                        CounterType counterType, int count, CounterCause cause,
                                        UUID placingPlayerIdOverride) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, cause,
                placingPlayerIdOverride, false);
    }

    /** Applies the chosen replacement result without applying those replacements a second time. */
    public int placeCounterOnPermanentAfterReplacements(GameData gameData, StackEntry entry, Permanent target,
                                                        CounterType counterType, int count) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, CounterCause.EFFECT, null, true);
    }

    /** {@link #placeCounterOnPermanentAfterReplacements} for counters {@code placingPlayerId} puts. */
    public int placeCounterOnPermanentAfterReplacements(GameData gameData, StackEntry entry, Permanent target,
                                                        CounterType counterType, int count, UUID placingPlayerId) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, CounterCause.EFFECT,
                placingPlayerId, true);
    }

    private int placeCounterOnPermanent(GameData gameData, StackEntry entry, Permanent target,
                                        CounterType counterType, int count, CounterCause cause,
                                        UUID placingPlayerIdOverride, boolean replacementsApplied) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, cause,
                placingPlayerIdOverride, replacementsApplied, false);
    }

    /**
     * One placement of a batch: counters {@code placingPlayerId} puts on several permanents at once, one event
     * (CR 603.2c). It does everything {@link #placeCounterOnPermanentForPlayer} does but raise the "one or more"
     * events about the whole batch ("+1/+1 counters on one or more other Heroes", "loyalty counters on planeswalkers
     * you control"), which the caller raises once for the batch ({@link #firePlacementBatchEvents}). Returns how many
     * counters were put.
     */
    public int placeCounterInBatch(GameData gameData, StackEntry entry, Permanent target, CounterType counterType,
                                   int count, UUID placingPlayerId, boolean replacementsApplied) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, CounterCause.EFFECT,
                placingPlayerId, replacementsApplied, true);
    }

    /**
     * Raises the "one or more" events of a batch of placements of {@code counterType} once (CR 603.2c): one placement of
     * +1/+1 counters on the Heroes among them for each player who put counters, and one placement of loyalty counters
     * on planeswalkers for each player who controlled one that got them, with the sum. A permanent that has left since
     * is not named.
     */
    public void firePlacementBatchEvents(GameData gameData, CounterType counterType,
                                         List<ChoiceContext.CounterPlacement> placements) {
        if (counterType == CounterType.PLUS_ONE_PLUS_ONE) {
            Map<UUID, List<Permanent>> byPlacer = new LinkedHashMap<>();
            Map<UUID, Integer> countByPlacer = new LinkedHashMap<>();
            for (ChoiceContext.CounterPlacement placement : placements) {
                if (placement.placerId() == null) {
                    continue;
                }
                Permanent permanent = gameQueryService.findPermanentById(gameData, placement.permanentId());
                if (permanent != null) {
                    byPlacer.computeIfAbsent(placement.placerId(), id -> new ArrayList<>()).add(permanent);
                    countByPlacer.merge(placement.placerId(), placement.count(), SaturatingMath::add);
                }
            }
            byPlacer.forEach((placerId, permanents) -> firePlusOnePlusOneCountersPutOnOtherControlledHeroTriggers(
                    gameData, permanents, countByPlacer.get(placerId), placerId));
        } else if (counterType == CounterType.LOYALTY) {
            Map<UUID, Integer> byController = new LinkedHashMap<>();
            for (ChoiceContext.CounterPlacement placement : placements) {
                if (placement.planeswalker() && placement.controllerId() != null) {
                    byController.merge(placement.controllerId(), placement.count(), SaturatingMath::add);
                }
            }
            byController.forEach((controllerId, count) ->
                    fireLoyaltyCountersPutOnControlledPlaneswalkersTriggers(gameData, controllerId, count));
            for (ChoiceContext.CounterPlacement placement : placements) {
                if (placement.planeswalker()) {
                    fireYouPutLoyaltyCountersTriggers(gameData,
                            gameQueryService.findPermanentById(gameData, placement.permanentId()),
                            placement.placerId(), placement.count());
                }
            }
        }
    }

    /**
     * Puts {@code placements}, whose replacements have applied, on their permanents all at once: the counters are on
     * before any event about them is raised, those a player puts on one permanent are one placement whatever their
     * kinds, and the "one or more" events about several permanents are raised once
     * ({@link #firePlacementBatchEvents}). Lore counters trigger the chapter abilities they reach (CR 715.2b). Returns
     * how many counters each permanent got; the players' among them are {@link LifeSupport#putPlannedPlayerCounters}'s.
     */
    public Map<UUID, Integer> putPlannedCounters(GameData gameData, List<ChoiceContext.PlannedCounters> placements) {
        Map<UUID, Integer> putOn = new LinkedHashMap<>();
        Map<UUID, Map<UUID, Map<CounterType, Integer>>> byPermanentAndPlacer = new LinkedHashMap<>();
        Map<CounterType, List<ChoiceContext.CounterPlacement>> batches = new EnumMap<>(CounterType.class);
        Map<UUID, Integer> lorePut = new LinkedHashMap<>();
        for (ChoiceContext.PlannedCounters placement : placements) {
            Permanent permanent = placement.onPlayer() ? null
                    : gameQueryService.findPermanentById(gameData, placement.recipientId());
            if (permanent == null || placement.count() <= 0) {
                continue;
            }
            CounterType type = placement.type();
            permanent.setCounterCount(type, SaturatingMath.add(permanent.getCounterCount(type), placement.count()));
            // CR 613.7c: each counter receives a timestamp as it's put on an object.
            permanent.setCounterTimestamp(type, gameData.nextTimestamp());
            putOn.merge(permanent.getId(), placement.count(), SaturatingMath::add);
            if (type == CounterType.LORE) {
                lorePut.merge(permanent.getId(), placement.count(), SaturatingMath::add);
            }
            byPermanentAndPlacer.computeIfAbsent(permanent.getId(), ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(placement.placerId(), ignored -> new EnumMap<>(CounterType.class))
                    .merge(type, placement.count(), SaturatingMath::add);
            batches.computeIfAbsent(type, ignored -> new ArrayList<>()).add(new ChoiceContext.CounterPlacement(
                    permanent.getId(), placement.placerId(),
                    gameQueryService.findPermanentController(gameData, permanent.getId()),
                    gameQueryService.isPlaneswalker(gameData, permanent), placement.count()));
        }
        byPermanentAndPlacer.forEach((permanentId, byPlacer) -> byPlacer.forEach((placerId, counters) ->
                emitCountersPut(gameData, gameQueryService.findPermanentById(gameData, permanentId), counters,
                        placerId, true, List.of())));
        batches.forEach((type, batch) -> firePlacementBatchEvents(gameData, type, batch));
        lorePut.forEach((permanentId, count) -> triggerSagaChaptersReached(gameData,
                gameQueryService.findPermanentById(gameData, permanentId), count));
        return putOn;
    }

    /** {@link #putPlannedCounters(GameData, List)} for the resolving {@code entry}, with a log line for each placement. */
    public Map<UUID, Integer> putPlannedCounters(GameData gameData, List<ChoiceContext.PlannedCounters> placements,
                                                 StackEntry entry) {
        Map<UUID, Integer> putOn = putPlannedCounters(gameData, placements);
        for (ChoiceContext.PlannedCounters placement : placements) {
            Permanent permanent = placement.onPlayer() ? null
                    : gameQueryService.findPermanentById(gameData, placement.recipientId());
            if (permanent != null && placement.count() > 0) {
                logCountersPut(gameData, entry, permanent, counterTypeName(placement.type()), placement.count());
            }
        }
        return putOn;
    }

    private void logCountersPut(GameData gameData, StackEntry entry, Permanent target, String counterName, int count) {
        Card card = target.getCard();
        String counterText = count == 1 ? "a " + counterName + " counter" : count + " " + counterName + " counters";
        Card sourceCard = entry != null && entry.getCard() != null ? entry.getCard() : card;
        gameLogService.append(gameData, GameLog.cardTextCard(sourceCard, " puts " + counterText + " on ", card, "."));
        log.info("Game {} - {} puts {} {} counter(s) on {}", gameData.id,
                sourceCard.getName(), count, counterName, card.getName());
    }

    /** Triggers the chapter abilities {@code saga} reached with its last {@code count} lore counters (CR 715.2b). */
    private void triggerSagaChaptersReached(GameData gameData, Permanent saga, int count) {
        if (saga == null || !saga.getCard().isSaga()) {
            return;
        }
        int finalLoreCount = saga.getCounterCount(CounterType.LORE);
        for (int loreCount = finalLoreCount - count + 1; loreCount <= finalLoreCount; loreCount++) {
            sagaChapterService.triggerSagaChapter(gameData, saga, saga.getCard(),
                    gameQueryService.findPermanentController(gameData, saga.getId()), loreCount);
        }
    }

    private int placeCounterOnPermanent(GameData gameData, StackEntry entry, Permanent target,
                                        CounterType counterType, int count, CounterCause cause,
                                        UUID placingPlayerIdOverride, boolean replacementsApplied,
                                        boolean batched) {
        return placeCounterOnPermanent(gameData, entry, target, counterType, count, cause,
                placingPlayerIdOverride, replacementsApplied, batched, true);
    }

    /**
     * Puts {@code count} counters of {@code counterType} on {@code target} as {@code placingPlayerId} pays a cost: the
     * counter replacements that apply to that player's placement apply, and every "counters were put" event is raised
     * once, as for any placement; the payment logs it itself. Returns how many counters were put.
     */
    public int putCountersAsCost(GameData gameData, Permanent target, CounterType counterType, int count,
                                 UUID placingPlayerId) {
        return placeCounterOnPermanent(gameData, null, target, counterType, count, CounterCause.COST,
                placingPlayerId, false, false, false);
    }

    /** {@link #putCountersAsCost} for {@code count} counters whose replacements were applied in a chosen order. */
    public int putReplacedCountersAsCost(GameData gameData, Permanent target, CounterType counterType, int count,
                                         UUID placingPlayerId) {
        return placeCounterOnPermanent(gameData, null, target, counterType, count, CounterCause.COST,
                placingPlayerId, true, false, false);
    }

    private int placeCounterOnPermanent(GameData gameData, StackEntry entry, Permanent target,
                                        CounterType counterType, int count, CounterCause cause,
                                        UUID placingPlayerIdOverride, boolean replacementsApplied,
                                        boolean batched, boolean logged) {
        if (gameQueryService.cantHaveCounters(gameData, target)) return 0;

        int previousLoreCount = counterType == CounterType.LORE
                ? target.getCounterCount(CounterType.LORE) : 0;
        int previousCount = target.getCounterCount(counterType);
        UUID counterPlacingPlayerId = placingPlayerIdOverride != null
                ? placingPlayerIdOverride : placingPlayerId(gameData, entry, target);
        count = replacementsApplied
                ? gameQueryService.limitCounters(gameData, target,
                gameQueryService.findPermanentController(gameData, target.getId()), counterType, count)
                : gameQueryService.replaceCounters(gameData, target, counterType, count,
                counterPlacingPlayerId, cause);

        String counterName = switch (counterType) {
            case CHARGE -> { for (int i = 0; i < count; i++) target.setCounterCount(CounterType.CHARGE, target.getCounterCount(CounterType.CHARGE) + 1); yield "charge"; }
            case LEVEL -> { target.setCounterCount(CounterType.LEVEL, target.getCounterCount(CounterType.LEVEL) + count); yield "level"; }
            case LORE -> { for (int i = 0; i < count; i++) target.setCounterCount(CounterType.LORE, target.getCounterCount(CounterType.LORE) + 1); yield "lore"; }
            case LOYALTY -> { target.setCounterCount(CounterType.LOYALTY, target.getCounterCount(CounterType.LOYALTY) + count); yield "loyalty"; }
            case LUCK -> { target.setCounterCount(CounterType.LUCK, target.getCounterCount(CounterType.LUCK) + count); yield "luck"; }
            case OIL -> { target.setCounterCount(CounterType.OIL, target.getCounterCount(CounterType.OIL) + count); yield "oil"; }
            case PLUS_ONE_PLUS_ONE -> {
                if (count <= 0 || gameQueryService.cantHavePlusOnePlusOneCounters(gameData, target)) {
                    yield null;
                }
                target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) + count);
                yield "+1/+1";
            }
            case PLUS_ONE_PLUS_ZERO -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, target.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO) + count);
                yield "+1/+0";
            }
            case PLUS_TWO_PLUS_ZERO -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.PLUS_TWO_PLUS_ZERO, target.getCounterCount(CounterType.PLUS_TWO_PLUS_ZERO) + count);
                yield "+2/+0";
            }
            case PLUS_ONE_PLUS_TWO -> {
                if (count <= 0 || gameQueryService.cantHaveCounters(gameData, target)) { yield null; }
                target.setCounterCount(CounterType.PLUS_ONE_PLUS_TWO, target.getCounterCount(CounterType.PLUS_ONE_PLUS_TWO) + count);
                yield "+1/+2";
            }
            case PLUS_TWO_PLUS_TWO -> {
                if (count <= 0 || gameQueryService.cantHaveCounters(gameData, target)) { yield null; }
                target.setCounterCount(CounterType.PLUS_TWO_PLUS_TWO, target.getCounterCount(CounterType.PLUS_TWO_PLUS_TWO) + count);
                yield "+2/+2";
            }
            case MINUS_ONE_MINUS_ONE -> {
                if (count <= 0 || gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, target)) { yield null; }
                target.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE) + count);
                yield "-1/-1";
            }
            case MINUS_ONE_MINUS_ZERO -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.MINUS_ONE_MINUS_ZERO, target.getCounterCount(CounterType.MINUS_ONE_MINUS_ZERO) + count);
                yield "-1/-0";
            }
            case MINUS_TWO_MINUS_ONE -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.MINUS_TWO_MINUS_ONE, target.getCounterCount(CounterType.MINUS_TWO_MINUS_ONE) + count);
                yield "-2/-1";
            }
            case MINUS_TWO_MINUS_TWO -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.MINUS_TWO_MINUS_TWO, target.getCounterCount(CounterType.MINUS_TWO_MINUS_TWO) + count);
                yield "-2/-2";
            }
            case MINUS_ZERO_MINUS_ONE -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.MINUS_ZERO_MINUS_ONE, target.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE) + count);
                yield "-0/-1";
            }
            case MINUS_ZERO_MINUS_TWO -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.MINUS_ZERO_MINUS_TWO, target.getCounterCount(CounterType.MINUS_ZERO_MINUS_TWO) + count);
                yield "-0/-2";
            }
            case PLUS_ZERO_PLUS_ONE -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.PLUS_ZERO_PLUS_ONE, target.getCounterCount(CounterType.PLUS_ZERO_PLUS_ONE) + count);
                yield "+0/+1";
            }
            case PLUS_ZERO_PLUS_TWO -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.PLUS_ZERO_PLUS_TWO, target.getCounterCount(CounterType.PLUS_ZERO_PLUS_TWO) + count);
                yield "+0/+2";
            }
            case CARRION -> { target.setCounterCount(CounterType.CARRION, target.getCounterCount(CounterType.CARRION) + count); yield "carrion"; }
            case CUBE -> { target.setCounterCount(CounterType.CUBE, target.getCounterCount(CounterType.CUBE) + count); yield "cube"; }
            case CREDIT -> { target.setCounterCount(CounterType.CREDIT, target.getCounterCount(CounterType.CREDIT) + count); yield "credit"; }
            case CURRENCY -> { target.setCounterCount(CounterType.CURRENCY, target.getCounterCount(CounterType.CURRENCY) + count); yield "currency"; }
            case DOOM -> { target.setCounterCount(CounterType.DOOM, target.getCounterCount(CounterType.DOOM) + count); yield "doom"; }
            case DREAM -> { target.setCounterCount(CounterType.DREAM, target.getCounterCount(CounterType.DREAM) + count); yield "dream"; }
            case CORPSE -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.CORPSE, target.getCounterCount(CounterType.CORPSE) + count);
                yield "corpse";
            }
            case DESPAIR -> { target.setCounterCount(CounterType.DESPAIR, target.getCounterCount(CounterType.DESPAIR) + count); yield "despair"; }
            case DEATH -> { target.setCounterCount(CounterType.DEATH, target.getCounterCount(CounterType.DEATH) + count); yield "death"; }
            case DELAY -> { target.setCounterCount(CounterType.DELAY, target.getCounterCount(CounterType.DELAY) + count); yield "delay"; }
            case EGG -> { target.setCounterCount(CounterType.EGG, target.getCounterCount(CounterType.EGG) + count); yield "egg"; }
            case DEVOTION -> { target.setCounterCount(CounterType.DEVOTION, target.getCounterCount(CounterType.DEVOTION) + count); yield "devotion"; }
            case DIVINITY -> { target.setCounterCount(CounterType.DIVINITY, target.getCounterCount(CounterType.DIVINITY) + count); yield "divinity"; }
            case HATCHLING -> { target.setCounterCount(CounterType.HATCHLING, target.getCounterCount(CounterType.HATCHLING) + count); yield "hatchling"; }
            case HOOFPRINT -> { target.setCounterCount(CounterType.HOOFPRINT, target.getCounterCount(CounterType.HOOFPRINT) + count); yield "hoofprint"; }
            case HUNGER -> { target.setCounterCount(CounterType.HUNGER, target.getCounterCount(CounterType.HUNGER) + count); yield "hunger"; }
            case INVITATION -> { target.setCounterCount(CounterType.INVITATION, target.getCounterCount(CounterType.INVITATION) + count); yield "invitation"; }
            case UNITY -> { target.setCounterCount(CounterType.UNITY, target.getCounterCount(CounterType.UNITY) + count); yield "unity"; }
            case KI -> { target.setCounterCount(CounterType.KI, target.getCounterCount(CounterType.KI) + count); yield "ki"; }
            case LANDMARK -> { target.setCounterCount(CounterType.LANDMARK, target.getCounterCount(CounterType.LANDMARK) + count); yield "landmark"; }
            case RITUAL -> { target.setCounterCount(CounterType.RITUAL, target.getCounterCount(CounterType.RITUAL) + count); yield "ritual"; }
            case STUDY -> { target.setCounterCount(CounterType.STUDY, target.getCounterCount(CounterType.STUDY) + count); yield "study"; }
            case WISH -> { target.setCounterCount(CounterType.WISH, target.getCounterCount(CounterType.WISH) + count); yield "wish"; }
            case SLEIGHT -> { target.setCounterCount(CounterType.SLEIGHT, target.getCounterCount(CounterType.SLEIGHT) + count); yield "sleight"; }
            case SLIME -> { target.setCounterCount(CounterType.SLIME, target.getCounterCount(CounterType.SLIME) + count); yield "slime"; }
            case STORAGE -> { target.setCounterCount(CounterType.STORAGE, target.getCounterCount(CounterType.STORAGE) + count); yield "storage"; }
            case AIM -> { target.setCounterCount(CounterType.AIM, target.getCounterCount(CounterType.AIM) + count); yield "aim"; }
            case ARROW -> { target.setCounterCount(CounterType.ARROW, target.getCounterCount(CounterType.ARROW) + count); yield "arrow"; }
            case BLAZE -> { target.setCounterCount(CounterType.BLAZE, target.getCounterCount(CounterType.BLAZE) + count); yield "blaze"; }
            case BLIGHT -> { target.setCounterCount(CounterType.BLIGHT, target.getCounterCount(CounterType.BLIGHT) + count); yield "blight"; }
            case BLOOD -> { target.setCounterCount(CounterType.BLOOD, target.getCounterCount(CounterType.BLOOD) + count); yield "blood"; }
            case BOUNTY -> { target.setCounterCount(CounterType.BOUNTY, target.getCounterCount(CounterType.BOUNTY) + count); yield "bounty"; }
            case BRIBERY -> { target.setCounterCount(CounterType.BRIBERY, target.getCounterCount(CounterType.BRIBERY) + count); yield "bribery"; }
            case BRICK -> { target.setCounterCount(CounterType.BRICK, target.getCounterCount(CounterType.BRICK) + count); yield "brick"; }
            case GEM -> { target.setCounterCount(CounterType.GEM, target.getCounterCount(CounterType.GEM) + count); yield "gem"; }
            case ELIXIR -> { target.setCounterCount(CounterType.ELIXIR, target.getCounterCount(CounterType.ELIXIR) + count); yield "elixir"; }
            case EON -> { target.setCounterCount(CounterType.EON, target.getCounterCount(CounterType.EON) + count); yield "eon"; }
            case EYEBALL -> { target.setCounterCount(CounterType.EYEBALL, target.getCounterCount(CounterType.EYEBALL) + count); yield "eyeball"; }
            case FADE -> { target.setCounterCount(CounterType.FADE, target.getCounterCount(CounterType.FADE) + count); yield "fade"; }
            case GOLD -> { target.setCounterCount(CounterType.GOLD, target.getCounterCount(CounterType.GOLD) + count); yield "gold"; }
            case GHOSTFORM -> { target.setCounterCount(CounterType.GHOSTFORM, target.getCounterCount(CounterType.GHOSTFORM) + count); yield "ghostform"; }
            case GROWTH -> { target.setCounterCount(CounterType.GROWTH, target.getCounterCount(CounterType.GROWTH) + count); yield "growth"; }
            case PRESSURE -> { target.setCounterCount(CounterType.PRESSURE, target.getCounterCount(CounterType.PRESSURE) + count); yield "pressure"; }
            case POLYP -> { target.setCounterCount(CounterType.POLYP, target.getCounterCount(CounterType.POLYP) + count); yield "polyp"; }
            case PLAGUE -> { target.setCounterCount(CounterType.PLAGUE, target.getCounterCount(CounterType.PLAGUE) + count); yield "plague"; }
            case QUEST -> { target.setCounterCount(CounterType.QUEST, target.getCounterCount(CounterType.QUEST) + count); yield "quest"; }
            case PUPA -> { target.setCounterCount(CounterType.PUPA, target.getCounterCount(CounterType.PUPA) + count); yield "pupa"; }
            case PAGE -> { target.setCounterCount(CounterType.PAGE, target.getCounterCount(CounterType.PAGE) + count); yield "page"; }
            case STUN -> { target.setCounterCount(CounterType.STUN, target.getCounterCount(CounterType.STUN) + count); yield "stun"; }
            case TOWER -> { target.setCounterCount(CounterType.TOWER, target.getCounterCount(CounterType.TOWER) + count); yield "tower"; }
            case TIME -> { target.setCounterCount(CounterType.TIME, target.getCounterCount(CounterType.TIME) + count); yield "time"; }
            case TREASURE -> { target.setCounterCount(CounterType.TREASURE, target.getCounterCount(CounterType.TREASURE) + count); yield "treasure"; }
            case AGE -> { target.setCounterCount(CounterType.AGE, target.getCounterCount(CounterType.AGE) + count); yield "age"; }
            case BAIT -> { target.setCounterCount(CounterType.BAIT, target.getCounterCount(CounterType.BAIT) + count); yield "bait"; }
            case VITALITY -> { target.setCounterCount(CounterType.VITALITY, target.getCounterCount(CounterType.VITALITY) + count); yield "vitality"; }
            case VALOR -> { target.setCounterCount(CounterType.VALOR, target.getCounterCount(CounterType.VALOR) + count); yield "valor"; }
            case HEALING -> { target.setCounterCount(CounterType.HEALING, target.getCounterCount(CounterType.HEALING) + count); yield "healing"; }
            case FEATHER -> { target.setCounterCount(CounterType.FEATHER, target.getCounterCount(CounterType.FEATHER) + count); yield "feather"; }
            case FATE -> { target.setCounterCount(CounterType.FATE, target.getCounterCount(CounterType.FATE) + count); yield "fate"; }
            case FILIBUSTER -> { target.setCounterCount(CounterType.FILIBUSTER, target.getCounterCount(CounterType.FILIBUSTER) + count); yield "filibuster"; }
            case FLOOD -> { target.setCounterCount(CounterType.FLOOD, target.getCounterCount(CounterType.FLOOD) + count); yield "flood"; }
            case HOURGLASS -> { target.setCounterCount(CounterType.HOURGLASS, target.getCounterCount(CounterType.HOURGLASS) + count); yield "hourglass"; }
            case PAIN -> { target.setCounterCount(CounterType.PAIN, target.getCounterCount(CounterType.PAIN) + count); yield "pain"; }
            case PARALYZATION -> { target.setCounterCount(CounterType.PARALYZATION, target.getCounterCount(CounterType.PARALYZATION) + count); yield "paralyzation"; }
            case PETAL -> { target.setCounterCount(CounterType.PETAL, target.getCounterCount(CounterType.PETAL) + count); yield "petal"; }
            case PETRIFICATION -> { target.setCounterCount(CounterType.PETRIFICATION, target.getCounterCount(CounterType.PETRIFICATION) + count); yield "petrification"; }
            case PIN -> { target.setCounterCount(CounterType.PIN, target.getCounterCount(CounterType.PIN) + count); yield "pin"; }
            case PREY -> { target.setCounterCount(CounterType.PREY, target.getCounterCount(CounterType.PREY) + count); yield "prey"; }
            case PRIMEVAL -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.PRIMEVAL, target.getCounterCount(CounterType.PRIMEVAL) + count);
                target.setCounterTimestamp(CounterType.PRIMEVAL, gameData.nextTimestamp());
                yield "primeval";
            }
            case FUNGUS -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.FUNGUS, target.getCounterCount(CounterType.FUNGUS) + count);
                yield "fungus";
            }
            case SPORE -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(CounterType.SPORE, target.getCounterCount(CounterType.SPORE) + count);
                yield "spore";
            }
            case FUSE -> { target.setCounterCount(CounterType.FUSE, target.getCounterCount(CounterType.FUSE) + count); yield "fuse"; }
            case VERSE -> { target.setCounterCount(CounterType.VERSE, target.getCounterCount(CounterType.VERSE) + count); yield "verse"; }
            case ICE -> { target.setCounterCount(CounterType.ICE, target.getCounterCount(CounterType.ICE) + count); yield "ice"; }
            case INFECTION -> { target.setCounterCount(CounterType.INFECTION, target.getCounterCount(CounterType.INFECTION) + count); yield "infection"; }
            case INCARNATION -> { target.setCounterCount(CounterType.INCARNATION, target.getCounterCount(CounterType.INCARNATION) + count); yield "incarnation"; }
            case INCUBATION -> { target.setCounterCount(CounterType.INCUBATION, target.getCounterCount(CounterType.INCUBATION) + count); yield "incubation"; }
            case MAGNET -> { target.setCounterCount(CounterType.MAGNET, target.getCounterCount(CounterType.MAGNET) + count); yield "magnet"; }
            case MANIFESTATION -> { target.setCounterCount(CounterType.MANIFESTATION, target.getCounterCount(CounterType.MANIFESTATION) + count); yield "manifestation"; }
            case MINE -> { target.setCounterCount(CounterType.MINE, target.getCounterCount(CounterType.MINE) + count); yield "mine"; }
            case MUSIC -> { target.setCounterCount(CounterType.MUSIC, target.getCounterCount(CounterType.MUSIC) + count); yield "music"; }
            case MUSTER -> { target.setCounterCount(CounterType.MUSTER, target.getCounterCount(CounterType.MUSTER) + count); yield "muster"; }
            case NIGHT -> { target.setCounterCount(CounterType.NIGHT, target.getCounterCount(CounterType.NIGHT) + count); yield "night"; }
            case WIND -> { target.setCounterCount(CounterType.WIND, target.getCounterCount(CounterType.WIND) + count); yield "wind"; }
            case WINCH -> { target.setCounterCount(CounterType.WINCH, target.getCounterCount(CounterType.WINCH) + count); yield "winch"; }
            case WAGE -> { target.setCounterCount(CounterType.WAGE, target.getCounterCount(CounterType.WAGE) + count); yield "wage"; }
            case RUST -> { target.setCounterCount(CounterType.RUST, target.getCounterCount(CounterType.RUST) + count); yield "rust"; }
            case SOOT -> { target.setCounterCount(CounterType.SOOT, target.getCounterCount(CounterType.SOOT) + count); yield "soot"; }
            case SOUL -> { target.setCounterCount(CounterType.SOUL, target.getCounterCount(CounterType.SOUL) + count); yield "soul"; }
            case VORTEX -> { target.setCounterCount(CounterType.VORTEX, target.getCounterCount(CounterType.VORTEX) + count); yield "vortex"; }
            case VELOCITY -> { target.setCounterCount(CounterType.VELOCITY, target.getCounterCount(CounterType.VELOCITY) + count); yield "velocity"; }
            case TRAINING -> { target.setCounterCount(CounterType.TRAINING, target.getCounterCount(CounterType.TRAINING) + count); yield "training"; }
            case THEFT -> { target.setCounterCount(CounterType.THEFT, target.getCounterCount(CounterType.THEFT) + count); yield "theft"; }
            case TIDE -> { target.setCounterCount(CounterType.TIDE, target.getCounterCount(CounterType.TIDE) + count); yield "tide"; }
            case BASE_POWER_FOUR, BASE_TOUGHNESS_FOUR -> {
                if (count <= 0) { yield null; }
                target.setCounterCount(counterType, target.getCounterCount(counterType) + count);
                target.setCounterTimestamp(counterType, gameData.nextTimestamp());
                yield counterType == CounterType.BASE_POWER_FOUR ? "base power 4" : "base toughness 4";
            }
            case HASTE, DEATHTOUCH, DECAYED, FLYING, FIRST_STRIKE, DOUBLE_STRIKE, HEXPROOF,
                 INDESTRUCTIBLE, LIFELINK, REACH, TRAMPLE, MENACE, VIGILANCE -> {
                target.setCounterCount(counterType, target.getCounterCount(counterType) + count);
                if (count > 0) {
                    target.setCounterTimestamp(counterType, gameData.nextTimestamp());
                }
                yield counterType.name().toLowerCase();
            }
            default -> {
                target.setCounterCount(counterType, target.getCounterCount(counterType) + count);
                yield counterType.name().toLowerCase();
            }
        };
        if (counterName == null || count <= 0) return 0;

        emitCountersPut(gameData, target, Map.of(counterType, count), counterPlacingPlayerId, batched, List.of());
        if (!logged) {
            return count;
        }

        logCountersPut(gameData, entry, target, counterName, count);

        // Lore counters on Sagas trigger chapter abilities (CR 715.2b)
        if (entry != null && counterType == CounterType.LORE && target.getCard().isSaga()) {
            int finalLoreCount = target.getCounterCount(CounterType.LORE);
            for (int loreCount = previousLoreCount + 1; loreCount <= finalLoreCount; loreCount++) {
                triggerSagaChapter(gameData, entry, target, loreCount);
            }
        }

        return count;
    }

    /**
     * Emits the events of {@code placingPlayerId} having put the counters {@code placed} on {@code target}, which
     * already has them: every counter placement's, whatever put them (a spell or ability, a cost, a damage
     * replacement), so each "whenever counters are put" ability and the turn's history see it. Counters of several
     * kinds are one placement (proliferate gives a permanent one more of each kind it has, CR 701.34a): an ability
     * about one kind sees that kind's counters, one about "one or more counters" of any kind triggers once with their
     * total (CR 603.2c).
     */
    public void announceCountersPut(GameData gameData, Permanent target, Map<CounterType, Integer> placed,
                                    UUID placingPlayerId) {
        announceCountersPut(gameData, target, placed, placingPlayerId, List.of());
    }

    /**
     * {@link #announceCountersPut(GameData, Permanent, Map, UUID)}, whose +1/+1 counters the "on another creature" and
     * "on a Human" abilities of {@code excludedSources} don't see: the permanents {@code target} entered with.
     */
    public void announceCountersPut(GameData gameData, Permanent target, Map<CounterType, Integer> placed,
                                    UUID placingPlayerId, List<Permanent> excludedSources) {
        if (target != null) {
            emitCountersPut(gameData, target, placed, placingPlayerId, false, excludedSources);
        }
    }

    /**
     * {@link #announceCountersPut}; a placement of a {@code batched} one leaves the "one or more" events about the
     * whole batch to its caller ({@link #firePlacementBatchEvents}).
     */
    private void emitCountersPut(GameData gameData, Permanent target, Map<CounterType, Integer> placedByKind,
                                 UUID placingPlayerId, boolean batched, List<Permanent> excludedSources) {
        Map<CounterType, Integer> placed = new EnumMap<>(CounterType.class);
        placedByKind.forEach((kind, count) -> {
            if (count > 0) {
                placed.put(kind, count);
            }
        });
        if (placed.isEmpty()) {
            return;
        }
        int total = placed.values().stream().reduce(0, SaturatingMath::add);
        int plusOnes = placed.getOrDefault(CounterType.PLUS_ONE_PLUS_ONE, 0);
        int minusOnes = placed.getOrDefault(CounterType.MINUS_ONE_MINUS_ONE, 0);
        int loyalty = placed.getOrDefault(CounterType.LOYALTY, 0);
        if (plusOnes > 0) {
            emitPlusOnePlaced(gameData, target, placingPlayerId, excludedSources, plusOnes);
            fireCounterPutOnControlledCreatureTriggers(gameData, target, total, placingPlayerId);
        }
        if (placed.size() == 1) {
            notifyCountersPlaced(gameData, null, target, placed.keySet().iterator().next(), total, placingPlayerId);
        } else {
            // The abilities about any kind see one placement; those that read the kind see each kind's.
            notifyCountersPlaced(gameData, null, target, null, total, placingPlayerId);
            placed.forEach((kind, count) -> emitKindPlaced(gameData, target, kind, count, placingPlayerId));
        }
        boolean furtherKind = false;
        for (Map.Entry<CounterType, Integer> kind : placed.entrySet()) {
            int previousCount = target.getCounterCount(kind.getKey()) - kind.getValue();
            notifySelfCountersPlaced(gameData, target, kind.getKey(), previousCount, kind.getValue(), furtherKind);
            furtherKind = true;
        }
        recordCounterPlacedOnCreature(gameData, target, placingPlayerId);
        if (plusOnes > 0) {
            recordPlusOnePlusOneCounterPlacedOnCreature(gameData, target, placingPlayerId);
            recordPlusOnePlusOneCounterPlacedOnControlledPermanent(gameData, target, plusOnes, placingPlayerId);
            if (!batched) {
                firePlusOnePlusOneCountersPutOnOtherControlledHeroTriggers(gameData, target, plusOnes,
                        placingPlayerId);
            }
            firePlusOnePlusOneCountersPutOnAnotherCreatureTriggers(gameData, target, plusOnes, placingPlayerId);
        }
        if (loyalty > 0 && !batched) {
            fireLoyaltyCountersPutOnPlaneswalkerTriggers(gameData, target, placingPlayerId, loyalty);
        }
        // Flourishing Defenses etc.: "whenever a -1/-1 counter is put on a creature."
        if (minusOnes > 0) {
            emitMinusOnePlaced(gameData, target, minusOnes, placingPlayerId);
        }
        if (plusOnes == 0) {
            fireCounterPutOnControlledCreatureTriggers(gameData, target, total, placingPlayerId);
        }
    }

    /** The events about one kind of a placement of several kinds, for the abilities that read the kind. */
    private void emitKindPlaced(GameData gameData, Permanent target, CounterType kind, int count,
                                UUID placingPlayerId) {
        if (kind == CounterType.LORE) {
            for (int i = 0; i < count; i++) {
                gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.YOU_PUT_LORE_COUNTER, target, placingPlayerId,
                        kind, 1));
            }
        } else if (kind == CounterType.TIME) {
            gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.YOU_PUT_TIME_COUNTERS, target, placingPlayerId,
                    kind, count));
        }
        fireYouPutCountersOnAnotherCreatureTriggers(gameData, target, kind, count, placingPlayerId);
        fireOpponentPutsCountersOnControlledCreatureTriggers(gameData, target, kind, count, placingPlayerId);
    }

    /**
     * Whether a counter of {@code counterType} could be put on {@code permanent}: the second half of a move, checked
     * before the first half removes anything (CR 122.5).
     */
    public boolean canReceiveCounter(GameData gameData, Permanent permanent, CounterType counterType) {
        if (gameQueryService.cantHaveCounters(gameData, permanent)) {
            return false;
        }
        return switch (counterType) {
            case PLUS_ONE_PLUS_ONE -> !gameQueryService.cantHavePlusOnePlusOneCounters(gameData, permanent);
            case MINUS_ONE_MINUS_ONE -> !gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, permanent);
            default -> true;
        };
    }

    /**
     * Moves up to {@code amount} counters of {@code counterType} from {@code from} onto {@code to}, put by the
     * entry's controller (CR 122.5): nothing when both are one permanent, {@code from} has none, or {@code to} can't
     * have it. {@code to}'s controller is asked for the order of the counter replacements where it matters
     * ({@link SimultaneousCounterSupport}). Returns how many were removed from {@code from}.
     */
    public int moveCounters(GameData gameData, StackEntry entry, Permanent from, Permanent to,
                            CounterType counterType, int amount) {
        int moved = removeCountersForMove(gameData, from, to, counterType, amount,
                entry == null ? null : entry.getControllerId());
        if (moved > 0) {
            simultaneousCounterSupport.put(gameData, entry, List.of(new ChoiceContext.PlannedCounters(to.getId(),
                    counterType, moved, placingPlayerId(gameData, entry, to))));
        }
        return moved;
    }

    /** {@link #moveCounters} of every counter of each of {@code kinds}, put on {@code to} at once. */
    public void moveAllCounters(GameData gameData, StackEntry entry, Permanent from, Permanent to,
                                List<CounterType> kinds) {
        List<ChoiceContext.PlannedCounters> placements = new ArrayList<>();
        for (CounterType kind : kinds) {
            int moved = removeCountersForMove(gameData, from, to, kind, from.getCounterCount(kind),
                    entry.getControllerId());
            if (moved > 0) {
                placements.add(new ChoiceContext.PlannedCounters(to.getId(), kind, moved, entry.getControllerId()));
            }
        }
        simultaneousCounterSupport.put(gameData, entry, placements);
    }

    /**
     * The removal half of a move: up to {@code amount} counters of {@code counterType} leave {@code from} when
     * {@code to} could have them put on it (CR 122.5), with what a removal of those counters sends (an oil removal, the
     * last time counter of a vanishing permanent). Returns how many were removed.
     */
    public int removeCountersForMove(GameData gameData, Permanent from, Permanent to,
                                     CounterType counterType, int amount, UUID movingPlayerId) {
        if (from == null || to == null || from.getId().equals(to.getId()) || amount <= 0
                || !canReceiveCounter(gameData, to, counterType) || cantBeRemoved(gameData, from, counterType)) {
            return 0;
        }
        int current = from.getCounterCount(counterType);
        int moved = Math.min(amount, current);
        if (moved <= 0) {
            return 0;
        }
        from.setCounterCount(counterType, current - moved);
        checkLastTimeCounterRemoved(gameData, from, counterType, current);
        // Moving counters removes them from the first permanent (Scrounging Bandar's ruling): "when you remove the
        // last [kind] counter" sees the mover remove them.
        notifyLastCounterRemoved(gameData, from, counterType, moved, movingPlayerId);
        gameData.reportCountersRemoved(from);
        return moved;
    }

    /**
     * The kinds of counter {@code permanent} has, in {@link CounterType} order. What a removal may take is
     * {@link GameQueryService#removableCounterKinds} instead.
     */
    public static List<CounterType> counterKindsOn(Permanent permanent) {
        return java.util.Arrays.stream(CounterType.values())
                .filter(kind -> kind != CounterType.ANY && kind != CounterType.SILVER)
                .filter(kind -> permanent.getCounterCount(kind) > 0)
                .toList();
    }

    /**
     * Asks the controller the first slot from {@code index} on that can still move a counter (its first permanent has
     * one of the kind, its second can have it), or puts what was moved when none is left. Returns whether a question
     * is open, a slot's or the order of the replacements of what was moved.
     */
    public boolean askNextCounterMove(GameData gameData, StackEntry entry, UUID controllerId,
                                      List<ChoiceContext.CounterMoveSlot> slots, int index, List<Integer> moved,
                                      String sourceCardName) {
        for (int i = index; i < slots.size(); i++) {
            ChoiceContext.CounterMoveSlot slot = slots.get(i);
            Permanent from = gameQueryService.findPermanentById(gameData, slot.fromPermanentId());
            Permanent to = gameQueryService.findPermanentById(gameData, slot.toPermanentId());
            int max = from == null ? 0 : gameQueryService.removableCounterCount(gameData, from, slot.counterType());
            if (max <= 0 || to == null || from.getId().equals(to.getId())
                    || !canReceiveCounter(gameData, to, slot.counterType())) {
                continue;
            }
            List<Integer> answered = new ArrayList<>(moved);
            while (answered.size() < i) {
                answered.add(0);
            }
            playerInputService.beginMoveCountersAmountChoice(gameData, controllerId,
                    new ChoiceContext.MoveCountersAmountChoice(slots, i, answered, sourceCardName),
                    GameText.of(FaceDownVisibility.ref(gameData, from)), GameText.of(FaceDownVisibility.ref(gameData, to)),
                    counterTypeName(slot.counterType()), max);
            return true;
        }
        return !putMovedCounters(gameData, entry, slots, moved);
    }

    /**
     * Applies the answer to the slot {@code ctx} asked: removes that many counters (at most what is there now), then
     * asks the next slot or puts everything moved. Returns whether another question was asked.
     */
    public boolean answerCounterMove(GameData gameData, StackEntry entry, UUID controllerId,
                                     ChoiceContext.MoveCountersAmountChoice ctx, int chosen) {
        ChoiceContext.CounterMoveSlot slot = ctx.slots().get(ctx.index());
        Permanent from = gameQueryService.findPermanentById(gameData, slot.fromPermanentId());
        Permanent to = gameQueryService.findPermanentById(gameData, slot.toPermanentId());
        int removed = removeCountersForMove(gameData, from, to, slot.counterType(), chosen, controllerId);
        List<Integer> moved = new ArrayList<>(ctx.moved());
        moved.add(removed);
        return askNextCounterMove(gameData, entry, controllerId, ctx.slots(), ctx.index() + 1, moved,
                ctx.sourceCardName());
    }

    /**
     * Puts the counters the answered slots removed on their destinations at once: one placement per destination and
     * kind. Returns {@code false} when a destination's controller is asked for a replacement order first.
     */
    private boolean putMovedCounters(GameData gameData, StackEntry entry, List<ChoiceContext.CounterMoveSlot> slots,
                                     List<Integer> moved) {
        Map<UUID, Map<CounterType, Integer>> counters = new LinkedHashMap<>();
        for (int i = 0; i < moved.size() && i < slots.size(); i++) {
            if (moved.get(i) > 0) {
                ChoiceContext.CounterMoveSlot slot = slots.get(i);
                counters.computeIfAbsent(slot.toPermanentId(), id -> new EnumMap<>(CounterType.class))
                        .merge(slot.counterType(), moved.get(i), Integer::sum);
            }
        }
        List<ChoiceContext.PlannedCounters> placements = new ArrayList<>();
        counters.forEach((toId, kinds) -> {
            Permanent to = gameQueryService.findPermanentById(gameData, toId);
            if (to != null) {
                kinds.forEach((kind, count) -> placements.add(new ChoiceContext.PlannedCounters(toId, kind, count,
                        placingPlayerId(gameData, entry, to))));
            }
        });
        return simultaneousCounterSupport.put(gameData, entry, placements);
    }

    public String counterTypeName(CounterType counterType) {
        return switch (counterType) {
            case CHARGE -> "charge";
            case LORE -> "lore";
            case LOYALTY -> "loyalty";
            case PLUS_ONE_PLUS_ONE -> "+1/+1";
            case PLUS_ONE_PLUS_ZERO -> "+1/+0";
            case PLUS_TWO_PLUS_ZERO -> "+2/+0";
            case PLUS_ONE_PLUS_TWO -> "+1/+2";
            case PLUS_TWO_PLUS_TWO -> "+2/+2";
            case PLUS_ZERO_PLUS_TWO -> "+0/+2";
            case MINUS_ONE_MINUS_ONE -> "-1/-1";
            case MINUS_ONE_MINUS_ZERO -> "-1/-0";
            case MINUS_TWO_MINUS_TWO -> "-2/-2";
            case HATCHLING -> "hatchling";
            case STUDY -> "study";
            case WISH -> "wish";
            case SLIME -> "slime";
            case AIM -> "aim";
            case DELAY -> "delay";
            case BASE_POWER_FOUR -> "base power 4";
            case BASE_TOUGHNESS_FOUR -> "base toughness 4";
            case HEXPROOF_FROM_WHITE -> "hexproof from white";
            case HEXPROOF_FROM_BLUE -> "hexproof from blue";
            case HEXPROOF_FROM_BLACK -> "hexproof from black";
            case HEXPROOF_FROM_RED -> "hexproof from red";
            case HEXPROOF_FROM_GREEN -> "hexproof from green";
            default -> counterType.name().toLowerCase();
        };
    }

    public void removeCounterFromPermanent(GameData gameData, Permanent target,
                                            CounterType counterType, int amount) {
        int current = target.getCounterCount(counterType);
        if (current <= 0 || amount <= 0 || cantBeRemoved(gameData, target, counterType)) {
            return;
        }

        int removed = Math.min(current, amount);
        target.setCounterCount(counterType, current - removed);
        checkLastTimeCounterRemoved(gameData, target, counterType, current);
        gameData.reportCountersRemoved(target);
        gameLogService.append(gameData, GameLog.builder()
                .card(target.getCard())
                .text(" removes " + removed + " " + counterTypeName(counterType) + " counter(s).")
                .build());
        log.info("Game {} - {} removes {} {} counter(s)", gameData.id, target.getCard().getName(),
                removed, counterTypeName(counterType));
    }

    public void removeCountersFromPermanent(GameData gameData, Permanent permanent,
                                            CounterType counterType, int count) {
        if (cantBeRemoved(gameData, permanent, counterType)) {
            return;
        }
        int remaining = count;
        if (counterType == CounterType.ANY) {
            int minusOneCounters = permanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE);
            int removeMinusOne = Math.min(minusOneCounters, remaining);
            permanent.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, minusOneCounters - removeMinusOne);
            remaining -= removeMinusOne;
            if (remaining > 0) {
                permanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE,
                        permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) - remaining);
            }
        } else {
            int current = permanent.getCounterCount(counterType);
            int removed = Math.min(current, count);
            permanent.setCounterCount(counterType, current - removed);
            checkLastTimeCounterRemoved(gameData, permanent, counterType, current);
        }
        gameData.reportCountersRemoved(permanent);

        String counterName = counterTypeName(counterType);
        String counterText = count == 1
                ? "a " + counterName + " counter"
                : count + " " + counterName + " counters";
        gameLogService.append(gameData, GameLog.cardThen(
                permanent.getCard(), " removes " + counterText + "."));
    }

    /**
     * Removes every counter from {@code permanent} as {@code removingPlayerId} does ("remove all counters from"):
     * the last counter of each kind raises its event ("when you remove the
     * last intervention counter", Divine Intervention) and the last time counter triggers vanishing (CR 702.63a).
     * Silver counters are no permanent's. A battle's defense counters are the caller's to check.
     *
     * @return how many counters were removed
     */
    public int removeAllCounters(GameData gameData, Permanent permanent, UUID removingPlayerId) {
        int removed = 0;
        int timeCountersBefore = permanent.getCounterCount(CounterType.TIME);
        Map<CounterType, Integer> removedByKind = new EnumMap<>(CounterType.class);
        for (CounterType counterType : CounterType.values()) {
            if (counterType == CounterType.ANY || counterType == CounterType.SILVER
                    || cantBeRemoved(gameData, permanent, counterType)) {
                continue;
            }
            int count = permanent.getCounterCount(counterType);
            removed += count;
            if (count > 0) {
                removedByKind.put(counterType, count);
            }
            permanent.setCounterCount(counterType, 0);
        }
        removedByKind.forEach((counterType, count) ->
                notifyLastCounterRemoved(gameData, permanent, counterType, count, removingPlayerId));
        checkLastTimeCounterRemoved(gameData, permanent, CounterType.TIME, timeCountersBefore);
        gameData.reportCountersRemoved(permanent);
        return removed;
    }

    /**
     * Whether {@code permanent}'s counters of {@code counterType} can't be removed: stun counters an opponent's Fear of
     * Sleep Paralysis keeps on it, which no removal or move takes off (its rulings).
     */
    private boolean cantBeRemoved(GameData gameData, Permanent permanent, CounterType counterType) {
        return counterType == CounterType.STUN && gameQueryService.stunCountersLocked(gameData, permanent);
    }

    /** Vanishing's sacrifice ability triggers whenever the last time counter is removed. */
    public void checkLastTimeCounterRemoved(GameData gameData, Permanent permanent,
                                              CounterType counterType, int previousCount) {
        if (counterType != CounterType.TIME || previousCount <= 0
                || permanent.getCounterCount(CounterType.TIME) != 0
                || !gameQueryService.hasKeyword(gameData, permanent,
                com.github.laxika.magicalvibes.model.Keyword.VANISHING)) return;
        UUID controllerId = controllerOf(gameData, permanent);
        if (controllerId == null) return;
        // The permanent's own ability: the effects that make its abilities trigger an additional time count it
        // (CR 603.3).
        Permanent snapshot = new Permanent(permanent);
        triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(VANISHING_SACRIFICE,
                permanent.getCard(), permanent, controllerId,
                FaceDownVisibility.ref(gameData, permanent).renderPublic() + "'s vanishing ability",
                ConditionContext.forPermanent(permanent, controllerId),
                entry -> entry.setSourcePermanentSnapshot(snapshot)));
    }

    /** Triggers {@code saga}'s chapter ability {@code loreCount}, reached by a lore counter {@code entry} put on it. */
    public void triggerSagaChapter(GameData gameData, StackEntry entry, Permanent saga, int loreCount) {
        sagaChapterService.triggerSagaChapter(gameData, saga, saga.getCard(), entry.getControllerId(), loreCount);
    }

    private UUID controllerOf(GameData gameData, Permanent permanent) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null && battlefield.contains(permanent)) {
                return playerId;
            }
        }
        return null;
    }

    /**
     * Emits the placement of {@code amount} counters on {@code target} by the controller of {@code entry} (or the
     * resolving controller, or {@code target}'s), whose kind the caller doesn't say.
     */
    public void notifyCountersPlaced(GameData gameData, StackEntry entry, Permanent target, int amount) {
        notifyCountersPlaced(gameData, entry, target, null, amount, target == null ? null
                : placingPlayerId(gameData, entry, target));
    }

    /** Emits the placement of {@code amount} counters of {@code counterType} on {@code target}. */
    public void notifyCountersPlaced(GameData gameData, StackEntry entry, Permanent target,
                                     CounterType counterType, int amount) {
        notifyCountersPlaced(gameData, entry, target, counterType, amount,
                target == null ? null : placingPlayerId(gameData, entry, target));
    }

    private void notifyCountersPlaced(GameData gameData, StackEntry entry, Permanent target,
                                      CounterType counterType, int amount, UUID placingPlayerId) {
        if (target == null || amount <= 0) return;
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.PLACED, target, placingPlayerId, counterType, amount));
    }

    public void notifyCountersPlaced(GameData gameData, StackEntry entry, Permanent target,
                                     int amount, CounterType counterType) {
        notifyCountersPlaced(gameData, entry, target, counterType, amount);
    }

    /** Emits that {@code removingPlayerId} removed {@code removed} counters of {@code counterType} from it. */
    public void notifyLastCounterRemoved(GameData gameData, Permanent source, CounterType counterType,
                                         int removed, UUID removingPlayerId) {
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.LAST_REMOVED, source, removingPlayerId, counterType,
                removed));
    }

    /** Emits the placement of counters on {@code target}, a creature, seen by the placing player's other permanents. */
    public void fireYouPutCountersOnAnotherCreatureTriggers(
            GameData gameData, Permanent target, CounterType counterType, int amount, UUID placingPlayerId) {
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.YOU_PUT_ON_ANOTHER_CREATURE, target, placingPlayerId,
                counterType, amount));
    }

    /** Emits the placement of counters on {@code target}, seen by the opponents of the player who controls it. */
    public void fireOpponentPutsCountersOnControlledCreatureTriggers(
            GameData gameData, Permanent target, CounterType counterType, int amount, UUID placingPlayerId) {
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.OPPONENT_PUTS_ON_OWN_CREATURE, target,
                placingPlayerId, counterType, amount));
    }

    /**
     * Emits {@code target}'s own placement of {@code amount} counters of {@code counterType}, {@code previousCount} of
     * them there before, and whether it is the turn's first placement on it.
     */
    public void notifySelfCountersPlaced(GameData gameData, StackEntry entry, Permanent target,
                                         CounterType counterType, int previousCount, int amount) {
        notifySelfCountersPlaced(gameData, target, counterType, previousCount, amount, false);
    }

    /** As above; {@code furtherKind} says the same placement already reported another kind of its counters. */
    private void notifySelfCountersPlaced(GameData gameData, Permanent target, CounterType counterType,
                                          int previousCount, int amount, boolean furtherKind) {
        if (target != null && amount > 0) {
            boolean firstPlacementThisTurn = !CounterHistory.countersPutOn(gameData.turnHistory(), target.getId());
            gameData.rulesEvents.occur(CounterChangeEvent.of(
                            furtherKind ? Kind.SELF_PLACED_FURTHER_KIND : Kind.SELF_PLACED, target, null, counterType,
                            amount)
                    .withPrevious(previousCount, firstPlacementThisTurn));
        }
    }

    public void firePlusOnePlusOneCountersPutOnOtherControlledHeroTriggers(
            GameData gameData, Permanent target, int count, UUID placingPlayerId) {
        if (target == null) {
            return;
        }
        firePlusOnePlusOneCountersPutOnOtherControlledHeroTriggers(gameData, List.of(target), count, placingPlayerId);
    }

    /** Emits one placement of +1/+1 counters on all of {@code targets} at once, for the Hero watchers. */
    public void firePlusOnePlusOneCountersPutOnOtherControlledHeroTriggers(
            GameData gameData, List<Permanent> targets, int count, UUID placingPlayerId) {
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.PLUS_ONE_ON_OTHER_HERO, null, placingPlayerId,
                CounterType.PLUS_ONE_PLUS_ONE, count).withPermanents(targets, List.of()));
    }

    public void firePlusOnePlusOneCountersPutOnAnotherCreatureTriggers(
            GameData gameData, Permanent target, int count, UUID placingPlayerId) {
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.PLUS_ONE_ON_ANOTHER_CREATURE, target, placingPlayerId,
                CounterType.PLUS_ONE_PLUS_ONE, count));
    }

    /**
     * Convenience overload that infers the placing player from
     * {@link GameData#currentlyResolvingControllerId} — correct for every counter placed while a spell
     * or ability resolves (target/mass/source counter effects). Combat callers that place counters
     * outside stack resolution (wither/infect damage, end-of-combat self counters) must use the
     * {@code placingPlayerId} overload so the controller-restricted watcher fires correctly.
     */
    public void fireMinusOneMinusOneCounterPutOnCreatureTriggers(GameData gameData, Permanent creature, int count) {
        fireMinusOneMinusOneCounterPutOnCreatureTriggers(gameData, creature, count, gameData.currentlyResolvingControllerId);
    }

    /** Records and emits {@code count} -1/-1 counters put on {@code creature} by {@code placingPlayerId}. */
    public void fireMinusOneMinusOneCounterPutOnCreatureTriggers(GameData gameData, Permanent creature, int count,
                                                                 UUID placingPlayerId) {
        if (count <= 0 || creature == null || !gameQueryService.isCreature(gameData, creature)) {
            return;
        }
        emitMinusOnePlaced(gameData, creature, count, placingPlayerId);
        fireCounterPutOnControlledCreatureTriggers(gameData, creature, count, placingPlayerId);
    }

    private void emitMinusOnePlaced(GameData gameData, Permanent creature, int count, UUID placingPlayerId) {
        if (!gameQueryService.isCreature(gameData, creature)) {
            return;
        }
        recordCounterPlacedOnCreature(gameData, creature, placingPlayerId);
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.MINUS_ONE_PLACED, creature, placingPlayerId,
                CounterType.MINUS_ONE_MINUS_ONE, count));
    }

    public void firePlusOnePlusOneCounterTriggers(GameData gameData, Permanent target) {
        firePlusOnePlusOneCounterTriggers(gameData, target, placingPlayerId(gameData, null, target), List.of());
    }

    public void firePlusOnePlusOneCounterTriggers(GameData gameData, Permanent target,
                                                   UUID placingPlayerId) {
        firePlusOnePlusOneCounterTriggers(gameData, target, placingPlayerId, List.of());
    }

    public void firePlusOnePlusOneCounterTriggers(GameData gameData, Permanent target,
                                                   List<Permanent> excludedSources) {
        firePlusOnePlusOneCounterTriggers(gameData, target, placingPlayerId(gameData, null, target), excludedSources);
    }

    public void firePlusOnePlusOneCounterTriggers(GameData gameData, Permanent target,
                                                   UUID placingPlayerId, List<Permanent> excludedSources) {
        firePlusOnePlusOneCounterTriggers(gameData, target, placingPlayerId, excludedSources, 1);
    }

    /**
     * Emits a placement of {@code count} +1/+1 counters on {@code target} by {@code placingPlayerId}, whose abilities
     * {@code excludedSources} don't see, then the counter placement on a creature its controller's permanents see.
     */
    public void firePlusOnePlusOneCounterTriggers(GameData gameData, Permanent target,
                                                   UUID placingPlayerId, List<Permanent> excludedSources, int count) {
        emitPlusOnePlaced(gameData, target, placingPlayerId, excludedSources, count);
        fireCounterPutOnControlledCreatureTriggers(gameData, target, 1, placingPlayerId);
    }

    private static void emitPlusOnePlaced(GameData gameData, Permanent target, UUID placingPlayerId,
                                          List<Permanent> excludedSources, int count) {
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.PLUS_ONE_PLACED, target, placingPlayerId,
                CounterType.PLUS_ONE_PLUS_ONE, count).withPermanents(List.of(), excludedSources)
                .withPrevious(0, !CounterHistory.plusOneCountersPutOn(gameData.turnHistory(), target.getId())));
    }

    /**
     * Emits {@code count} counters put on {@code creature}, which its controller's permanents see, and whether it is the
     * turn's first such placement on it.
     */
    public void fireCounterPutOnControlledCreatureTriggers(GameData gameData, Permanent creature, int count,
                                                           UUID placingPlayerId) {
        if (count <= 0 || creature == null || !gameQueryService.isCreature(gameData, creature)) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        if (controllerId == null || gameData.playerBattlefields.get(controllerId) == null) {
            return;
        }
        boolean firstCountersThisTurn =
                !CounterHistory.countersPutOnControlledCreature(gameData.turnHistory(), creature.getId());
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.ON_CONTROLLED_CREATURE, creature, placingPlayerId,
                null, count).withController(controllerId).withPrevious(0, firstCountersThisTurn));
    }

    /** Emits {@code count} loyalty counters put on planeswalkers {@code controllerId} controls. */
    public void fireLoyaltyCountersPutOnControlledPlaneswalkersTriggers(
            GameData gameData, UUID controllerId, int count) {
        if (controllerId == null || count <= 0) {
            return;
        }
        gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(Kind.LOYALTY_ON_PLANESWALKERS, controllerId, count));
    }

    /**
     * Emits {@code count} loyalty counters {@code placingPlayerId} put on {@code planeswalker}: its controller's
     * "on planeswalkers you control" and the placer's "whenever you put loyalty counters on a planeswalker".
     */
    public void fireLoyaltyCountersPutOnPlaneswalkerTriggers(
            GameData gameData, Permanent planeswalker, UUID placingPlayerId, int count) {
        if (planeswalker == null || count <= 0 || !gameQueryService.isPlaneswalker(gameData, planeswalker)) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, planeswalker.getId());
        fireLoyaltyCountersPutOnControlledPlaneswalkersTriggers(gameData, controllerId, count);
        fireYouPutLoyaltyCountersTriggers(gameData, planeswalker, placingPlayerId, count);
    }

    /**
     * Emits {@code count} loyalty counters {@code placingPlayerId} put on {@code planeswalker}, which the placer's
     * "whenever you put one or more loyalty counters on a planeswalker" sees (CR 122.6a: counters a permanent enters
     * with are put by its controller unless the effect says otherwise).
     */
    public void fireYouPutLoyaltyCountersTriggers(GameData gameData, Permanent planeswalker, UUID placingPlayerId,
                                                  int count) {
        if (planeswalker == null || placingPlayerId == null || count <= 0) {
            return;
        }
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.YOU_PUT_LOYALTY_COUNTERS, planeswalker,
                placingPlayerId, CounterType.LOYALTY, count));
    }

    /** Records that {@code placingPlayerId} put counters on {@code target} ({@link CounterHistory}). */
    public void recordCounterPlacedOnCreature(GameData gameData, Permanent target, UUID placingPlayerId) {
        recordCountersPut(gameData, target, null, placingPlayerId);
    }

    /**
     * Records that {@code placingPlayerId} put counters of {@code counterType} ({@code null}: of a kind not said) on
     * {@code target}, noting whether it is a creature now ({@link CounterHistory}).
     */
    public void recordCountersPut(GameData gameData, Permanent target, CounterType counterType,
                                  UUID placingPlayerId) {
        if (placingPlayerId == null || target == null) {
            return;
        }
        recordCountersPut(gameData, target, gameQueryService.findPermanentController(gameData, target.getId()),
                counterType, placingPlayerId, gameQueryService.isCreature(gameData, target));
    }

    /**
     * Records that {@code placingPlayerId} put counters of {@code counterType} on {@code target}, which
     * {@code controllerId} controls and which is a creature when {@code creature}: for a permanent entering with
     * counters, which isn't on the battlefield yet to look those up (CR 122.6).
     */
    public void recordCountersPut(GameData gameData, Permanent target, UUID controllerId, CounterType counterType,
                                  UUID placingPlayerId, boolean creature) {
        if (placingPlayerId == null || target == null) {
            return;
        }
        gameData.rulesEvents.occur(CounterChangeEvent.put(target, placingPlayerId, controllerId, counterType,
                creature));
    }

    public void recordPlusOnePlusOneCountersPutOnControlledCreaturesThisTurn(
            GameData gameData, Permanent target, int count, UUID placingPlayerId) {
        if (target == null) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        recordPlusOnePlusOneCountersPutOnControlledCreaturesThisTurn(
                gameData, target, controllerId, count, placingPlayerId);
    }

    public void recordPlusOnePlusOneCountersPutOnControlledCreaturesThisTurn(
            GameData gameData, Permanent target, UUID controllerId, int count, UUID placingPlayerId) {
        if (count <= 0 || target == null || controllerId == null
                || !gameQueryService.isCreature(gameData, target)) {
            return;
        }
        gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.GRAVEYARD_PLUS_ONE_ON_CREATURE, target, placingPlayerId,
                CounterType.PLUS_ONE_PLUS_ONE, count).withController(controllerId));
    }

    /** Records that {@code placingPlayerId} put +1/+1 counters on {@code target} ({@link CounterHistory}). */
    public void recordPlusOnePlusOneCounterPlacedOnCreature(GameData gameData, Permanent target,
                                                            UUID placingPlayerId) {
        recordCountersPut(gameData, target, CounterType.PLUS_ONE_PLUS_ONE, placingPlayerId);
    }

    public void recordPlusOnePlusOneCounterPlacedOnControlledPermanent(GameData gameData, Permanent target) {
        recordPlusOnePlusOneCounterPlacedOnControlledPermanent(gameData, target, 1);
    }

    public void recordPlusOnePlusOneCounterPlacedOnControlledPermanent(GameData gameData, Permanent target,
                                                                       int count) {
        if (target == null) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
                gameData, target, controllerId, count,
                gameData.currentlyResolvingControllerId != null
                        ? gameData.currentlyResolvingControllerId : controllerId);
    }

    public void recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
            GameData gameData, Permanent target, int count, UUID placingPlayerId) {
        if (target == null) {
            return;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
                gameData, target, controllerId, count, placingPlayerId);
    }

    public void recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
            GameData gameData, Permanent target, UUID controllerId) {
        recordPlusOnePlusOneCounterPlacedOnControlledPermanent(gameData, target, controllerId, 1);
    }

    public void recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
            GameData gameData, Permanent target, UUID controllerId, int count) {
        recordPlusOnePlusOneCounterPlacedOnControlledPermanent(gameData, target, controllerId, count, controllerId);
    }

    /**
     * Records that {@code placingPlayerId} put {@code count} +1/+1 counters on {@code target}, which {@code controllerId}
     * controls (an entering permanent isn't on the battlefield yet to look its controller up).
     */
    public void recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
            GameData gameData, Permanent target, UUID controllerId, int count, UUID placingPlayerId) {
        if (target != null && controllerId != null) {
            boolean firstPlacementOnThisPermanent =
                    !CounterHistory.plusOneCountersPutOn(gameData.turnHistory(), target.getId());
            recordPlusOnePlusOneCountersPutOnControlledCreaturesThisTurn(
                    gameData, target, controllerId, count, placingPlayerId);
            gameData.rulesEvents.occur(CounterChangeEvent.of(Kind.PLUS_ONE_ON_CONTROLLED_PERMANENT, target,
                    placingPlayerId, CounterType.PLUS_ONE_PLUS_ONE, count).withController(controllerId)
                    .withPrevious(0, firstPlacementOnThisPermanent));
        }
    }

    private UUID placingPlayerId(GameData gameData, StackEntry entry, Permanent target) {
        if (entry != null && entry.getControllerId() != null) {
            return entry.getControllerId();
        }
        if (gameData.currentlyResolvingControllerId != null) {
            return gameData.currentlyResolvingControllerId;
        }
        return gameQueryService.findPermanentController(gameData, target.getId());
    }


    /**
     * How many {@code type} counters (every kind, for {@code null}) each of the permanents has now, for the result of
     * the counter step about to act on them ({@link #counterChange}).
     */
    public Map<UUID, Integer> counterCounts(GameData gameData, Collection<UUID> permanentIds, CounterType type) {
        Map<UUID, Integer> counts = new LinkedHashMap<>();
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null) {
                counts.put(permanentId, type == null ? permanent.getTotalCounterCount() : permanent.getCounterCount(type));
            }
        }
        return counts;
    }

    /**
     * The counters put on ({@code added}) or removed from the permanents since {@link #counterCounts} found
     * {@code before}, as a counter step's result: how many, the permanents that changed (the same objects, still on
     * the battlefield) and their controllers.
     */
    public StepOutcome counterChange(GameData gameData, Map<UUID, Integer> before, CounterType type, boolean added) {
        int total = 0;
        List<UUID> changed = new ArrayList<>();
        List<UUID> controllers = new ArrayList<>();
        Map<UUID, Integer> after = counterCounts(gameData, before.keySet(), type);
        for (Map.Entry<UUID, Integer> was : before.entrySet()) {
            Integer now = after.get(was.getKey());
            int delta = now == null ? 0 : added ? now - was.getValue() : was.getValue() - now;
            if (delta > 0) {
                total = SaturatingMath.add(total, delta);
                changed.add(was.getKey());
                UUID controllerId = gameQueryService.findPermanentController(gameData, was.getKey());
                if (controllerId != null) {
                    controllers.add(controllerId);
                }
            }
        }
        return new StepOutcome(total, changed, controllers);
    }
}
