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
    private final PermanentCounterSupport permanentCounterSupport;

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

        List<ChoiceContext.CounterPlacement> batch = new ArrayList<>();
        for (Map.Entry<Permanent, Integer> target : amountsByCreature.entrySet()) {
            int placed = permanentCounterSupport.placeCounterInBatch(gameData, entry, target.getKey(), e.counterType(),
                    target.getValue(), entry.getControllerId(), false);
            if (placed > 0) {
                batch.add(new ChoiceContext.CounterPlacement(target.getKey().getId(), entry.getControllerId(),
                        entry.getControllerId(), gameQueryService.isPlaneswalker(gameData, target.getKey()), placed));
            }
        }
        permanentCounterSupport.firePlacementBatchEvents(gameData, e.counterType(), batch);
    }
}
