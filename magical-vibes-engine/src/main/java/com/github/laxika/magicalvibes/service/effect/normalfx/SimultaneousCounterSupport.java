package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Puts all the counters one instruction of a resolving spell or ability puts on permanents and players, of any kinds,
 * at once: the affected players order the counter replacements first where the order matters (CR 616.1,
 * {@link PlannedCounterReplacementSupport}), and the counters one player puts on one permanent or player are one
 * placement whatever their kinds (CR 603.2c).
 */
@Component
public class SimultaneousCounterSupport {

    private final PlannedCounterReplacementSupport plannedCounterReplacementSupport;
    private final PermanentCounterSupport permanentCounterSupport;
    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;

    public SimultaneousCounterSupport(@Lazy PlannedCounterReplacementSupport plannedCounterReplacementSupport,
                                      PermanentCounterSupport permanentCounterSupport, LifeSupport lifeSupport,
                                      GameLogService gameLogService, GameQueryService gameQueryService) {
        this.plannedCounterReplacementSupport = plannedCounterReplacementSupport;
        this.permanentCounterSupport = permanentCounterSupport;
        this.lifeSupport = lifeSupport;
        this.gameLogService = gameLogService;
        this.gameQueryService = gameQueryService;
    }

    /**
     * Puts {@code placements}, whose replacements haven't applied yet, for the resolving {@code entry}. Returns
     * {@code false} when a player is asked for a replacement order first: the counters are put with the answer, before
     * the entry goes on with its next instruction.
     */
    public boolean put(GameData gameData, StackEntry entry, List<ChoiceContext.PlannedCounters> placements) {
        return put(gameData, entry, placements, Map.of());
    }

    /** {@link #put(GameData, StackEntry, List)} with a log line for each permanent or player that gets any. */
    public boolean put(GameData gameData, StackEntry entry, List<ChoiceContext.PlannedCounters> placements,
                       Map<UUID, GameLogEntry> logs) {
        if (placements.isEmpty()) {
            return true;
        }
        return put(gameData, placements, new ChoiceContext.AfterPlannedCounters.Resolution(entry, logs, Map.of()));
    }

    /** Puts {@code count} counters of one kind on {@code permanent}, by {@code entry}'s controller, as {@link #put} does. */
    public boolean putOn(GameData gameData, StackEntry entry, Permanent permanent, CounterType type, int count) {
        return putOn(gameData, entry, permanent, type, count, entry.getControllerId());
    }

    /** {@link #putOn(GameData, StackEntry, Permanent, CounterType, int)} for counters {@code placerId} puts. */
    public boolean putOn(GameData gameData, StackEntry entry, Permanent permanent, CounterType type, int count,
                         UUID placerId) {
        return count <= 0 || put(gameData, entry,
                List.of(new ChoiceContext.PlannedCounters(permanent.getId(), type, count, placerId)));
    }

    /**
     * {@link #putOn(GameData, StackEntry, Permanent, CounterType, int)} for a keyword action that happens only if one or
     * more counters were put (CR 702.100b): {@code happened} occurs for {@code permanent} then.
     */
    public void putOnThen(GameData gameData, StackEntry entry, Permanent permanent, CounterType type, int count,
                          CounterChangeEvent.Kind happened) {
        put(gameData, List.of(new ChoiceContext.PlannedCounters(permanent.getId(), type, count,
                        entry.getControllerId())),
                new ChoiceContext.AfterPlannedCounters.Resolution(entry, Map.of(),
                        Map.of(permanent.getId(), happened)));
    }

    /**
     * {@link #put(GameData, StackEntry, List)} for an {@code effect} that goes on with the counters it put: once they
     * are on, its handler's {@link GoesOnAfterCounters#goOnAfterCounters} is {@code entry}'s next instruction, also
     * when no counter was put.
     */
    public void putThenGoOn(GameData gameData, StackEntry entry, List<ChoiceContext.PlannedCounters> placements,
                            CardEffect effect) {
        put(gameData, placements,
                new ChoiceContext.AfterPlannedCounters.Resolution(entry, Map.of(), Map.of(), effect));
    }

