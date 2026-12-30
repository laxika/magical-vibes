package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.Objects;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleCountersOnTargetPermanentEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * "Double the number of [each kind of] counter on [permanents]": each permanent is given as many of each kind as it
 * already has (CR 701.10e), all at once, so "one or more counters" abilities trigger once for each permanent.
 */
@Component
@RequiredArgsConstructor
public class DoubleCountersOnTargetPermanentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DoubleCountersOnTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DoubleCountersOnTargetPermanentEffect) effect;
        List<ChoiceContext.PlannedCounters> counters = new ArrayList<>();
        Map<UUID, GameLogEntry> logs = new HashMap<>();
        for (Permanent permanent : doubledPermanents(gameData, entry, e)) {
            List<CounterType> kinds = e.counterType() != null ? List.of(e.counterType())
                    : PermanentCounterSupport.counterKindsOn(permanent);
            for (CounterType kind : kinds) {
                int current = permanent.getCounterCount(kind);
                if (current > 0) {
                    counters.add(new ChoiceContext.PlannedCounters(permanent.getId(), kind, SaturatingMath.subtract(
                            SaturatingMath.multiply(current, MaroGoneNutsSupport.apply(gameQueryService, gameData, e, 2)), current),
                            entry.getControllerId()));
                }
            }
            logs.put(permanent.getId(), GameLog.textCardText(e.counterType() != null
                    ? "Doubled the number of counters on " : "Doubled the number of each kind of counter on ",
                    permanent.getCard(), "."));
        }
        simultaneousCounterSupport.put(gameData, entry, counters, logs);
    }

    private List<Permanent> doubledPermanents(GameData gameData, StackEntry entry,
                                              DoubleCountersOnTargetPermanentEffect effect) {
        if (!effect.subject().declaresTarget()) {
            return subjectResolutionService.permanents(gameData, entry, effect, effect.subject());
        }
        List<UUID> targetIds = entry.getTargetIds();
        if (targetIds.isEmpty()) {
            targetIds = entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId());
        }
        return targetIds.stream().map(targetId -> gameQueryService.findPermanentById(gameData, targetId))
                .filter(Objects::nonNull).toList();
    }
}
