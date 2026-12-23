package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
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

    public SimultaneousCounterSupport(@Lazy PlannedCounterReplacementSupport plannedCounterReplacementSupport,
                                      PermanentCounterSupport permanentCounterSupport, LifeSupport lifeSupport,
                                      GameLogService gameLogService) {
        this.plannedCounterReplacementSupport = plannedCounterReplacementSupport;
        this.permanentCounterSupport = permanentCounterSupport;
        this.lifeSupport = lifeSupport;
        this.gameLogService = gameLogService;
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
        ChoiceContext.AfterPlannedCounters.Resolution then =
                new ChoiceContext.AfterPlannedCounters.Resolution(entry, logs);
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
    }
}
