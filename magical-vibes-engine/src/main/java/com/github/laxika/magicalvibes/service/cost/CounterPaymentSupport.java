package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlannedCounterReplacementSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The payment action of the costs that put counters on permanents or remove counters from them, shared by their
 * {@link CostHandler}s and by the casting costs that remove counters.
 *
 * <p>Putting counters is a placement by the payer: the counter replacements that apply to that player's placement apply
 * (CR 614.1), and every "counters were put" event is raised once, so a "whenever you put one or more counters"
 * ability triggers once for the payment (CR 603.2c).
 *
 * <p>The counters one payment removes come off together: each permanent's removal is one event once every counter of
 * the payment is off, so "whenever one or more counters are removed from a permanent you control" triggers once for
 * each permanent, however many of its counters the payment takes. The last time counter removed triggers vanishing's
 * sacrifice (CR 702.63a) and the last counter of a kind the payer removes from their permanent triggers its "when you
 * remove the last" ability. A stun counter an opponent's Fear of Sleep Paralysis keeps on a permanent can't pay
 * (CR 118.3, {@link CounterReplacements#removableCounterCount}). Built with no counter action (a service test's registry),
 * it puts no counter and removes them raising only the removal events.
 */
@Component
public class CounterPaymentSupport {

    private final GameQueryService gameQueryService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final GameLogService gameLogService;
    private final PlannedCounterReplacementSupport plannedCounterReplacementSupport;

    public CounterPaymentSupport(@Lazy GameQueryService gameQueryService,
                                 @Lazy PermanentCounterSupport permanentCounterSupport,
                                 @Lazy GameLogService gameLogService,
                                 @Lazy PlannedCounterReplacementSupport plannedCounterReplacementSupport) {
        this.gameQueryService = gameQueryService;
        this.permanentCounterSupport = permanentCounterSupport;
        this.gameLogService = gameLogService;
        this.plannedCounterReplacementSupport = plannedCounterReplacementSupport;
    }

    /** One permanent's counters a payment removes, one kind for each counter. */
    public record Removal(Permanent permanent, List<CounterType> kinds) {

        public Removal {
            kinds = List.copyOf(kinds);
        }
    }

    /** Whether counters of {@code counterType} could be put on {@code permanent} (CR 118.3). */
    public boolean canGet(GameData gameData, Permanent permanent, CounterType counterType) {
        return !gameQueryService.counterReplacements().cantHaveCounters(gameData, permanent)
                && (counterType != CounterType.PLUS_ONE_PLUS_ONE
                || !gameQueryService.counterReplacements().cantHavePlusOnePlusOneCounters(gameData, permanent))
                && (counterType != CounterType.MINUS_ONE_MINUS_ONE
                || !gameQueryService.counterReplacements().cantHaveMinusOneMinusOneCounters(gameData, permanent));
    }

    /**
     * {@code count} counters of {@code counterType} the payer puts on {@code target}, before any replacement applies:
     * empty when it puts none, as on a permanent that can't get them.
     */
    public List<ChoiceContext.PlannedCounters> placement(CostContext context, Permanent target,
                                                         CounterType counterType, int count) {
        return target == null || count <= 0 || !canGet(context.gameData(), target, counterType) ? List.of()
                : List.of(new ChoiceContext.PlannedCounters(target.getId(), counterType, count, context.payerId())
                .putBy(CounterCause.COST));
    }

    /**
     * Puts {@code placements}, the counters of one payment, as the replacements that apply leave them, and logs them.
     * The order of those replacements was chosen before an activation or a cast paid anything
     * ({@link GameData#costCounters}); a payment made while something resolves asks for it here, and the answer puts the
     * counters before the resolution goes on (CR 616.1).
     */
    public void put(CostContext context, List<ChoiceContext.PlannedCounters> placements) {
        GameData gameData = context.gameData();
        if (permanentCounterSupport == null || context.purpose() == CostPurpose.RESOLUTION
                && askOrder(gameData, placements, new ChoiceContext.AfterPlannedCounters.Resolution(context.entry(),
                Map.of(), Map.of()))) {
            return;
        }
        for (ChoiceContext.PlannedCounters placement : placements) {
            Permanent target = gameQueryService.findPermanentById(gameData, placement.recipientId());
            OptionalInt decided = decided(gameData, placement);
            int placed = decided.isPresent()
                    ? permanentCounterSupport.putReplacedCountersAsCost(gameData, target, placement.type(),
                    decided.getAsInt(), context.payerId())
                    : permanentCounterSupport.putCountersAsCost(gameData, target, placement.type(),
                    placement.count(), context.payerId());
            if (placed > 0 && gameLogService != null) {
                gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                        .text(context.payer().getUsername() + " puts " + counterWords(placed, placement.type())
                                + " on ")
                        .card(target.getCard())).build());
            }
        }
    }

    /**
     * Asks the affected player for the order of the replacements of {@code placements}, counters put as a cost, when it
     * changes how many are put, {@code then} saying how the payment goes on (CR 616.1). Nothing may have been paid of an
     * activation or a cast, which is made again with the answer.
     *
     * @return whether a player is asked
     */
    public boolean askOrder(GameData gameData, List<ChoiceContext.PlannedCounters> placements,
                            ChoiceContext.AfterPlannedCounters then) {
        return orderMatters(gameData, placements)
                && plannedCounterReplacementSupport.applyReplacements(gameData, placements, then).isEmpty();
    }

    /** Whether {@link #askOrder} would ask. */
    public boolean orderMatters(GameData gameData, List<ChoiceContext.PlannedCounters> placements) {
        return plannedCounterReplacementSupport != null && !placements.isEmpty()
                && plannedCounterReplacementSupport.ordersMatter(gameData, placements);
    }

    /**
     * How many of the counters {@code placement} would put as a cost the replacement order chosen before the activation
     * or cast in progress paid anything leaves, or empty when none was chosen.
     */
    public static OptionalInt decided(GameData gameData, ChoiceContext.PlannedCounters placement) {
        return gameData.costCounters == null ? OptionalInt.empty() : OptionalInt.of(gameData.costCounters.stream()
                .filter(counters -> counters.recipientId().equals(placement.recipientId())
                        && counters.type() == placement.type() && counters.playerKind() == placement.playerKind())
                .mapToInt(ChoiceContext.PlannedCounters::count).findFirst().orElse(0));
    }

    /**
     * The permanent a source cost puts counters on or removes them from: the one {@code objects} names (the Equipment or
     * Aura that granted the ability), else the cost's source permanent, the resolving entry's source for a resolution
     * cost; {@code null} once it has left the battlefield (CR 400.7).
     */
    public Permanent source(CostContext context, CostObjects objects) {
        UUID id = !objects.permanentIds().isEmpty() ? objects.permanentIds().getFirst()
                : context.sourcePermanentId() != null ? context.sourcePermanentId()
                : context.entry() == null ? null : context.entry().getSourcePermanentId();
        return id == null ? null : gameQueryService.findPermanentById(context.gameData(), id);
    }

    /** The kinds of counter on {@code permanent} that could be removed and that {@code allows} accepts. */
    public List<CounterType> removableKinds(GameData gameData, Permanent permanent, Predicate<CounterType> allows) {
        return gameQueryService.counterReplacements()
                .removableCounterKinds(gameData, permanent, 1).stream().filter(allows).toList();
    }

    /** How many counters {@code allows} accepts could be removed from {@code permanent}. */
    public int removableCount(GameData gameData, Permanent permanent, Predicate<CounterType> allows) {
        return removableKinds(gameData, permanent, allows).stream()
                .mapToInt(kind -> gameQueryService.counterReplacements()
                        .removableCounterCount(gameData, permanent, kind))
                .sum();
    }

    /**
     * The kinds of {@code count} counters removed from {@code permanent} when its payer chose none: a -1/-1 counter
     * first, then a +1/+1 counter, then the other kinds {@code allows} accepts in a fixed order, leaving out the
     * counters {@code taken} already takes from it.
     *
     * @throws IllegalStateException when it doesn't have that many
     */
    public List<CounterType> defaultKinds(GameData gameData, Permanent permanent, Predicate<CounterType> allows,
                                          int count, List<CounterType> taken) {
        List<CounterType> order = new ArrayList<>(removableKinds(gameData, permanent, allows));
        order.sort((a, b) -> Integer.compare(priority(a), priority(b)));
        List<CounterType> kinds = new ArrayList<>();
        for (CounterType kind : order) {
            int left = gameQueryService.counterReplacements().removableCounterCount(gameData, permanent, kind)
                    - Collections.frequency(taken, kind);
            while (left-- > 0 && kinds.size() < count) {
                kinds.add(kind);
            }
        }
        if (kinds.size() < count) {
            throw new GameActionException(GameText.builder().text("Not enough counters on ")
                    .ref(FaceDownVisibility.ref(gameData, permanent)).build());
        }
        return kinds;
    }

    private static int priority(CounterType kind) {
        return switch (kind) {
            case MINUS_ONE_MINUS_ONE -> 0;
            case PLUS_ONE_PLUS_ONE -> 1;
            default -> 2;
        };
    }

    /**
     * Removes every counter of one payment: checks that each permanent still has them, then takes them all off and
     * raises each permanent's removal once, logging each.
     *
     * @throws IllegalStateException when a permanent doesn't have the counters named
     */
    public void remove(CostContext context, List<Removal> removals) {
        GameData gameData = context.gameData();
        Map<UUID, Permanent> permanents = new LinkedHashMap<>();
        Map<UUID, List<CounterType>> kindsById = new LinkedHashMap<>();
        for (Removal removal : removals) {
            if (removal.kinds().isEmpty()) {
                continue;
            }
            permanents.putIfAbsent(removal.permanent().getId(), removal.permanent());
            kindsById.computeIfAbsent(removal.permanent().getId(), id -> new ArrayList<>()).addAll(removal.kinds());
        }
        kindsById.forEach((id, kinds) -> {
            Permanent permanent = permanents.get(id);
            for (CounterType kind : new java.util.LinkedHashSet<>(kinds)) {
                if (kind == CounterType.ANY || kind == CounterType.SILVER
                        || gameQueryService.counterReplacements().removableCounterCount(gameData, permanent, kind)
                        < Collections.frequency(kinds, kind)) {
                    throw new GameActionException(GameText.builder().text("Not enough counters on ")
                            .ref(FaceDownVisibility.ref(gameData, permanent)).build());
                }
            }
        });
        Map<UUID, Integer> timeBefore = new LinkedHashMap<>();
        kindsById.forEach((id, kinds) -> {
            Permanent permanent = permanents.get(id);
            timeBefore.put(id, permanent.getCounterCount(CounterType.TIME));
            for (CounterType kind : kinds) {
                permanent.setCounterCount(kind, permanent.getCounterCount(kind) - 1);
            }
        });
        kindsById.forEach((id, kinds) -> {
            Permanent permanent = permanents.get(id);
            Map<CounterType, Integer> byKind = new EnumMap<>(CounterType.class);
            kinds.forEach(kind -> byKind.merge(kind, 1, Integer::sum));
            byKind.forEach((kind, removed) -> {
                if (permanentCounterSupport != null && permanent.getCounterCount(kind) == 0) {
                    permanentCounterSupport.notifyLastCounterRemoved(gameData, permanent, kind, removed,
                            context.payerId());
                }
            });
            if (permanentCounterSupport != null) {
                permanentCounterSupport.checkLastTimeCounterRemoved(gameData, permanent, CounterType.TIME,
                        timeBefore.get(id));
            }
            gameData.reportCountersRemoved(permanent);
            CounterType only = byKind.size() == 1 ? byKind.keySet().iterator().next() : null;
            if (gameLogService == null) {
                return;
            }
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " removes " + counterWords(kinds.size(), only)
                            + " from ")
                    .card(permanent.getCard())).build());
        });
    }

    /**
     * Removes the counters named by {@code permanentIds}, one for each time a permanent is named, as one payment
     * ({@link #remove}): of the kind {@code kinds} gives at the same place, or for a {@code null} or missing kind the
     * {@link #defaultKinds} {@code allows} accepts. Returns how many were removed.
     *
     * @throws IllegalStateException when a permanent named is gone or hasn't the counters
     */
    public int removeNamed(CostContext context, List<UUID> permanentIds, List<CounterType> kinds,
                           Predicate<CounterType> allows) {
        GameData gameData = context.gameData();
        Map<UUID, List<CounterType>> chosen = new LinkedHashMap<>();
        Map<UUID, Integer> unchosen = new LinkedHashMap<>();
        for (int i = 0; i < permanentIds.size(); i++) {
            UUID id = permanentIds.get(i);
            CounterType kind = i < kinds.size() ? kinds.get(i) : null;
            chosen.computeIfAbsent(id, ignored -> new ArrayList<>());
            if (kind == null) {
                unchosen.merge(id, 1, Integer::sum);
            } else {
                chosen.get(id).add(kind);
            }
        }
        List<Removal> removals = new ArrayList<>();
        chosen.forEach((id, picked) -> {
            Permanent permanent = id == null ? null : gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                throw new IllegalStateException("Chosen permanent not found on battlefield");
            }
            List<CounterType> all = new ArrayList<>(picked);
            all.addAll(defaultKinds(gameData, permanent, allows, unchosen.getOrDefault(id, 0), picked));
            removals.add(new Removal(permanent, all));
        });
        remove(context, removals);
        return permanentIds.size();
    }

    /**
     * The kinds a spell's casting cost that removes counters of {@code counterType} may remove: -1/-1 and
     * +1/+1 counters for {@link CounterType#ANY}, else that kind.
     */
    public static Predicate<CounterType> castingCostKinds(CounterType counterType) {
        return counterType == CounterType.ANY
                ? kind -> kind == CounterType.PLUS_ONE_PLUS_ONE || kind == CounterType.MINUS_ONE_MINUS_ONE
                : kind -> kind == counterType;
    }

    /** "a +1/+1 counter", "2 charge counters", or "2 counters" when {@code counterType} is {@code null}. */
    public static String counterWords(int count, CounterType counterType) {
        String label = counterType == null || label(counterType).isEmpty() ? "" : label(counterType) + " ";
        if (count == 1) {
            String word = label + "counter";
            return (word.startsWith("a") || word.startsWith("e") || word.startsWith("i") || word.startsWith("o")
                    || word.startsWith("u") ? "an " : "a ") + word;
        }
        return count + " " + label + "counters";
    }

    /** The name of {@code counterType} as the cost's text reads it ("+1/+1", "charge"). */
    public static String label(CounterType counterType) {
        return switch (counterType) {
            case PLUS_ONE_PLUS_ONE -> "+1/+1";
            case MINUS_ONE_MINUS_ONE -> "-1/-1";
            case MINUS_ZERO_MINUS_ONE -> "-0/-1";
            case ANY -> "";
            default -> counterType.name().toLowerCase().replace('_', ' ');
        };
    }
}