    /**
     * {@link #putOn(GameData, StackEntry, Permanent, CounterType, int, UUID)} for the choice {@code answered}, one of
     * several its effect asks: returns {@code false} when the counters wait for a replacement order, whose answer goes
     * on with the next choice.
     */
    public boolean putOnBeforeNextChoice(GameData gameData, StackEntry entry, Permanent permanent, CounterType type,
                                         int count, UUID placerId, ChoiceContext answered) {
        Optional<List<ChoiceContext.PlannedCounters>> counters = plannedCounterReplacementSupport.applyReplacements(
                gameData, List.of(new ChoiceContext.PlannedCounters(permanent.getId(), type, count, placerId)),
                new ChoiceContext.AfterPlannedCounters.NextCounterChoice(entry, answered));
        counters.ifPresent(replaced -> putReplaced(gameData, entry, replaced));
        return counters.isPresent();
    }

    /** Puts {@code counters}, whose replacements have applied, for {@code entry}, which nothing else waits for. */
    public void putReplaced(GameData gameData, StackEntry entry, List<ChoiceContext.PlannedCounters> counters) {
        putReplaced(gameData, new ChoiceContext.AfterPlannedCounters.Resolution(entry, Map.of(), Map.of()), counters);
    }

    /**
     * Puts {@code placements}, the counters a combat damage step's damage results in (CR 120.4c). Returns
     * {@code false} while a player is asked for the order of their replacements (CR 616.1), whose answer puts them with
     * {@link #putReplacedCombatDamageCounters} and goes on with the step.
     */
    boolean putCombatDamageCounters(GameData gameData, List<ChoiceContext.PlannedCounters> placements) {
        Optional<List<ChoiceContext.PlannedCounters>> counters = plannedCounterReplacementSupport.applyReplacements(
                gameData, placements, new ChoiceContext.AfterPlannedCounters.CombatDamage());
        counters.ifPresent(replaced -> putReplacedCombatDamageCounters(gameData, replaced));
        return counters.isPresent();
    }

    /** Puts {@code counters}, results of combat damage whose replacements have applied. */
    public void putReplacedCombatDamageCounters(GameData gameData, List<ChoiceContext.PlannedCounters> counters) {
        permanentCounterSupport.putPlannedCounters(gameData, counters);
        lifeSupport.putPlannedPlayerCounters(gameData, counters, GameText.plain("Combat damage"));
    }

    private boolean put(GameData gameData, List<ChoiceContext.PlannedCounters> placements,
                        ChoiceContext.AfterPlannedCounters.Resolution then) {
        Optional<List<ChoiceContext.PlannedCounters>> counters =
                plannedCounterReplacementSupport.applyReplacements(gameData, placements, then);
        counters.ifPresent(replaced -> putReplaced(gameData, then, replaced));
        return counters.isPresent();
    }

    /** Puts {@code counters}, whose replacements have applied. */
    public void putReplaced(GameData gameData, ChoiceContext.AfterPlannedCounters.Resolution then,
                            List<ChoiceContext.PlannedCounters> counters) {
        StackEntry entry = then.entry();
        Map<UUID, Integer> putOn = new HashMap<>(
                permanentCounterSupport.putPlannedCounters(gameData, counters, entry));
        GameText source = entry == null || entry.getCard() == null ? GameText.plain("counters")
                : GameText.of(FaceDownVisibility.ref(gameData, entry));
        putOn.putAll(lifeSupport.putPlannedPlayerCounters(gameData, counters, source));
        then.logs().forEach((recipientId, line) -> {
            if (putOn.containsKey(recipientId)) {
                gameLogService.append(gameData, line);
            }
        });
        then.happened().forEach((permanentId, kind) -> {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null && putOn.containsKey(permanentId)) {
                gameData.rulesEvents.occur(CounterChangeEvent.of(kind, permanent,
                        gameQueryService.findPermanentController(gameData, permanentId), null, 1));
            }
        });
        if (then.rest() != null) {
            insertNext(gameData, entry, List.of(new AfterCountersPutEffect(then.rest(), putOn)));
        }
    }

    /**
     * Makes {@code steps} the next instructions of {@code entry}: after the one it is resolving, or, while it waits for
     * the answer being given now, where it resumes.
     */
    private static void insertNext(GameData gameData, StackEntry entry, List<CardEffect> steps) {
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (gameData.resolvingEntry != entry && parked != null) {
            parked.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, steps);
        } else {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
        }
    }
}
