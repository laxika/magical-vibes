package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The resolution scratchpad of one {@link StackEntry}: what an earlier step of the resolution left for
 * a later step to read. A step is one effect in the entry's effect list, and the steps run in the order
 * written (CR 608.2c), so "sacrifice this; if you do, draw a card" is a sacrifice step that records its
 * {@link DepartureResult} followed by a condition step that reads it.
 *
 * <p>Each step of a {@link StepKind} records its {@link StepOutcome} ({@link #withOutcome}), replacing the
 * outcome of the previous step of that kind, even when nothing happened, so a later step never reads an older
 * step's result. A later step reads it through {@link #outcome}: the {@code HappenedThisWay} condition, the
 * {@code AmountThisWay} amount and the {@code thisWay} / {@code playersThisWay} subjects. A removal step's
 * {@link DepartureResult}s are its {@link StepKind#DESTROY} and {@link StepKind#SACRIFICE} outcomes too, and each of
 * those kinds keeps the departures of its own latest step ({@link #departures(StepKind)}), so a destroy step between a
 * sacrifice and "the sacrificed creature's power" doesn't lose the sacrifice's.</p>
 *
 * <p>Immutable, so a {@link StackEntry} copy shares it safely with the live game.</p>
 *
 * @param departures the departures recorded by the most recent step that removed permanents ("this
 *                   way"), including those that stayed on the battlefield (indestructible,
 *                   regenerated), with their last-known information (CR 608.2h). A removal step records
 *                   its results even when nothing left, so a later step never reads an older step's departures
 * @param pickedIds  the ids a player picked in an earlier step, for the next step to act on
 * @param outcomes   the outcome of the most recent step of each kind
 * @param departuresByKind the departures of the most recent {@link StepKind#DESTROY} and {@link StepKind#SACRIFICE}
 *                   step, each kind's own (a step that removes both ways is the latest step of both)
 */
public record ResolutionResults(List<DepartureResult> departures, List<UUID> pickedIds,
                                Map<StepKind, StepOutcome> outcomes,
                                Map<StepKind, List<DepartureResult>> departuresByKind) {

    public static final ResolutionResults EMPTY = new ResolutionResults(List.of(), List.of(), Map.of(), Map.of());

    public ResolutionResults {
        departures = List.copyOf(departures);
        pickedIds = List.copyOf(pickedIds);
        outcomes = Collections.unmodifiableMap(outcomes.isEmpty()
                ? new EnumMap<>(StepKind.class) : new EnumMap<>(outcomes));
        Map<StepKind, List<DepartureResult>> byKind = new EnumMap<>(StepKind.class);
        departuresByKind.forEach((kind, results) -> byKind.put(kind, List.copyOf(results)));
        departuresByKind = Collections.unmodifiableMap(byKind);
    }

    /**
     * These results with {@code results} as the latest step's departures, replacing the earlier ones; the
     * permanents among them that were destroyed and those that were sacrificed (wherever they ended up) are the
     * step's {@link StepKind#DESTROY} and {@link StepKind#SACRIFICE} outcomes.
     */
    public ResolutionResults withDepartures(List<DepartureResult> results) {
        Map<StepKind, StepOutcome> updated = new EnumMap<>(StepKind.class);
        updated.putAll(outcomes);
        updated.put(StepKind.DESTROY, departed(results, true));
        updated.put(StepKind.SACRIFICE, departed(results, false));
        Map<StepKind, List<DepartureResult>> byKind = new EnumMap<>(StepKind.class);
        byKind.put(StepKind.DESTROY, results);
        byKind.put(StepKind.SACRIFICE, results);
        return new ResolutionResults(results, pickedIds, updated, byKind);
    }

    /**
     * These results with {@code results} as the departures of a destroy step (one target, or several permanents at once),
     * replacing the earlier ones: the permanents among them that were destroyed are its {@link StepKind#DESTROY}
     * outcome, the other outcomes are kept.
     */
    public ResolutionResults withDestroyDepartures(List<DepartureResult> results) {
        return withDepartures(results, StepKind.DESTROY);
    }

    /**
     * These results as a sacrifice step that chooses as it resolves begins: no departures and a {@link StepKind#SACRIFICE}
     * outcome of nothing yet, the other outcomes kept. The permanents it sacrifices, as it resolves or as its prompts are
     * answered, are added by {@link #withSacrificeDepartures}.
     */
    public ResolutionResults withSacrificeStepBegun() {
        return withDepartures(List.of(), StepKind.SACRIFICE);
    }

    /**
     * These results with {@code results} added to the departures of the sacrifice step being resolved, and its
     * {@link StepKind#SACRIFICE} outcome made from all of them, as {@link #withDepartures} makes it; the other outcomes
     * are kept.
     */
    public ResolutionResults withSacrificeDepartures(List<DepartureResult> results) {
        List<DepartureResult> all = new ArrayList<>(departures(StepKind.SACRIFICE));
        all.addAll(results);
        return withDepartures(all, StepKind.SACRIFICE);
    }

    private ResolutionResults withDepartures(List<DepartureResult> results, StepKind kind) {
        Map<StepKind, StepOutcome> updated = new EnumMap<>(StepKind.class);
        updated.putAll(outcomes);
        updated.put(kind, departed(results, kind == StepKind.DESTROY));
        Map<StepKind, List<DepartureResult>> byKind = new EnumMap<>(StepKind.class);
        byKind.putAll(departuresByKind);
        byKind.put(kind, results);
        return new ResolutionResults(results, pickedIds, updated, byKind);
    }

    /** These results with {@code ids} as the latest picks, replacing the earlier ones. */
    public ResolutionResults withPickedIds(List<UUID> ids) {
        return new ResolutionResults(departures, ids, outcomes, departuresByKind);
    }

    /**
     * The departures of the most recent {@code kind} step ({@link StepKind#DESTROY} or {@link StepKind#SACRIFICE}),
     * those that stayed included, whatever later removal step of another kind followed; none when no such step ran.
     */
    public List<DepartureResult> departures(StepKind kind) {
        return departuresByKind.getOrDefault(kind, List.of());
    }

    /**
     * The departure of {@code permanentId} recorded by the most recent removal step that named it: the latest removal
     * step's, else the latest destroy or sacrifice step's.
     */
    public Optional<DepartureResult> departureOf(UUID permanentId) {
        return Stream.of(departures, departures(StepKind.DESTROY), departures(StepKind.SACRIFICE))
                .flatMap(List::stream)
                .filter(departure -> departure.permanentId().equals(permanentId))
                .findFirst();
    }

    /**
     * Whether a removal step of this resolution named {@code permanentId}: it left by a recorded departure, or the latest
     * {@link StepKind#DESTROY}, {@link StepKind#SACRIFICE}, {@link StepKind#EXILE} or {@link StepKind#RETURN} step
     * recorded it. A caller that finds it off the battlefield then reads it as it last existed there (CR 608.2h): it was
     * there as the resolution began, unlike an object that left before (CR 608.2b).
     */
    public boolean removedThisResolution(UUID permanentId) {
        return departureOf(permanentId).filter(DepartureResult::left).isPresent()
                || Stream.of(StepKind.DESTROY, StepKind.SACRIFICE, StepKind.EXILE, StepKind.RETURN)
                .anyMatch(kind -> outcome(kind).objectIds().contains(permanentId));
    }

    /** These results with {@code outcome} as the latest {@code kind} step's outcome, replacing the earlier one. */
    public ResolutionResults withOutcome(StepKind kind, StepOutcome outcome) {
        Map<StepKind, StepOutcome> updated = new EnumMap<>(StepKind.class);
        updated.putAll(outcomes);
        updated.put(kind, outcome);
        return new ResolutionResults(departures, pickedIds, updated, departuresByKind);
    }

    /**
     * These results as a later ability reads them ("when you do, … where X is the exiled card's toughness"): the cards
     * the steps exiled from a graveyard are read as they are now, in exile, where that ability expects them (CR 608.2h),
     * so their graveyard last-known values are dropped. The values of revealed cards, recorded as an ability was made
     * about them, are kept.
     */
    public ResolutionResults asReadByLaterAbility() {
        Map<StepKind, StepOutcome> updated = new EnumMap<>(StepKind.class);
        outcomes.forEach((kind, outcome) -> updated.put(kind,
                kind == StepKind.REVEAL || outcome.lastKnownCards().isEmpty()
                        ? outcome : outcome.withLastKnownCards(List.of())));
        return new ResolutionResults(departures, pickedIds, updated, departuresByKind);
    }

    /**
     * What a resolution's steps left after a run of them for each of several players, each run begun from
     * {@code before} ({@code RepeatEffect.ForEachPlayer}): each step kind a run recorded is the outcome of every run
     * that recorded it added up ({@link StepOutcome#plus}), and so are the departures and picks the runs recorded; what
     * no run recorded is as it was {@code before}. A run recorded what it holds as an object other than
     * {@code before}'s.
     */
    public static ResolutionResults afterRuns(ResolutionResults before, List<ResolutionResults> runs) {
        Map<StepKind, StepOutcome> outcomes = new EnumMap<>(StepKind.class);
        outcomes.putAll(before.outcomes);
        for (StepKind kind : StepKind.values()) {
            StepOutcome added = null;
            for (ResolutionResults run : runs) {
                StepOutcome outcome = run.outcomes.get(kind);
                if (outcome != before.outcomes.get(kind)) {
                    added = added == null ? outcome : added.plus(outcome);
                }
            }
            if (added != null) {
                outcomes.put(kind, added);
            }
        }
        Map<StepKind, List<DepartureResult>> byKind = new EnumMap<>(StepKind.class);
        byKind.putAll(before.departuresByKind);
        for (StepKind kind : List.of(StepKind.DESTROY, StepKind.SACRIFICE)) {
            List<DepartureResult> added = addedUp(before.departuresByKind.get(kind),
                    runs.stream().map(run -> run.departuresByKind.get(kind)).toList());
            if (added != null) {
                byKind.put(kind, added);
            }
        }
        List<DepartureResult> departures = addedUp(before.departures,
                runs.stream().map(ResolutionResults::departures).toList());
        List<UUID> picked = addedUp(before.pickedIds, runs.stream().map(ResolutionResults::pickedIds).toList());
        return new ResolutionResults(departures == null ? before.departures : departures,
                picked == null ? before.pickedIds : picked, outcomes, byKind);
    }

    /** The lists of {@code runs} that are not {@code before} itself, one after another; {@code null} when none is. */
    private static <T> List<T> addedUp(List<T> before, List<List<T>> runs) {
        List<T> added = null;
        for (List<T> run : runs) {
            if (run != null && run != before) {
                if (added == null) {
                    added = new ArrayList<>();
                }
                added.addAll(run);
            }
        }
        return added;
    }

    /** The outcome of the most recent {@code kind} step, or {@link StepOutcome#NONE} when none ran. */
    public StepOutcome outcome(StepKind kind) {
        return outcomes.getOrDefault(kind, StepOutcome.NONE);
    }

    /** Whether a permanent was sacrificed this way, wherever it ended up. */
    public boolean anySacrificed() {
        return departures.stream().anyMatch(DepartureResult::sacrificed);
    }

    private static StepOutcome departed(List<DepartureResult> results, boolean destroyed) {
        List<UUID> permanents = new ArrayList<>();
        List<UUID> controllers = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        for (DepartureResult result : results) {
            if (destroyed ? result.destroyed() : result.sacrificed()) {
                permanents.add(result.permanentId());
                if (result.lastKnownControllerId() != null) {
                    controllers.add(result.lastKnownControllerId());
                }
                if (result.newCardId() != null && result.destination() != null && result.left()) {
                    moved.add(new MovedCard(result.permanentId(), result.newCardId(), result.destination(),
                            result.destinationOwnerId()));
                }
            }
        }
        return StepOutcome.ofObjects(permanents, controllers, moved);
    }

    private static int nonNegative(Integer value) {
        return value == null ? 0 : Math.max(0, value);
    }
}
