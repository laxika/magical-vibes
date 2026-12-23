package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersOnControlledCreaturesByPowerAboveBasePowerEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves power-above-base-power counter placement for controlled creatures. */
@Component
@RequiredArgsConstructor
public class PutCountersOnControlledCreaturesByPowerAboveBasePowerEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCountersOnControlledCreaturesByPowerAboveBasePowerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PutCountersOnControlledCreaturesByPowerAboveBasePowerEffect) effect;
        List<Permanent> battlefield = gameData.playerBattlefields.get(entry.getControllerId());
        if (battlefield == null) {
            return;
        }

        Map<Permanent, Integer> amountsByCreature = new LinkedHashMap<>();
        for (Permanent permanent : new ArrayList<>(battlefield)) {
            if (!gameQueryService.isCreature(gameData, permanent)) {
                continue;
            }

            GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
            int basePower = bonus.basePTOverridden()
                    ? bonus.basePowerOverride()
                    : permanent.getBasePower();
            int amount = gameQueryService.getEffectivePower(permanent, bonus) - basePower;
            if (amount > 0) {
                amountsByCreature.put(permanent, amount);
            }
        }

        List<ChoiceContext.PlannedCounters> counters = new ArrayList<>();
        amountsByCreature.forEach((creature, amount) -> counters.add(new ChoiceContext.PlannedCounters(
                creature.getId(), e.counterType(), amount, entry.getControllerId())));
        simultaneousCounterSupport.put(gameData, entry, counters);
    }
}
